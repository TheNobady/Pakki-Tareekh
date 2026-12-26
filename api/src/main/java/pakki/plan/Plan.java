package pakki.plan;

import java.util.List;

/**
 * One entry for every lot, and the two results the planner claims.
 * provenBest is true only if the solver proved that no plan collects more straw.
 */
public record Plan(PlanKind kind, List<LotPlan> lots, int strawLeftTonnes, double travelKm, boolean provenBest) {}
