package pakki.plan;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/**
 * Plans the way a person with a phone and a notebook would: one day at a time, never looking ahead.
 * PHONE and URGENT use the same steps. Only the order of the lots differs.
 */
public final class ManualPlanner {

    private static final Comparator<Lot> MOST_URGENT =
            Comparator.comparingInt(Lot::sowByDay)
                    .thenComparing(Lot::tonnes, Comparator.reverseOrder())
                    .thenComparing(Lot::id);

    private final MockData data;
    private final List<Stop> stops;
    private final Comparator<Lot> packOrder;
    private final Comparator<Lot> liftOrder;

    // Decisions so far, by lot ID.
    private final Map<String, Baler> balerOf = new HashMap<>();
    private final Map<String, Integer> baleDayOf = new HashMap<>();
    private final Map<String, Buyer> buyerOf = new HashMap<>();
    private final Map<String, Integer> liftDayOf = new HashMap<>();

    /** The last lot each baler packed, by baler ID. */
    private final Map<String, Lot> balerIsAt = new HashMap<>();
    private final Map<String, Integer> buyerTotal = new HashMap<>();

    private ManualPlanner(MockData data, List<Stop> stops, PlanKind kind) {
        this.data = data;
        this.stops = stops;
        if (kind == PlanKind.PHONE) {
            packOrder = Comparator.comparingInt(Lot::callRank);
            liftOrder = Comparator.<Lot>comparingInt(lot -> baleDayOf.get(lot.id())).thenComparing(packOrder);
        } else {
            packOrder = MOST_URGENT;
            liftOrder = MOST_URGENT;
        }
    }

    /** First call, first machine. */
    public static Plan phone(MockData data) {
        return phone(data, List.of());
    }

    /**
     * The same, when balers break. It never looks ahead, so the days before a stop come out the same,
     * and after it the caller just sends whichever baler still works.
     */
    public static Plan phone(MockData data, List<Stop> stops) {
        return new ManualPlanner(data, stops, PlanKind.PHONE).plan(PlanKind.PHONE);
    }

    /** Nearest sow-by day, first machine. */
    public static Plan urgent(MockData data) {
        return new ManualPlanner(data, List.of(), PlanKind.URGENT).plan(PlanKind.URGENT);
    }

    private Plan plan(PlanKind kind) {
        for (int day = 0; day <= MockData.LAST_DAY; day++) {
            packOn(day);
            liftOn(day);
        }
        return PlanResults.finish(kind, data, data.lots().stream().map(this::decisionFor).toList(), false);
    }

    private void packOn(int day) {
        Map<String, Integer> packedToday = new HashMap<>();
        List<Lot> waiting = data.lots().stream()
                .filter(lot -> isOpen(lot, day) && !baleDayOf.containsKey(lot.id()))
                .sorted(packOrder)
                .toList();
        for (Lot lot : waiting) {
            Optional<Baler> nearest = data.balers().stream()
                    .filter(baler -> stops.stream().noneMatch(stop -> stop.covers(baler.id(), day)))
                    .filter(baler -> packedToday.getOrDefault(baler.id(), 0) + lot.tonnes()
                            <= Limits.BALER_TONNES_PER_DAY)
                    .min(Comparator.comparingDouble(baler -> kmTo(lot, baler)));
            nearest.ifPresent(baler -> {
                packedToday.merge(baler.id(), lot.tonnes(), Integer::sum);
                balerIsAt.put(baler.id(), lot);
                balerOf.put(lot.id(), baler);
                baleDayOf.put(lot.id(), day);
            });
        }
    }

    private void liftOn(int day) {
        double hoursLeft = data.trucks() * Limits.HOURS_PER_TRUCK_PER_DAY;
        Map<String, Integer> takenToday = new HashMap<>();
        List<Lot> waiting = data.lots().stream()
                .filter(lot -> isOpen(lot, day) && baleDayOf.containsKey(lot.id()) && !liftDayOf.containsKey(lot.id()))
                .sorted(liftOrder)
                .toList();
        for (Lot lot : waiting) {
            Optional<Buyer> nearest = data.buyers().stream()
                    .filter(buyer -> takenToday.getOrDefault(buyer.id(), 0) + lot.tonnes() <= buyer.dailyTonnes())
                    .filter(buyer -> buyerTotal.getOrDefault(buyer.id(), 0) + lot.tonnes() <= buyer.totalTonnes())
                    .min(Comparator.comparingDouble(buyer -> Travel.km(lot.x(), lot.y(), buyer.x(), buyer.y())));
            if (nearest.isEmpty() || Travel.truckHours(lot, nearest.get()) > hoursLeft) {
                continue; // Try again tomorrow.
            }
            Buyer buyer = nearest.get();
            hoursLeft -= Travel.truckHours(lot, buyer);
            takenToday.merge(buyer.id(), lot.tonnes(), Integer::sum);
            buyerTotal.merge(buyer.id(), lot.tonnes(), Integer::sum);
            buyerOf.put(lot.id(), buyer);
            liftDayOf.put(lot.id(), day);
        }
    }

    private static boolean isOpen(Lot lot, int day) {
        return day >= lot.readyDay() && day <= lot.sowByDay();
    }

    private double kmTo(Lot lot, Baler baler) {
        Lot last = balerIsAt.get(baler.id());
        return last == null
                ? Travel.km(baler.x(), baler.y(), lot.x(), lot.y())
                : Travel.km(last.x(), last.y(), lot.x(), lot.y());
    }

    private LotPlan decisionFor(Lot lot) {
        Baler baler = balerOf.get(lot.id());
        Buyer buyer = buyerOf.get(lot.id());
        return new LotPlan(
                lot.id(),
                baler == null ? null : baler.id(),
                baleDayOf.get(lot.id()),
                buyer == null ? null : buyer.id(),
                liftDayOf.get(lot.id()));
    }
}
