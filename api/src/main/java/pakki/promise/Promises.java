package pakki.promise;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.plan.BadDays;
import pakki.plan.LotPlan;
import pakki.plan.Plan;
import pakki.plan.SpareRoom;
import pakki.plan.Stop;
import pakki.plan.StressTest;
import pakki.season.Lot;
import pakki.season.MockData;

/**
 * Turns a plan into one date or one early no for each farmer.
 * The date comes from the stress test: the first day on which enough test seasons had emptied the field.
 */
public final class Promises {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Promises() {}

    /** The first dates of a season. */
    public static List<LotDate> give(MockData data, Plan plan, BadDays rates) {
        Map<String, List<Integer>> tested = StressTest.run(data, plan, List.of(), 0, rates);
        Map<String, LotPlan> planOf = byLot(plan);
        return data.lots().stream()
                .map(lot -> {
                    Integer liftDay = planOf.get(lot.id()).liftDay();
                    return liftDay == null
                            ? refused(lot, newToken(), cause(data, plan, lot, List.of(), 0), null)
                            : promised(lot, newToken(), DateStatus.PROMISED, tested.get(lot.id()), rates, null);
                })
                .toList();
    }

    /**
     * The dates after a repair. Each farmer keeps the same link.
     * The new plan is tested again from the stop on, so a date that holds can still turn from pakki to kacchi.
     */
    public static List<LotDate> update(
            MockData data, Plan repaired, List<LotDate> before, List<Stop> stops, int fromDay, BadDays rates) {
        Map<String, List<Integer>> tested = StressTest.run(data, repaired, stops, fromDay, rates);
        Map<String, LotPlan> planOf = byLot(repaired);
        Map<String, Lot> lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        return before.stream()
                .map(old -> {
                    Lot lot = lots.get(old.lotId());
                    Integer oldDay = old.clearByDay();
                    Integer liftDay = planOf.get(old.lotId()).liftDay();
                    if (liftDay == null) {
                        return refused(lot, old.token(), cause(data, repaired, lot, stops, fromDay), oldDay);
                    }
                    if (oldDay != null && liftDay <= oldDay) {
                        // The truck still comes in time, so the farmer sees no change.
                        return dated(
                                lot, old.token(), DateStatus.HELD, oldDay, tested.get(lot.id()), rates, oldDay);
                    }
                    DateStatus status = oldDay == null ? DateStatus.PROMISED : DateStatus.MOVED;
                    return promised(lot, old.token(), status, tested.get(lot.id()), rates, oldDay);
                })
                .toList();
    }

    /** The first day that is firm enough, or the sow-by day if there is none. Then the date is kacchi. */
    private static LotDate promised(
            Lot lot, String token, DateStatus status, List<Integer> dayCounts, BadDays rates, Integer oldDay) {
        int day = 0;
        while (day < lot.sowByDay() && percentBy(day, dayCounts, rates) < rates.firmPercent()) {
            day++;
        }
        return dated(lot, token, status, day, dayCounts, rates, oldDay);
    }

    private static LotDate dated(
            Lot lot, String token, DateStatus status, int day, List<Integer> dayCounts, BadDays rates, Integer oldDay) {
        int percent = percentBy(day, dayCounts, rates);
        boolean pakki = percent >= rates.firmPercent();
        return new LotDate(lot.id(), token, status, day, pakki, percent, dayCounts, null, oldDay);
    }

    /** In how many of 100 test seasons the field was empty by this day. Rounded down, so it never looks better. */
    private static int percentBy(int day, List<Integer> dayCounts, BadDays rates) {
        return dayCounts.subList(0, day + 1).stream().mapToInt(Integer::intValue).sum() * 100 / rates.seasons();
    }

    private static LotDate refused(Lot lot, String token, EarlyNo cause, Integer oldDay) {
        return new LotDate(lot.id(), token, DateStatus.REFUSED, null, false, null, List.of(), cause, oldDay);
    }

    private static Map<String, LotPlan> byLot(Plan plan) {
        return plan.lots().stream().collect(Collectors.toMap(LotPlan::lotId, Function.identity()));
    }

    static EarlyNo cause(MockData data, Plan plan, Lot lot, List<Stop> stops, int fromDay) {
        SpareRoom room = new SpareRoom(data, plan, lot, stops, fromDay);
        if (!room.balerHasRoom()) {
            return EarlyNo.NO_BALER;
        }
        if (!room.truckHasRoom()) {
            return EarlyNo.NO_TRUCK;
        }
        if (!room.buyerHasRoom()) {
            return EarlyNo.BUYER_FULL;
        }
        return EarlyNo.NO_TIME;
    }

    /** 16 random bytes, so nobody can guess another farmer's link. */
    private static String newToken() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
