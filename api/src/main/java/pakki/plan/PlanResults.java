package pakki.plan;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/** Adds the two results to a planner's decisions: straw left and total travel. */
final class PlanResults {

    private PlanResults() {}

    static Plan finish(PlanKind kind, MockData data, List<LotPlan> lotPlans, boolean provenBest) {
        Map<String, Lot> lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        Map<String, Buyer> buyers = data.buyers().stream().collect(Collectors.toMap(Buyer::id, Function.identity()));

        int strawLeft = 0;
        double km = 0;
        for (LotPlan lotPlan : lotPlans) {
            Lot lot = lots.get(lotPlan.lotId());
            if (lotPlan.liftDay() == null) {
                strawLeft += lot.tonnes();
            } else {
                km += Travel.truckKm(lot, buyers.get(lotPlan.buyerId()));
            }
        }
        for (Baler baler : data.balers()) {
            km += balerKm(baler, lotPlans, lots);
        }
        return new Plan(kind, List.copyOf(lotPlans), strawLeft, km, provenBest);
    }

    /** Start point, then the lots day by day, nearest lot first. No return trip. */
    static double balerKm(Baler baler, List<LotPlan> lotPlans, Map<String, Lot> lots) {
        double km = 0;
        double x = baler.x();
        double y = baler.y();
        for (int day = 0; day <= MockData.LAST_DAY; day++) {
            for (Lot lot : WorkOrder.nearestFirst(x, y, WorkOrder.packedOn(lotPlans, lots, baler, day))) {
                km += Travel.km(x, y, lot.x(), lot.y());
                x = lot.x();
                y = lot.y();
            }
        }
        return km;
    }
}
