package pakki.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.season.Baler;
import pakki.season.Lot;
import pakki.season.MockData;

/**
 * Makes the baler routes shorter by moving one lot to another baler or an earlier day,
 * or by swapping two lots of the same day. Work never moves to a later day, so no date gets less firm.
 * It never touches a lift, so the straw left, the dates and the truck distance stay the same.
 * It also leaves past work and stopped days alone.
 */
final class BalerRoutes {

    private final MockData data;
    private final List<Stop> stops;
    private final int fromDay;
    private final Map<String, Lot> lots;
    private final List<LotPlan> plan;
    private final long endTime;
    private double km;

    private BalerRoutes(MockData data, List<Stop> stops, int fromDay, List<LotPlan> plan, double seconds) {
        this.data = data;
        this.stops = stops;
        this.fromDay = fromDay;
        this.lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        this.plan = new ArrayList<>(plan);
        this.endTime = System.nanoTime() + (long) (seconds * 1e9);
        this.km = totalKm();
    }

    static List<LotPlan> shorten(
            MockData data, List<Stop> stops, int fromDay, List<LotPlan> plan, double seconds) {
        BalerRoutes routes = new BalerRoutes(data, stops, fromDay, plan, seconds);
        // Each pass tries every move and swap. Stop when a whole pass finds nothing better.
        boolean better = true;
        while (better && routes.hasTime()) {
            better = routes.tryMoves() | routes.trySwaps();
        }
        return List.copyOf(routes.plan);
    }

    private boolean tryMoves() {
        boolean better = false;
        for (int i = 0; i < plan.size(); i++) {
            if (!canMove(plan.get(i))) {
                continue;
            }
            int lastDay = plan.get(i).baleDay();
            for (Baler baler : data.balers()) {
                for (int day = fromDay; day <= lastDay && hasTime(); day++) {
                    better |= keepIfShorter(i, withSlot(plan.get(i), baler.id(), day), i, null);
                }
            }
        }
        return better;
    }

    private boolean trySwaps() {
        boolean better = false;
        for (int i = 0; i < plan.size(); i++) {
            for (int j = i + 1; j < plan.size() && hasTime(); j++) {
                LotPlan a = plan.get(i);
                LotPlan b = plan.get(j);
                if (canMove(a) && canMove(b) && a.baleDay().equals(b.baleDay())) {
                    better |= keepIfShorter(
                            i, withSlot(a, b.balerId(), b.baleDay()), j, withSlot(b, a.balerId(), a.baleDay()));
                }
            }
        }
        return better;
    }

    /** Makes the change, then undoes it unless it keeps every limit and shortens the routes. */
    private boolean keepIfShorter(int i, LotPlan newI, int j, LotPlan newJ) {
        LotPlan oldI = plan.get(i);
        LotPlan oldJ = plan.get(j);
        plan.set(i, newI);
        if (newJ != null) {
            plan.set(j, newJ);
        }
        if (isAllowed(plan.get(i)) && isAllowed(plan.get(j))) {
            double newKm = totalKm();
            // The tiny margin stops endless changes caused by rounding.
            if (newKm < km - 1e-6) {
                km = newKm;
                return true;
            }
        }
        plan.set(j, oldJ);
        plan.set(i, oldI);
        return false;
    }

    /** Not packed at all, or packed in the past: there is nothing to move. */
    private boolean canMove(LotPlan lotPlan) {
        return lotPlan.baleDay() != null && lotPlan.baleDay() >= fromDay;
    }

    /** Packed inside the lot's window, not after its lift, by a working baler with room that day. */
    private boolean isAllowed(LotPlan lotPlan) {
        Lot lot = lots.get(lotPlan.lotId());
        int lastDay = lotPlan.liftDay() == null ? lot.sowByDay() : lotPlan.liftDay();
        if (lotPlan.baleDay() < lot.readyDay() || lotPlan.baleDay() > lastDay) {
            return false;
        }
        if (stops.stream().anyMatch(stop -> stop.covers(lotPlan.balerId(), lotPlan.baleDay()))) {
            return false;
        }
        int tonnes = 0;
        for (LotPlan other : plan) {
            if (lotPlan.balerId().equals(other.balerId()) && lotPlan.baleDay().equals(other.baleDay())) {
                tonnes += lots.get(other.lotId()).tonnes();
            }
        }
        return tonnes <= Limits.BALER_TONNES_PER_DAY;
    }

    private double totalKm() {
        return data.balers().stream().mapToDouble(baler -> PlanResults.balerKm(baler, plan, lots)).sum();
    }

    private boolean hasTime() {
        return System.nanoTime() < endTime;
    }

    private static LotPlan withSlot(LotPlan lotPlan, String balerId, int day) {
        return new LotPlan(lotPlan.lotId(), balerId, day, lotPlan.buyerId(), lotPlan.liftDay());
    }
}
