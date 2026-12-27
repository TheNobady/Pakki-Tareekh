package pakki.plan;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What the drivers said is done: the day each lot was baled and lifted, by lot ID.
 * A driver can only tap the jobs of the current day, so a tap always agrees with the plan of that day.
 */
public record Taps(Map<String, Integer> baled, Map<String, Integer> lifted) {

    public static final Taps NONE = new Taps(Map.of(), Map.of());

    public Taps withBaled(String lotId, int day) {
        return new Taps(with(baled, lotId, day), lifted);
    }

    public Taps withLifted(String lotId, int day) {
        return new Taps(baled, with(lifted, lotId, day));
    }

    public Taps withoutBaled(String lotId) {
        return new Taps(with(baled, lotId, null), lifted);
    }

    public Taps withoutLifted(String lotId) {
        return new Taps(baled, with(lifted, lotId, null));
    }

    boolean isBaled(LotPlan work) {
        return work.baleDay() != null && Objects.equals(baled.get(work.lotId()), work.baleDay());
    }

    boolean isLifted(LotPlan work) {
        return work.liftDay() != null && Objects.equals(lifted.get(work.lotId()), work.liftDay());
    }

    private static Map<String, Integer> with(Map<String, Integer> days, String lotId, Integer day) {
        Map<String, Integer> changed = new HashMap<>(days);
        if (day == null) {
            changed.remove(lotId);
        } else {
            changed.put(lotId, day);
        }
        return Map.copyOf(changed);
    }
}
