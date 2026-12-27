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
import pakki.season.Lot;
import pakki.season.MockData;

/** Turns a plan into one date or one early no for each farmer. */
public final class Promises {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Promises() {}

    public static List<LotDate> give(MockData data, Plan plan) {
        Map<String, LotPlan> planOf = plan.lots().stream()
                .collect(Collectors.toMap(LotPlan::lotId, Function.identity()));
        return data.lots().stream()
                .map(lot -> {
                    Integer liftDay = planOf.get(lot.id()).liftDay();
                    return liftDay == null
                            ? new LotDate(lot.id(), newToken(), DateStatus.REFUSED, null, cause(data, plan, lot))
                            : new LotDate(lot.id(), newToken(), DateStatus.PROMISED, clearByDay(lot, liftDay), null);
                })
                .toList();
    }

    /** One extra day absorbs a small delay, but the date is never after the sow-by day. */
    static int clearByDay(Lot lot, int liftDay) {
        return Math.min(liftDay + 1, lot.sowByDay());
    }

    static EarlyNo cause(MockData data, Plan plan, Lot lot) {
        SpareRoom room = new SpareRoom(data, plan, lot);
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
