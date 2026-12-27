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
 * version goes up by one with every change, so two changes at the same moment can't overwrite each other.
 * openStops are breakdowns whose repair still runs. Until it is done, no driver can tap and the day stays.
 * currentDay is the day the season is on. The coordinator moves it, and every screen reads it.
 */
public record Season(
        UUID id,
        int version,
        SeasonState state,
        MockData data,
        List<Plan> plans,
        List<LotDate> dates,
        List<Stop> stops,
        List<Stop> openStops,
        int currentDay,
        Taps taps,
        List<DriverLink> drivers) {

    /** A new season. */
    public Season(UUID id, MockData data) {
        this(id, 0, SeasonState.DRAFT, data, List.of(), List.of(), List.of(), List.of(), 0, Taps.NONE, List.of());
    }

    public Season planned(List<Plan> plans) {
        return new Season(id, version + 1, SeasonState.PLANNED, data, plans, dates, stops, openStops, currentDay, taps, drivers);
    }

    public Season issued(List<LotDate> dates, List<DriverLink> drivers) {
        return new Season(id, version + 1, SeasonState.ISSUED, data, plans, dates, stops, openStops, currentDay, taps, drivers);
    }

    /** A baler broke, and the plan is not repaired yet. */
    public Season broken(Stop stop) {
        Stream<Stop> others = openStops.stream().filter(open -> !open.balerId().equals(stop.balerId()));
        return withOpenStops(Stream.concat(others, Stream.of(stop)).toList());
    }

    /** No repair was found, so the plan goes on as if nothing had been reported. */
    public Season withoutOpenStops() {
        return withOpenStops(List.of());
    }

    private Season withOpenStops(List<Stop> open) {
        return new Season(id, version + 1, state, data, plans, dates, stops, open, currentDay, taps, drivers);
    }

    /** The first three plans stay, so they can still be compared. */
    public Season repaired(Plan repaired, List<LotDate> dates) {
        List<Plan> all = Stream.concat(plans.stream().limit(3), Stream.of(repaired)).toList();
        return new Season(
                id, version + 1, state, data, all, dates, allStops(), List.of(), currentDay, taps, drivers);
    }

    /** The stops in the plan and the ones still to be repaired. */
    public List<Stop> allStops() {
        return Stream.concat(stops.stream(), openStops.stream()).toList();
    }

    public Season onDay(int day) {
        return new Season(id, version + 1, state, data, plans, dates, stops, openStops, day, taps, drivers);
    }

    public Season withTaps(Taps taps) {
        return new Season(id, version + 1, state, data, plans, dates, stops, openStops, currentDay, taps, drivers);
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
