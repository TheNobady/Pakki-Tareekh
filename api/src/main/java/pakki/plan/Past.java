package pakki.plan;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The work that already happened before a day. A repair can't change it.
 * A finished lot keeps its whole entry. A lot that is only packed keeps its bale slot, and its lift is open again.
 */
record Past(int fromDay, Map<String, LotPlan> work) {

    /** For a new season, nothing has happened yet. */
    static final Past NONE = new Past(0, Map.of());

    static Past before(int fromDay, List<LotPlan> lots) {
        Map<String, LotPlan> work = new HashMap<>();
        for (LotPlan lot : lots) {
            if (lot.liftDay() != null && lot.liftDay() < fromDay) {
                work.put(lot.lotId(), lot);
            } else if (lot.baleDay() != null && lot.baleDay() < fromDay) {
                work.put(lot.lotId(), new LotPlan(lot.lotId(), lot.balerId(), lot.baleDay(), null, null));
            }
        }
        return new Past(fromDay, work);
    }

    boolean isPacked(String lotId) {
        return work.containsKey(lotId);
    }

    boolean isDone(String lotId) {
        return isPacked(lotId) && work.get(lotId).liftDay() != null;
    }
}
