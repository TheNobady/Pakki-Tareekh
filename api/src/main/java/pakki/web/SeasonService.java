package pakki.web;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pakki.plan.ManualPlanner;
import pakki.plan.Plan;
import pakki.plan.PlanChecker;
import pakki.plan.SolverPlanner;
import pakki.season.Level;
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
        Season season = new Season(UUID.randomUUID(), SeasonState.DRAFT, data, List.of());
        store.save(season);
        return season;
    }

    public Season get(UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound("This season does not exist."));
    }

    public Season makePlans(UUID id) {
        requireDraft(get(id));
        return whenSolverIsFree(() -> {
            // Read it again: another request may have planned it while this one waited.
            Season season = get(id);
            requireDraft(season);

            MockData data = season.data();
            Plan phone = ManualPlanner.phone(data);
            Plan urgent = ManualPlanner.urgent(data);
            Plan ours = solverPlanner.plan(data, phone, urgent);

            List<Plan> plans = List.of(phone, urgent, ours);
            plans.forEach(plan -> requireGood(data, plan));
            Season planned = new Season(id, SeasonState.PLANNED, data, plans);
            store.save(planned);
            return planned;
        });
    }

    private static void requireDraft(Season season) {
        if (season.state() != SeasonState.DRAFT) {
            throw ApiException.wrongState("This season already has its plans.");
        }
    }

    private static void requireGood(MockData data, Plan plan) {
        List<String> problems = PlanChecker.check(data, List.of(), plan);
        if (!problems.isEmpty()) {
            log.error("{} plan failed the checker: {}", plan.kind(), problems);
            throw ApiException.planFailed("The plan did not pass our checks, so nothing was changed. Try again.");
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
