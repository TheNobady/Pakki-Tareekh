package pakki.plan;

import java.util.List;

/** One entry for every lot, and the two results the planner claims. */
public record Plan(PlanKind kind, List<LotPlan> lots, int strawLeftTonnes, double travelKm) {}
