package pakki.plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;

/**
 * Tests a finished plan against limits L1 to L7 and works out both results again.
 * It shares no rules or distance code with the planners, so one mistake can't hide in both places.
 */
public final class PlanChecker {

    private static final int BALER_TONNES_PER_DAY = 45;
    private static final double TRUCK_HOURS_PER_DAY = 10;
    private static final double TRUCK_TONNES = 9;
    private static final double TRUCK_SPEED = 25;
    private static final double ROAD_FACTOR = 1.3;
    /** Allows for tiny rounding differences in decimal numbers. */
    private static final double TOLERANCE = 1e-6;

    private final MockData data;
    private final List<Stop> stops;
    private final Plan plan;
    private final Taps taps;
    private final Map<String, Lot> lots;
    private final Map<String, Baler> balers;
    private final Map<String, Buyer> buyers;
    private final List<String> problems = new ArrayList<>();

    private PlanChecker(MockData data, List<Stop> stops, Plan plan, Taps taps) {
        this.data = data;
        this.stops = stops;
        this.plan = plan;
        this.taps = taps;
        this.lots = byId(data.lots(), Lot::id);
        this.balers = byId(data.balers(), Baler::id);
        this.buyers = byId(data.buyers(), Buyer::id);
    }

    /** Returns every problem found. An empty list means the plan is good. */
    public static List<String> check(MockData data, List<Stop> stops, Plan plan) {
        return check(data, stops, plan, Taps.NONE);
    }

    /** The same, when drivers already tapped some jobs. The plan must agree with every tap. */
    public static List<String> check(MockData data, List<Stop> stops, Plan plan, Taps taps) {
        PlanChecker checker = new PlanChecker(data, stops, plan, taps);
        checker.checkEntries();
        // The other checks need complete entries with known IDs.
        if (checker.problems.isEmpty()) {
            checker.checkDays();
            checker.checkTaps();
            checker.checkBalerTonnes();
            checker.checkTruckHours();
            checker.checkBuyers();
            checker.checkResults();
        }
        return List.copyOf(checker.problems);
    }

    /** L1: every lot has one entry, with a full bale slot before it can have a lift slot. */
    private void checkEntries() {
        Map<String, Integer> entries = new HashMap<>();
        for (LotPlan entry : plan.lots()) {
            entries.merge(entry.lotId(), 1, Integer::sum);
            boolean packed = entry.baleDay() != null;
            boolean lifted = entry.liftDay() != null;
            require(lots.containsKey(entry.lotId()), "L1: unknown lot " + entry.lotId());
            require(packed == (entry.balerId() != null), "L1: half a bale slot for " + entry.lotId());
            require(lifted == (entry.buyerId() != null), "L1: half a lift slot for " + entry.lotId());
            require(packed || !lifted, "L1: lifted but never packed: " + entry.lotId());
            require(entry.balerId() == null || balers.containsKey(entry.balerId()), "L1: unknown baler " + entry.balerId());
            require(entry.buyerId() == null || buyers.containsKey(entry.buyerId()), "L1: unknown buyer " + entry.buyerId());
        }
        for (String lotId : lots.keySet()) {
            int count = entries.getOrDefault(lotId, 0);
            require(count == 1, "L1: " + lotId + " has " + count + " entries");
        }
    }

    /** L1: days inside the lot's window. L2: packed before lifted. L7: no work on stopped days. */
    private void checkDays() {
        for (LotPlan entry : plan.lots()) {
            Lot lot = lots.get(entry.lotId());
            for (Integer day : new Integer[] {entry.baleDay(), entry.liftDay()}) {
                require(day == null || (day >= lot.readyDay() && day <= lot.sowByDay()),
                        "L1: " + lot.id() + " has work on day " + day + ", outside its window");
            }
            if (entry.liftDay() != null) {
                require(entry.baleDay() <= entry.liftDay(), "L2: " + lot.id() + " is lifted before it is packed");
            }
            for (Stop stop : stops) {
                boolean packedDuringStop = stop.balerId().equals(entry.balerId())
                        && entry.baleDay() >= stop.fromDay()
                        && entry.baleDay() < stop.fromDay() + stop.days();
                // A driver can finish a job and break down later on the same day.
                boolean finished = entry.baleDay() != null && entry.baleDay().equals(taps.baled().get(entry.lotId()));
                require(!packedDuringStop || finished, "L7: " + entry.balerId() + " is stopped on day " + entry.baleDay());
            }
        }
    }

    /** What a driver tapped has happened, so no plan may say something else. */
    private void checkTaps() {
        for (LotPlan entry : plan.lots()) {
            Integer baled = taps.baled().get(entry.lotId());
            Integer lifted = taps.lifted().get(entry.lotId());
            require(baled == null || baled.equals(entry.baleDay()), "Tap: " + entry.lotId() + " was baled on day " + baled);
            require(lifted == null || lifted.equals(entry.liftDay()), "Tap: " + entry.lotId() + " was lifted on day " + lifted);
        }
    }

