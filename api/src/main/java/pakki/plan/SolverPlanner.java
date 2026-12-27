package pakki.plan;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.LinearExpr;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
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
        Answer firm = solve(season, season.thinMargins(), 1, solverSeconds / 2);

        List<LotPlan> lots = firm.found() ? firm.lots() : trucks.found() ? trucks.lots() : straw.lots();
        lots = BalerRoutes.shorten(data, List.of(), 0, lots, ROUTE_SECONDS);
        return PlanResults.finish(PlanKind.OURS, data, lots, straw.status() == CpSolverStatus.OPTIMAL);
    }

    /**
     * Plans again from a day on: fewest broken dates, then least straw left, then least truck distance,
     * then the most spare days, then shorter baler routes. Work before that day stays as it was.
     *
     * @param dates the clear-by day of each lot that has a date
     * @return empty if the solver found no plan in time
     */
    public Optional<Plan> repair(
            MockData data, Plan current, List<Stop> stops, int fromDay, Map<String, Integer> dates) {
        SeasonModel season = new SeasonModel(data, stops, Past.before(fromDay, current.lots()));
        season.hint(withoutStoppedWork(current.lots(), stops, fromDay));

        List<Answer> answers = List.of(
                solve(season, season.brokenDates(dates), 1, solverSeconds / 5),
                solve(season, season.strawLeft(), 1, solverSeconds / 5),
                solve(season, season.truckMetres(), TRUCK_KM_SLACK, solverSeconds / 5),
                solve(season, season.thinMargins(), 1, solverSeconds * 2 / 5));
        // Each answer is at least as good as the one before it, so use the last one.
        List<List<LotPlan>> found = answers.stream().map(Answer::lots).filter(Objects::nonNull).toList();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        List<LotPlan> lots = BalerRoutes.shorten(data, stops, fromDay, found.getLast(), ROUTE_SECONDS);
        return Optional.of(PlanResults.finish(PlanKind.REPAIR, data, lots, false));
    }

    /** The simplest repair: drop the lots of the stopped baler, and keep the rest. A good place to start. */
    private static List<LotPlan> withoutStoppedWork(List<LotPlan> lots, List<Stop> stops, int fromDay) {
        return lots.stream()
                .filter(lot -> lot.baleDay() != null)
                .filter(lot -> lot.baleDay() < fromDay
                        || stops.stream().noneMatch(stop -> stop.covers(lot.balerId(), lot.baleDay())))
                .toList();
    }

    private record Answer(CpSolverStatus status, long value, List<LotPlan> lots) {
        boolean found() {
            return lots != null;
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
        CpSolverStatus status = solver.solve(season.model);
        if (status != CpSolverStatus.OPTIMAL && status != CpSolverStatus.FEASIBLE) {
            return new Answer(status, 0, null);
        }
        long value = Math.round(solver.objectiveValue());
        List<LotPlan> lots = season.read(solver);
        season.model.addLessOrEqual(goal, (long) Math.floor(value * slack));
        season.hint(lots);
        return new Answer(status, value, lots);
    }
}
