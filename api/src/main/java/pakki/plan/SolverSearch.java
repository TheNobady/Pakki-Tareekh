package pakki.plan;

import java.util.List;

/**
 * How the solver found our plan, so the screen can show it.
 *
 * @param decisions how many yes/no questions the solver had to answer
 * @param goals one entry for each goal, in the order they were solved
 */
public record SolverSearch(int decisions, List<Goal> goals) {

    public enum GoalKind {
        /** Tonnes left in the fields. */
        STRAW_LEFT,
        /** Kilometres the trucks drive. */
        TRUCK_KM,
        /** The penalty for working with few spare days. It has no unit. */
        THIN_MARGINS
    }

    /** Every better answer the solver found for one goal, and how long it searched in total. */
    public record Goal(GoalKind kind, double seconds, List<Found> found) {}

    public record Found(double seconds, double value) {}
}
