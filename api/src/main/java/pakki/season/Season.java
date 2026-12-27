package pakki.season;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.UUID;
import pakki.plan.BadDays;
import pakki.plan.Plan;
import pakki.plan.Stop;
import pakki.promise.LotDate;

/**
 * One visitor's season. It is a record, so a change always makes a new Season.
 * plans is empty in DRAFT. After that it holds PHONE, URGENT and OURS, in that order.
 * After a repair, it also holds REPAIR.
 * dates is empty until the season is ISSUED. After that it has one entry for each lot.
 */
public record Season(
        UUID id, SeasonState state, MockData data, List<Plan> plans, List<LotDate> dates, List<Stop> stops) {

    /** The rates behind the dates, so the screen can show them. */
    @JsonProperty
    public BadDays badDays() {
        return BadDays.DEFAULT;
    }

    /** The plan that the machines follow now: the repaired one if there is one, otherwise ours. */
    public Plan currentPlan() {
        return plans.getLast();
    }
}
