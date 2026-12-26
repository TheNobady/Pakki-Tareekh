package pakki.solver;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;
import org.springframework.stereotype.Component;

/** Solves a tiny model to prove that the native solver works on this machine. */
@Component
public class SolverCheck {

    public CpSolverStatus run() {
        CpModel model = new CpModel();
        IntVar lots = model.newIntVar(0, 10, "lots");
        // Each lot needs 2 of the 7 free hours, so the best answer is 3 lots.
        model.addLessOrEqual(LinearExpr.term(lots, 2), 7);
        model.maximize(lots);

        CpSolver solver = new CpSolver();
        solver.getParameters().setNumWorkers(1).setMaxTimeInSeconds(2);
        return solver.solve(model);
    }
}
