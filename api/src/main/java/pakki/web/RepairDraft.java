package pakki.web;

import java.util.List;
import java.util.Map;
import pakki.plan.Plan;
import pakki.plan.Stop;

/**
 * A repair that is worked out but not live yet. It is based on one version of the season.
 * plan is null if the solver found none in time.
 */
public record RepairDraft(int version, List<Stop> stops, int fromDay, Plan plan) {

    /** What the farmer of one lot has to hear. clearByDay is null if the lot has no date any more. */
    public record Change(String lotId, Integer oldClearByDay, Integer clearByDay) {}

    /** The day counts of the stress test, by lot ID. */
    public record TestResult(Map<String, List<Integer>> dayCounts) {}

    public record Published(List<Change> changes) {}
}
