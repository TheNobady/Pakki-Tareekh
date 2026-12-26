package pakki.plan;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.LinearExpr;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pakki.season.MockData;

/**
 * Our plan. It looks at the whole season at once: first the least straw left, then the least truck distance,
 * then shorter baler routes.
 */
@Component
public class SolverPlanner {

    private static final Logger log = LoggerFactory.getLogger(SolverPlanner.class);
    private static final int GOALS = 2;
    private static final double ROUTE_SECONDS = 0.5;

    private final double secondsPerGoal;

    public SolverPlanner(@Value("${SOLVER_SECONDS:8}") double solverSeconds) {
        this.secondsPerGoal = solverSeconds / GOALS;
    }

    public Plan plan(MockData data, Plan phone, Plan urgent) {
        Plan bestManual = phone.strawLeftTonnes() < urgent.strawLeftTonnes() ? phone : urgent;
        SeasonModel season = new SeasonModel(data);

        // Goal 1: least straw left, starting from the urgent-first plan.
        season.hint(urgent.lots());
        LinearExpr strawLeft = season.strawLeft();
        season.model.minimize(strawLeft);
        CpSolver first = newSolver();
        CpSolverStatus firstStatus = first.solve(season.model);
        if (!hasPlan(firstStatus) || Math.round(first.objectiveValue()) > bestManual.strawLeftTonnes()) {
            log.warn("Solver ended as {} with more straw left than {}. Using that manual plan.",
                    firstStatus, bestManual.kind());
            return PlanResults.finish(PlanKind.OURS, data, bestManual.lots(), false);
        }
        List<LotPlan> lots = season.read(first);

        // Goal 2: least truck distance, without leaving any more straw.
        season.model.addLessOrEqual(strawLeft, Math.round(first.objectiveValue()));
        season.hint(lots);
        season.model.minimize(season.truckMetres());
        CpSolver second = newSolver();
        if (hasPlan(second.solve(season.model))) {
            lots = season.read(second);
        }

        // Step 3: shorter baler routes. The lifts stay as they are.
        lots = BalerRoutes.shorten(data, lots, ROUTE_SECONDS);

        return PlanResults.finish(PlanKind.OURS, data, lots, firstStatus == CpSolverStatus.OPTIMAL);
    }

    private CpSolver newSolver() {
        CpSolver solver = new CpSolver();
        solver.getParameters().setNumWorkers(2).setRandomSeed(1).setMaxTimeInSeconds(secondsPerGoal);
        return solver;
    }

    private static boolean hasPlan(CpSolverStatus status) {
        return status == CpSolverStatus.OPTIMAL || status == CpSolverStatus.FEASIBLE;
    }
}
