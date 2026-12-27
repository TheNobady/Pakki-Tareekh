package pakki.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.season.Baler;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/** The order in which the machines do the jobs of one day. */
public final class WorkOrder {

    private WorkOrder() {}

    /** The lots a baler packs on a day, nearest first from where it ended the days before. */
    public static List<Lot> balerDay(MockData data, Plan plan, Baler baler, int day) {
        Map<String, Lot> lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        double x = baler.x();
        double y = baler.y();
        for (int each = 0; each < day; each++) {
            List<Lot> visited = nearestFirst(x, y, packedOn(plan.lots(), lots, baler, each));
            if (!visited.isEmpty()) {
                x = visited.getLast().x();
                y = visited.getLast().y();
            }
        }
        return nearestFirst(x, y, packedOn(plan.lots(), lots, baler, day));
    }

    /** The lots the trucks lift on a day. The lot that must be sown first goes first. */
    public static List<LotPlan> truckDay(MockData data, Plan plan, int day) {
        Map<String, Integer> sowByDay = data.lots().stream().collect(Collectors.toMap(Lot::id, Lot::sowByDay));
        return plan.lots().stream()
                .filter(work -> work.liftDay() != null && work.liftDay() == day)
                .sorted(Comparator.<LotPlan>comparingInt(work -> sowByDay.get(work.lotId())).thenComparing(LotPlan::lotId))
                .toList();
    }

    static List<Lot> packedOn(List<LotPlan> work, Map<String, Lot> lots, Baler baler, int day) {
        return work.stream()
                .filter(each -> baler.id().equals(each.balerId()) && each.baleDay() == day)
                .map(each -> lots.get(each.lotId()))
                .toList();
    }

    static List<Lot> nearestFirst(double x, double y, List<Lot> lots) {
        List<Lot> toVisit = new ArrayList<>(lots);
        List<Lot> visited = new ArrayList<>();
        while (!toVisit.isEmpty()) {
            double fromX = x;
            double fromY = y;
            Lot nearest = toVisit.stream()
                    .min(Comparator.comparingDouble(lot -> Travel.km(fromX, fromY, lot.x(), lot.y())))
                    .orElseThrow();
            visited.add(nearest);
            toVisit.remove(nearest);
            x = nearest.x();
            y = nearest.y();
        }
        return visited;
    }
}
