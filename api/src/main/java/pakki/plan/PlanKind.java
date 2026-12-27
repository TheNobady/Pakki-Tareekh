package pakki.plan;

public enum PlanKind {
    /** The first call gets the first machine. */
    PHONE,
    /** The nearest sow-by day gets the first machine. */
    URGENT,
    /** The solver's plan. */
    OURS,
    /** The new plan after a baler stops. */
    REPAIR
}
