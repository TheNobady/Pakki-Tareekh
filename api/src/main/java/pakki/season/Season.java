package pakki.season;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import pakki.plan.BadDays;
import pakki.plan.ManualPlanner;
import pakki.plan.Plan;
import pakki.plan.Stop;
import pakki.plan.Taps;
import pakki.promise.LotDate;

/**
 * One visitor's season. It is a record, so a change always makes a new Season.
 * plans is empty in DRAFT. After that it holds PHONE, URGENT and OURS, in that order.
 * After a repair, it also holds REPAIR.
 * dates and drivers are empty until the season is ISSUED. After that dates has one entry for each lot.
 * currentDay is the day the season is on. The coordinator moves it, and every screen reads it.
 */
public record Season(
        UUID id,
        SeasonState state,
        MockData data,
        List<Plan> plans,
        List<LotDate> dates,
        List<Stop> stops,
        int currentDay,
        Taps taps,
        List<DriverLink> drivers) {

    /** A new season. */
    public Season(UUID id, MockData data) {
        this(id, SeasonState.DRAFT, data, List.of(), List.of(), List.of(), 0, Taps.NONE, List.of());
    }

    public Season planned(List<Plan> plans) {
        return new Season(id, SeasonState.PLANNED, data, plans, dates, stops, currentDay, taps, drivers);
    }

    public Season issued(List<LotDate> dates, List<DriverLink> drivers) {
        return new Season(id, SeasonState.ISSUED, data, plans, dates, stops, currentDay, taps, drivers);
    }

    /** The first three plans stay, so they can still be compared. */
    public Season repaired(Plan repaired, List<LotDate> dates, List<Stop> stops) {
        List<Plan> all = Stream.concat(plans.stream().limit(3), Stream.of(repaired)).toList();
        return new Season(id, state, data, all, dates, stops, currentDay, taps, drivers);
    }

    public Season onDay(int day) {
        return new Season(id, state, data, plans, dates, stops, day, taps, drivers);
    }

    public Season withTaps(Taps taps) {
        return new Season(id, state, data, plans, dates, stops, currentDay, taps, drivers);
    }

    /** The rates behind the dates, so the screen can show them. */
    @JsonProperty
    public BadDays badDays() {
        return BadDays.DEFAULT;
    }

    /** How the season goes today: first call first, with the same broken balers. Null before there is a plan. */
    @JsonProperty
    public Plan todayPlan() {
        return plans.isEmpty() ? null : ManualPlanner.phone(data, stops);
    }

    /** The plan that the machines follow now: the repaired one if there is one, otherwise ours. */
    public Plan currentPlan() {
        return plans.getLast();
    }
}
