package pakki.plan;

import java.util.List;

/**
 * One entry for every lot, and the two results the planner claims.
 * provenBest is true only if the solver proved that no plan collects more straw.
 * search is null unless the solver made this plan for a new season.
 */
public record Plan(
        PlanKind kind,
        List<LotPlan> lots,
        int strawLeftTonnes,
        double travelKm,
        boolean provenBest,
        SolverSearch search) {

    public Plan(PlanKind kind, List<LotPlan> lots, int strawLeftTonnes, double travelKm, boolean provenBest) {
        this(kind, lots, strawLeftTonnes, travelKm, provenBest, null);
    }

    Plan withSearch(SolverSearch search) {
        return new Plan(kind, lots, strawLeftTonnes, travelKm, provenBest, search);
    }
}
