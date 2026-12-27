package pakki.plan;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverSolutionCallback;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.LinearExpr;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pakki.plan.SolverSearch.Found;
import pakki.plan.SolverSearch.Goal;
import pakki.plan.SolverSearch.GoalKind;
import pakki.season.MockData;

/**
 * Our plan, and its repair. Both look at the whole season at once and solve one goal after another.
 * Each goal keeps the results of the goals before it.
 */
@Component
public class SolverPlanner {

    private static final Logger log = LoggerFactory.getLogger(SolverPlanner.class);
    private static final double ROUTE_SECONDS = 0.5;
    /** The trucks may drive this much more than the shortest distance, if that makes the dates firmer. */
    private static final double TRUCK_KM_SLACK = 1.08;

    private final double solverSeconds;

    public SolverPlanner(@Value("${SOLVER_SECONDS:8}") double solverSeconds) {
        this.solverSeconds = solverSeconds;
    }

    /** Least straw left, then least truck distance, then the most spare days, then shorter baler routes. */
    public Plan plan(MockData data, Plan phone, Plan urgent) {
        return plan(data, phone, urgent, true);
    }

    /** firmDates is only false in the evidence run, to measure what the third goal changes. */
    Plan plan(MockData data, Plan phone, Plan urgent, boolean firmDates) {
        Plan bestManual = phone.strawLeftTonnes() < urgent.strawLeftTonnes() ? phone : urgent;
        SeasonModel season = new SeasonModel(data, List.of(), Past.NONE);
        season.hint(urgent.lots());

        Answer straw = solve(season, season.strawLeft(), 1, solverSeconds / 4);
        if (!straw.found() || straw.value() > bestManual.strawLeftTonnes()) {
            log.warn("Solver ended as {} with more straw left than {}. Using that manual plan.",
                    straw.status(), bestManual.kind());
            return PlanResults.finish(PlanKind.OURS, data, bestManual.lots(), false);
        }
        Answer trucks = solve(season, season.truckMetres(), TRUCK_KM_SLACK, solverSeconds / 4);
        if (!firmDates) {
            List<LotPlan> shortest = trucks.found() ? trucks.lots() : straw.lots();
            shortest = BalerRoutes.shorten(data, List.of(), Past.NONE, shortest, ROUTE_SECONDS);
            return PlanResults.finish(PlanKind.OURS, data, shortest, straw.status() == CpSolverStatus.OPTIMAL);
        }
        Answer firm = solve(season, season.thinMargins(), 1, solverSeconds / 2);

        List<LotPlan> lots = firm.found() ? firm.lots() : trucks.found() ? trucks.lots() : straw.lots();
        lots = BalerRoutes.shorten(data, List.of(), Past.NONE, lots, ROUTE_SECONDS);
        SolverSearch search = new SolverSearch(season.decisions(), List.of(
                straw.goal(GoalKind.STRAW_LEFT, 1),
                trucks.goal(GoalKind.TRUCK_KM, 1000), // The solver counts metres.
                firm.goal(GoalKind.THIN_MARGINS, 1)));
        return PlanResults.finish(PlanKind.OURS, data, lots, straw.status() == CpSolverStatus.OPTIMAL)
                .withSearch(search);
    }

    /**
     * Plans again from a day on: fewest broken dates, then least straw left, then least truck distance,
     * then the most spare days, then shorter baler routes. Work before that day stays as it was,
     * and so does everything the drivers tapped.
     *
     * @param dates the clear-by day of each lot that has a date
     * @return empty if the solver found no plan in time
     */
    public Optional<Plan> repair(
            MockData data, Plan current, List<Stop> stops, int fromDay, Map<String, Integer> dates, Taps taps) {
        Past past = Past.before(fromDay, current.lots(), taps);
        SeasonModel season = new SeasonModel(data, stops, past);
        season.hint(withoutStoppedWork(current.lots(), stops, past));

        // The dates matter most, so they may use half of the time. What a goal does not need, the next ones get.
        double end = System.nanoTime() / 1e9 + solverSeconds;
        Answer kept = solve(season, season.brokenDates(dates), 1, solverSeconds / 2);
        if (!kept.found()) {
            return Optional.empty(); // Without this answer, the other goals could give promises away.
        }
        Answer straw = solve(season, season.strawLeft(), 1, secondsUntil(end) * 0.3);
        Answer trucks = solve(season, season.truckMetres(), TRUCK_KM_SLACK, secondsUntil(end) * 0.4);
        Answer firm = solve(season, season.thinMargins(), 1, Math.min(secondsUntil(end), solverSeconds * 0.4));

        // Each answer is at least as good as the one before it, so use the last one.
        List<List<LotPlan>> found =
                Stream.of(kept, straw, trucks, firm).map(Answer::lots).filter(Objects::nonNull).toList();
        List<LotPlan> lots = BalerRoutes.shorten(data, stops, past, found.getLast(), ROUTE_SECONDS);
        return Optional.of(PlanResults.finish(PlanKind.REPAIR, data, lots, false));
    }

    private static double secondsUntil(double end) {
        return Math.max(0, end - System.nanoTime() / 1e9);
    }

    /** The simplest repair: drop the lots of the stopped baler, and keep the rest. A good place to start. */
    private static List<LotPlan> withoutStoppedWork(List<LotPlan> lots, List<Stop> stops, Past past) {
        return lots.stream()
                .filter(lot -> lot.baleDay() != null)
                .filter(lot -> past.isPacked(lot.lotId())
                        || stops.stream().noneMatch(stop -> stop.covers(lot.balerId(), lot.baleDay())))
                .toList();
    }

    /** steps has every better answer on the way, in the solver's own units. */
    private record Answer(CpSolverStatus status, long value, List<LotPlan> lots, double seconds, List<Found> steps) {
        boolean found() {
            return lots != null;
        }

        Goal goal(GoalKind kind, double unit) {
            return new Goal(kind, seconds, steps.stream().map(step -> new Found(step.seconds(), step.value() / unit)).toList());
        }
    }

    /** The solver calls this each time it finds a better answer. */
    private static final class Steps extends CpSolverSolutionCallback {
        final List<Found> found = new ArrayList<>();

        @Override
        public void onSolutionCallback() {
            found.add(new Found(wallTime(), objectiveValue()));
        }
    }

    /**
     * Makes the goal as small as possible, then locks that result for the goals that follow.
     * A slack of 1.08 lets them make it up to 8% worse again.
     */
    private static Answer solve(SeasonModel season, LinearExpr goal, double slack, double seconds) {
        season.model.minimize(goal);
        CpSolver solver = new CpSolver();
        solver.getParameters().setNumWorkers(2).setRandomSeed(1).setMaxTimeInSeconds(seconds);
        Steps steps = new Steps();
        CpSolverStatus status = solver.solve(season.model, steps);
        if (status != CpSolverStatus.OPTIMAL && status != CpSolverStatus.FEASIBLE) {
            return new Answer(status, 0, null, solver.wallTime(), steps.found);
        }
        long value = Math.round(solver.objectiveValue());
        List<LotPlan> lots = season.read(solver);
        season.model.addLessOrEqual(goal, (long) Math.floor(value * slack));
        season.hint(lots);
        return new Answer(status, value, lots, solver.wallTime(), steps.found);
    }
}
