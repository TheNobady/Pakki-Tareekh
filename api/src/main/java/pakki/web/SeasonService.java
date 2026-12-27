package pakki.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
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
import pakki.promise.Farmer;
import pakki.promise.LotDate;
import pakki.promise.Promises;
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
    private final long waitSeconds;
    /** The server is small, so only one solve runs at a time. Fair means first come, first served. */
    private final Semaphore solverTurn = new Semaphore(1, true);
    /** Every season of a level has the same mock data, so its plans are solved once and then reused. */
    private final Map<Level, List<Plan>> plansOf = new ConcurrentHashMap<>();

    @Autowired
    public SeasonService(SeasonStore store, SolverPlanner solverPlanner) {
        this(store, solverPlanner, 30);
    }

    SeasonService(SeasonStore store, SolverPlanner solverPlanner, long waitSeconds) {
        this.store = store;
        this.solverPlanner = solverPlanner;
        this.waitSeconds = waitSeconds;
    }

    public Season create(Level level) {
        MockData data = MockDataGenerator.generate(MockDataGenerator.DEFAULT_SEED, level);
        Season season = new Season(UUID.randomUUID(), SeasonState.DRAFT, data, List.of(), List.of(), List.of());
        store.save(season);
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
            plans.forEach(plan -> requireGood(data, List.of(), plan));
            Season planned = savePlans(id, plans);
            plansOf.put(data.level(), plans);
            return planned;
        });
    }

    /** Reads the season again, because another request may have planned it in the meantime. */
    private synchronized Season savePlans(UUID id, List<Plan> plans) {
        Season season = get(id);
        requireDraft(season);
        Season planned = new Season(id, SeasonState.PLANNED, season.data(), plans, List.of(), List.of());
        store.save(planned);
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
        Season issued = new Season(id, SeasonState.ISSUED, season.data(), season.plans(), dates, List.of());
        store.save(issued);
        return issued;
    }

    /** Stops a baler, repairs the plan and tells every farmer what changed. If anything fails, nothing changes. */
    public Season stopBaler(UUID id, Stop stop) {
        requireCanStop(get(id), stop);
        return whenSolverIsFree(() -> {
            // Read it again: another stop may have been repaired while this one waited.
            Season season = get(id);
            requireCanStop(season, stop);

            MockData data = season.data();
            List<Stop> stops = Stream.concat(season.stops().stream(), Stream.of(stop)).toList();
            Map<String, Integer> clearByDays = season.dates().stream()
                    .filter(date -> date.clearByDay() != null)
                    .collect(Collectors.toMap(LotDate::lotId, LotDate::clearByDay));
            Plan repaired = solverPlanner
                    .repair(data, season.currentPlan(), stops, stop.fromDay(), clearByDays)
                    .orElseThrow(() -> ApiException.planFailed(
                            "We found no new plan in time, so the old plan stays. Try again."));
            requireGood(data, stops, repaired);
            requireGood(data, stops, ManualPlanner.phone(data, stops));

            // The first three plans stay, so they can still be compared.
            List<Plan> plans = Stream.concat(season.plans().stream().limit(3), Stream.of(repaired)).toList();
            List<LotDate> dates =
                    Promises.update(data, repaired, season.dates(), stops, stop.fromDay(), BadDays.DEFAULT);
            Season updated = new Season(id, SeasonState.ISSUED, data, plans, dates, stops);
            store.save(updated);
            return updated;
        });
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
                date.earlyNo());
    }

    private static void requireDraft(Season season) {
        if (season.state() != SeasonState.DRAFT) {
            throw ApiException.wrongState("This season already has its plans.");
        }
    }

    private static void requireGood(MockData data, List<Stop> stops, Plan plan) {
        List<String> problems = PlanChecker.check(data, stops, plan);
        if (!problems.isEmpty()) {
            log.error("{} plan failed the checker: {}", plan.kind(), problems);
            throw ApiException.planFailed("The plan did not pass our checks, so nothing was changed. Try again.");
        }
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