    /** L3 */
    private void checkBalerTonnes() {
        Map<String, Integer> tonnes = new HashMap<>();
        for (LotPlan entry : packed()) {
            tonnes.merge(entry.balerId() + " on day " + entry.baleDay(), lots.get(entry.lotId()).tonnes(), Integer::sum);
        }
        tonnes.forEach((slot, sum) -> require(sum <= BALER_TONNES_PER_DAY, "L3: " + sum + " t for " + slot));
    }

    /** L4 */
    private void checkTruckHours() {
        Map<Integer, Double> hours = new HashMap<>();
        for (LotPlan entry : lifted()) {
            double driving = truckKm(entry) / TRUCK_SPEED;
            hours.merge(entry.liftDay(), driving + trips(entry), Double::sum);
        }
        double available = data.trucks() * TRUCK_HOURS_PER_DAY;
        hours.forEach((day, sum) -> require(sum <= available + TOLERANCE, "L4: " + sum + " truck hours on day " + day));
    }

    /** L5 and L6 */
    private void checkBuyers() {
        for (Buyer buyer : data.buyers()) {
            Map<Integer, Integer> daily = new HashMap<>();
            int total = 0;
            for (LotPlan entry : lifted()) {
                if (entry.buyerId().equals(buyer.id())) {
                    int tonnes = lots.get(entry.lotId()).tonnes();
                    daily.merge(entry.liftDay(), tonnes, Integer::sum);
                    total += tonnes;
                }
            }
            daily.forEach((day, sum) ->
                    require(sum <= buyer.dailyTonnes(), "L5: " + sum + " t to " + buyer.id() + " on day " + day));
            require(total <= buyer.totalTonnes(), "L6: " + total + " t in total to " + buyer.id());
        }
    }

    private void checkResults() {
        int strawLeft = data.lots().stream().mapToInt(Lot::tonnes).sum()
                - lifted().stream().mapToInt(entry -> lots.get(entry.lotId()).tonnes()).sum();
        double km = lifted().stream().mapToDouble(this::truckKm).sum()
                + data.balers().stream().mapToDouble(this::balerKm).sum();
        require(plan.strawLeftTonnes() == strawLeft,
                "Result: straw left is " + strawLeft + " t, not " + plan.strawLeftTonnes());
        require(Math.abs(plan.travelKm() - km) <= TOLERANCE, "Result: travel is " + km + " km, not " + plan.travelKm());
    }

    private double truckKm(LotPlan entry) {
        Lot lot = lots.get(entry.lotId());
        Buyer buyer = buyers.get(entry.buyerId());
        return trips(entry) * 2 * roadKm(lot.x(), lot.y(), buyer.x(), buyer.y());
    }

    private double trips(LotPlan entry) {
        return Math.ceil(lots.get(entry.lotId()).tonnes() / TRUCK_TONNES);
    }

    /** From the start point through the lots day by day, always to the nearest one left. No return trip. */
    private double balerKm(Baler baler) {
        Map<Integer, List<Lot>> lotsByDay = packed().stream()
                .filter(entry -> entry.balerId().equals(baler.id()))
                .collect(Collectors.groupingBy(
                        LotPlan::baleDay, Collectors.mapping(entry -> lots.get(entry.lotId()), Collectors.toList())));
        double km = 0;
        double x = baler.x();
        double y = baler.y();
        for (int day : lotsByDay.keySet().stream().sorted().toList()) {
            List<Lot> left = new ArrayList<>(lotsByDay.get(day));
            while (!left.isEmpty()) {
                double fromX = x;
                double fromY = y;
                Lot next = left.stream()
                        .min(Comparator.comparingDouble(lot -> roadKm(fromX, fromY, lot.x(), lot.y())))
                        .orElseThrow();
                km += roadKm(x, y, next.x(), next.y());
                x = next.x();
                y = next.y();
                left.remove(next);
            }
        }
        return km;
    }

    private static double roadKm(double x1, double y1, double x2, double y2) {
        double east = x1 - x2;
        double north = y1 - y2;
        return ROAD_FACTOR * Math.sqrt(east * east + north * north);
    }

    private List<LotPlan> packed() {
        return plan.lots().stream().filter(entry -> entry.baleDay() != null).toList();
    }

    private List<LotPlan> lifted() {
        return plan.lots().stream().filter(entry -> entry.liftDay() != null).toList();
    }

    private void require(boolean ok, String problem) {
        if (!ok) {
            problems.add(problem);
        }
    }

    private static <T> Map<String, T> byId(List<T> items, Function<T, String> id) {
        return items.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
