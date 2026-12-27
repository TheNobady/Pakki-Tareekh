package pakki.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pakki.plan.BadDays;
import pakki.plan.LotPlan;
import pakki.plan.ManualPlanner;
import pakki.plan.Plan;
import pakki.plan.PlanChecker;
import pakki.plan.SolverPlanner;
import pakki.plan.Stop;
import pakki.plan.StressTest;
import pakki.plan.Taps;
import pakki.promise.Farmer;
import pakki.promise.LotDate;
import pakki.promise.Promises;
import pakki.promise.Tokens;
import pakki.season.DriverLink;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.MockDataGenerator;
import pakki.season.Season;
import pakki.season.SeasonState;
import pakki.season.SeasonStore;

/** What a visitor can do with a season, and in which order. */
@Service
public class SeasonService {

    private static final Logger log = LoggerFactory.getLogger(SeasonService.class);

    private final SeasonStore store;
    private final SolverPlanner solverPlanner;
    /** Null if Inngest is not set up. Then every repair runs inside its own request. */
    private final RepairWorkflow workflow;
    private final long waitSeconds;
    /** The server is small, so only one solve runs at a time. Fair means first come, first served. */
    private final Semaphore solverTurn = new Semaphore(1, true);
    /** Every season of a level has the same mock data, so its plans are solved once and then reused. */
    private final Map<Level, List<Plan>> plansOf = new ConcurrentHashMap<>();

    @Autowired
    public SeasonService(SeasonStore store, SolverPlanner solverPlanner, Optional<RepairWorkflow> workflow) {
        this(store, solverPlanner, workflow.orElse(null), 30);
    }

    SeasonService(SeasonStore store, SolverPlanner solverPlanner, RepairWorkflow workflow, long waitSeconds) {
        this.store = store;
        this.solverPlanner = solverPlanner;
        this.workflow = workflow;
        this.waitSeconds = waitSeconds;
    }

    public Season create(Level level) {
        MockData data = MockDataGenerator.generate(MockDataGenerator.DEFAULT_SEED, level);
        Season season = new Season(UUID.randomUUID(), data);
        save(season);
        return season;
    }

