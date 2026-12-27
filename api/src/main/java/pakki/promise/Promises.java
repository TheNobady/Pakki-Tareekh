package pakki.promise;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.plan.LotPlan;
import pakki.plan.Plan;
import pakki.plan.SpareRoom;
import pakki.plan.Stop;
import pakki.season.Lot;
import pakki.season.MockData;

/** Turns a plan into one date or one early no for each farmer. */
public final class Promises {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Promises() {}

    /** The first dates of a season. */
    public static List<LotDate> give(MockData data, Plan plan) {
        Map<String, LotPlan> planOf = byLot(plan);
        return data.lots().stream()
                .map(lot -> {
                    Integer liftDay = planOf.get(lot.id()).liftDay();
                    return liftDay == null
                            ? refused(lot, newToken(), cause(data, plan, lot, List.of(), 0), null)
                            : new LotDate(
                                    lot.id(), newToken(), DateStatus.PROMISED, clearByDay(lot, liftDay), null, null);
                })
                .toList();
    }

    /** The dates after a repair. Each farmer keeps the same link. */
    public static List<LotDate> update(
            MockData data, Plan repaired, List<LotDate> before, List<Stop> stops, int fromDay) {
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
                        return new LotDate(lot.id(), old.token(), DateStatus.HELD, oldDay, null, oldDay);
                    }
                    DateStatus status = oldDay == null ? DateStatus.PROMISED : DateStatus.MOVED;
                    return new LotDate(lot.id(), old.token(), status, clearByDay(lot, liftDay), null, oldDay);
                })
                .toList();
    }

    private static LotDate refused(Lot lot, String token, EarlyNo cause, Integer oldDay) {
        return new LotDate(lot.id(), token, DateStatus.REFUSED, null, cause, oldDay);
    }

    private static Map<String, LotPlan> byLot(Plan plan) {
        return plan.lots().stream().collect(Collectors.toMap(LotPlan::lotId, Function.identity()));
    }

    /** One extra day absorbs a small delay, but the date is never after the sow-by day. */
    static int clearByDay(Lot lot, int liftDay) {
        return Math.min(liftDay + 1, lot.sowByDay());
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
