package pakki.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pakki.solver.SolverCheck;

@RestController
public class HealthController {

    public record Health(String solver) {}

    private final SolverCheck solverCheck;

    public HealthController(SolverCheck solverCheck) {
        this.solverCheck = solverCheck;
    }

    @GetMapping("/api/health")
    public Health health() {
        return new Health(solverCheck.run().name());
    }
}