    public Season get(UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound("This season does not exist."));
    }

    public Season makePlans(UUID id) {
        Season draft = get(id);
        requireDraft(draft);
        MockData data = draft.data();
        List<Plan> known = plansOf.get(data.level());
        if (known != null) {
            return savePlans(id, known);
        }
        return whenSolverIsFree(() -> {
            Plan phone = ManualPlanner.phone(data);
            Plan urgent = ManualPlanner.urgent(data);
            Plan ours = solverPlanner.plan(data, phone, urgent);

            List<Plan> plans = List.of(phone, urgent, ours);
            plans.forEach(plan -> requireGood(data, plan));
            Season planned = savePlans(id, plans);
            plansOf.put(data.level(), plans);
            return planned;
        });
    }

    /** Reads the season again, because another request may have planned it in the meantime. */
    private synchronized Season savePlans(UUID id, List<Plan> plans) {
        Season season = get(id);
        requireDraft(season);
        Season planned = season.planned(plans);
        save(planned);
        return planned;
    }

    /** Synchronized, so a double click can't give a farmer two different links. */
    public synchronized Season giveDates(UUID id) {
        Season season = get(id);
        if (season.state() == SeasonState.DRAFT) {
            throw ApiException.wrongState("Make the plan before you give the dates.");
        }
        if (season.state() == SeasonState.ISSUED) {
            throw ApiException.wrongState("The farmers already have their dates.");
        }
        List<LotDate> dates = Promises.give(season.data(), season.currentPlan(), BadDays.DEFAULT);
        List<DriverLink> drivers = new ArrayList<>();
        season.data().balers().forEach(baler -> drivers.add(new DriverLink(Tokens.next(), baler.id())));
        drivers.add(new DriverLink(Tokens.next(), null)); // The trucks are planned together, so they share a page.
        Season issued = season.issued(dates, List.copyOf(drivers));
        save(issued);
        return issued;
    }

    /**
     * Stops a baler, repairs the plan and tells every farmer what changed. If no repair is found, the old plan stays.
     * With Inngest, the repair runs there in saved steps and this request only waits for it.
     */
    public Season stopBaler(UUID id, Stop stop) {
        requireCanStop(get(id), stop);
        if (workflow != null) {
            addBreakdown(id, stop);
            try {
                workflow.start(id);
                return waitForRepair(id, stop);
            } catch (ApiException e) {
                throw e;
            } catch (RuntimeException e) {
                log.warn("Inngest can't be reached, so this repair runs here.", e);
            }
        }
        return whenSolverIsFree(() -> {
            addBreakdown(id, stop);
            try {
                RepairDraft draft = solve(id);
                if (isGoodRepair(id, draft)) {
                    return publishRepair(id, draft, testRepair(id, draft))
                            .map(published -> get(id))
                            .orElseThrow(() -> ApiException.busy("The season changed at the same moment. Try again."));
                }
            } catch (RuntimeException e) {
                giveUpRepair(id, get(id).version());
                throw e;
            }
            giveUpRepair(id, get(id).version());
            throw noRepairFound();
        });
    }

    /** Synchronized with the other changes. After this, no driver can tap until the repair is done. */
    private synchronized void addBreakdown(UUID id, Stop stop) {
        Season season = get(id);
        requireCanStop(season, stop);
        save(season.broken(stop));
    }

    private Season waitForRepair(UUID id, Stop stop) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(waitSeconds + 15);
        while (System.nanoTime() < end) {
            Season season = get(id);
            if (!season.openStops().contains(stop)) {
                if (season.stops().contains(stop)) {
                    return season;
                }
                throw noRepairFound();
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw ApiException.busy("The re-plan takes longer than usual. This page changes by itself when it is ready.");
    }

    private static ApiException noRepairFound() {
        return ApiException.planFailed("We found no new plan in time, so the old plan stays. Try again.");
    }

    // The four steps of a repair. Inngest saves the result of each one, so it can go on after a restart.

    /** Step 1. Solves all open breakdowns together. stops is empty if there are none. */
    public RepairDraft solveRepair(UUID id) {
        return whenSolverIsFree(() -> solve(id));
    }

    private RepairDraft solve(UUID id) {
        Season season = get(id);
        if (season.openStops().isEmpty()) {
            return new RepairDraft(season.version(), List.of(), 0, null);
        }
        int fromDay = season.openStops().stream().mapToInt(Stop::fromDay).min().orElseThrow();
        Map<String, Integer> clearByDays = season.dates().stream()
                .filter(date -> date.clearByDay() != null)
                .collect(Collectors.toMap(LotDate::lotId, LotDate::clearByDay));
        Plan repaired = solverPlanner
                .repair(season.data(), season.currentPlan(), season.allStops(), fromDay, clearByDays, season.taps())
                .orElse(null);
        return new RepairDraft(season.version(), season.allStops(), fromDay, repaired);
    }

    /** Step 2. The checker knows nothing about the solver. */
    public boolean isGoodRepair(UUID id, RepairDraft draft) {
        Season season = get(id);
        return draft.plan() != null
                && isGood(season.data(), draft.stops(), draft.plan(), season.taps())
                && isGood(season.data(), draft.stops(), ManualPlanner.phone(season.data(), draft.stops()), Taps.NONE);
    }

    /** Step 3. Plays the new plan through the bad seasons. */
    public RepairDraft.TestResult testRepair(UUID id, RepairDraft draft) {
        Season season = get(id);
        return new RepairDraft.TestResult(StressTest.run(
                season.data(), draft.plan(), draft.stops(), draft.fromDay(), season.taps(), BadDays.DEFAULT));
    }

    /** Step 4. Empty if the season changed since step 1. Then nothing is written. */
    public synchronized Optional<RepairDraft.Published> publishRepair(
            UUID id, RepairDraft draft, RepairDraft.TestResult tested) {
        Season season = get(id);
        if (season.version() != draft.version()) {
            return Optional.empty();
        }
        List<LotDate> dates = Promises.update(
                season.data(), draft.plan(), season.dates(), draft.stops(), draft.fromDay(),
                tested.dayCounts(), BadDays.DEFAULT);
        if (!store.save(season.repaired(draft.plan(), dates))) {
            return Optional.empty();
        }
        return Optional.of(new RepairDraft.Published(dates.stream()
                .filter(date -> !Objects.equals(date.oldClearByDay(), date.clearByDay()))
                .map(date -> new RepairDraft.Change(date.lotId(), date.oldClearByDay(), date.clearByDay()))
                .toList()));
    }

    /** Keeps the old plan and dates. Does nothing if the season changed since that version. */
    public synchronized void giveUpRepair(UUID id, int version) {
        Season season = get(id);
        if (season.version() == version && !season.openStops().isEmpty()) {
            store.save(season.withoutOpenStops());
        }
    }

    /** Moves the season on to a day. It can't go back, because the days before it are taken as done. */
    public Season moveTo(UUID id, int day) {
        return change(id, season -> {
            if (day < season.currentDay()) {
                throw ApiException.wrongState("The season is already past this day.");
            }
            return season.onDay(day);
        });
    }

    /** One small change to a season with dates. While a repair runs, its facts must not change. */
    synchronized Season change(UUID id, UnaryOperator<Season> action) {
        Season season = get(id);
        if (season.state() != SeasonState.ISSUED) {
            throw ApiException.wrongState("Give the dates first.");
        }
        if (!season.openStops().isEmpty()) {
            throw ApiException.busy("The plan is being repaired. Try again in a few seconds.");
        }
        Season changed = action.apply(season);
        save(changed);
        return changed;
    }

    private void save(Season season) {
        if (!store.save(season)) {
            throw ApiException.busy("The season changed at the same moment. Try again.");
        }
    }

    public Farmer farmer(String token) {
        Season season = store.findByFarmerToken(token)
                .orElseThrow(() -> ApiException.notFound("This link does not work any more."));
        LotDate date = season.dates().stream().filter(each -> each.token().equals(token)).findFirst().orElseThrow();
        Lot lot = season.data().lots().stream()
                .filter(each -> each.id().equals(date.lotId()))
                .findFirst()
                .orElseThrow();
        LotPlan work = season.currentPlan().lots().stream()
                .filter(each -> each.lotId().equals(date.lotId()))
                .findFirst()
                .orElseThrow();
        // A lot that is packed but never lifted got an early no, so the farmer should not wait for a baler.
        boolean served = work.liftDay() != null;
        return new Farmer(
                lot.id(),
                lot.village(),
                lot.tonnes(),
                date.status(),
                date.clearByDay(),
                date.pakki(),
                date.percent(),
                served ? work.baleDay() : null,
                work.liftDay(),
                date.earlyNo(),
                season.currentDay());
    }

    private static void requireDraft(Season season) {
        if (season.state() != SeasonState.DRAFT) {
            throw ApiException.wrongState("This season already has its plans.");
        }
    }

    private static void requireGood(MockData data, Plan plan) {
        if (!isGood(data, List.of(), plan, Taps.NONE)) {
            throw ApiException.planFailed("The plan did not pass our checks, so nothing was changed. Try again.");
        }
    }

    private static boolean isGood(MockData data, List<Stop> stops, Plan plan, Taps taps) {
        List<String> problems = PlanChecker.check(data, stops, plan, taps);
        if (!problems.isEmpty()) {
            log.error("{} plan failed the checker: {}", plan.kind(), problems);
        }
        return problems.isEmpty();
    }

    private static void requireCanStop(Season season, Stop stop) {
        if (season.state() != SeasonState.ISSUED) {
            throw ApiException.wrongState("Give the dates before you stop a baler.");
        }
        if (season.data().balers().stream().noneMatch(baler -> baler.id().equals(stop.balerId()))) {
            throw ApiException.invalidInput("This baler does not exist.");
        }
        if (season.stops().stream().anyMatch(earlier -> earlier.balerId().equals(stop.balerId()))) {
            throw ApiException.wrongState("This baler was already stopped once. Choose another one.");
        }
        if (stop.fromDay() < season.currentDay()) {
            throw ApiException.wrongState("This day is already over. Stop the baler from today or later.");
        }
    }

    private <T> T whenSolverIsFree(Supplier<T> work) {
        boolean myTurn = false;
        try {
            myTurn = solverTurn.tryAcquire(waitSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!myTurn) {
            throw ApiException.busy("Other plans are being made right now. Try again in a minute.");
        }
        try {
            return work.get();
        } finally {
            solverTurn.release();
        }
    }
}
