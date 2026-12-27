package pakki.plan;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The work that already happened: everything planned before a day, and everything a driver tapped.
 * A repair can't change it.
 * A finished lot keeps its whole entry. A lot that is only packed keeps its bale slot, and its lift is open again.
 */
record Past(int fromDay, Map<String, LotPlan> work) {

    /** For a new season, nothing has happened yet. */
    static final Past NONE = new Past(0, Map.of());

    static Past before(int fromDay, List<LotPlan> lots, Taps taps) {
        Map<String, LotPlan> work = new HashMap<>();
        for (LotPlan lot : lots) {
            if (taps.isLifted(lot) || (lot.liftDay() != null && lot.liftDay() < fromDay)) {
                work.put(lot.lotId(), lot);
            } else if (taps.isBaled(lot) || (lot.baleDay() != null && lot.baleDay() < fromDay)) {
                work.put(lot.lotId(), new LotPlan(lot.lotId(), lot.balerId(), lot.baleDay(), null, null));
            }
        }
        return new Past(fromDay, work);
    }

    boolean wasLifted(String lotId, String buyerId, int day) {
        return isDone(lotId) && work.get(lotId).buyerId().equals(buyerId) && work.get(lotId).liftDay() == day;
    }

    boolean isPacked(String lotId) {
        return work.containsKey(lotId);
    }

    boolean isDone(String lotId) {
        return isPacked(lotId) && work.get(lotId).liftDay() != null;
    }
}
