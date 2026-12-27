package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.ortools.Loader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.MockDataGenerator;

@Execution(ExecutionMode.CONCURRENT)
class RepairTest {

    @BeforeAll
    static void loadSolver() {
        Loader.loadNativeLibraries();
    }

    /** Starts from the urgent-first plan, because it is quick to make and also has lots that got no truck. */
    @ParameterizedTest
    @CsvSource({
        "FEW,1", "FEW,2", "FEW,3", "FEW,4", "FEW,5", "FEW,6", "FEW,7", "FEW,8", "FEW,9", "FEW,10",
        "TIGHT,1", "TIGHT,2", "TIGHT,3", "TIGHT,4", "TIGHT,5",
        "TIGHT,6", "TIGHT,7", "TIGHT,8", "TIGHT,9", "TIGHT,10",
        "ENOUGH,1", "ENOUGH,2", "ENOUGH,3", "ENOUGH,4", "ENOUGH,5",
        "ENOUGH,6", "ENOUGH,7", "ENOUGH,8", "ENOUGH,9", "ENOUGH,10"
    })
    void keepsThePastAndEveryLimit(Level level, long seed) {
        MockData data = MockDataGenerator.generate(seed, level);
        Plan before = ManualPlanner.urgent(data);
        int fromDay = 5;
        List<Stop> stops = List.of(new Stop("B1", fromDay, 4));
        Map<String, Integer> dates = datesOf(data, before);

        Plan after = new SolverPlanner(3).repair(data, before, stops, fromDay, dates, Taps.NONE).orElseThrow();

        assertThat(PlanChecker.check(data, stops, after)).isEmpty();
        Map<String, LotPlan> newWork = byLot(after);
        for (LotPlan old : before.lots()) {
            LotPlan now = newWork.get(old.lotId());
            if (old.liftDay() != null && old.liftDay() < fromDay) {
                assertThat(now).isEqualTo(old);
            } else if (old.baleDay() != null && old.baleDay() < fromDay) {
                assertThat(now.balerId()).isEqualTo(old.balerId());
                assertThat(now.baleDay()).isEqualTo(old.baleDay());
                assertThat(now.liftDay() == null || now.liftDay() >= fromDay).isTrue();
            } else {
                assertThat(now.baleDay() == null || now.baleDay() >= fromDay).isTrue();
            }
        }
        // Dropping the stopped lots would break this many dates. A repair must not do worse.
        long stoppedLots = before.lots().stream()
                .filter(lot -> lot.liftDay() != null && stops.get(0).covers(lot.balerId(), lot.baleDay()))
                .count();
        assertThat(brokenDates(dates, after)).isLessThanOrEqualTo(stoppedLots);
    }

    /** On the day of the breakdown, B1 already packed one lot and the trucks already took another. */
    @ParameterizedTest
    @CsvSource({"TIGHT,1", "TIGHT,2", "TIGHT,3", "TIGHT,4", "TIGHT,5", "FEW,1", "FEW,2", "FEW,3"})
    void aTapSurvivesARepair(Level level, long seed) {
        MockData data = MockDataGenerator.generate(seed, level);
        Plan before = ManualPlanner.urgent(data);
        int today = 5;
        LotPlan packed = before.lots().stream()
                .filter(lot -> "B1".equals(lot.balerId()) && lot.baleDay() == today).findFirst().orElseThrow();
        LotPlan lifted = before.lots().stream()
                .filter(lot -> lot.liftDay() != null && lot.liftDay() == today).findFirst().orElseThrow();
        Taps taps = Taps.NONE.withBaled(packed.lotId(), today)
                .withBaled(lifted.lotId(), lifted.baleDay()).withLifted(lifted.lotId(), today);
        List<Stop> stops = List.of(new Stop("B1", today, 4));

        Plan after = new SolverPlanner(3).repair(data, before, stops, today, datesOf(data, before), taps).orElseThrow();

        // The checker allows the tapped job on the stopped day, but nothing else.
        assertThat(PlanChecker.check(data, stops, after, taps)).isEmpty();
        assertThat(byLot(after).get(lifted.lotId())).isEqualTo(lifted);
        assertThat(byLot(after).get(packed.lotId()).balerId()).isEqualTo("B1");
        assertThat(byLot(after).get(packed.lotId()).baleDay()).isEqualTo(today);
    }

    @Test
    void anotherBalerTakesOverAndTheDateHolds() {
        MockData data = season(2, lot("L01", 40, 0, 6));
        Plan before = plan(new LotPlan("L01", "B1", 2, "MILL", 2));

        Plan after = repair(data, before, new Stop("B1", 1, 7), Map.of("L01", 3));

        assertThat(after.kind()).isEqualTo(PlanKind.REPAIR);
        assertThat(after.lots().get(0).balerId()).isEqualTo("B2");
        assertThat(after.lots().get(0).liftDay()).isBetween(1, 3);
    }

    @Test
    void aPromisedDateComesBeforeMoreStraw() {
        // The only baler works again on day 2, the last day for both lots. It has room for one of them.
        // L02 has more straw, but L01 has a date.
        MockData data = season(1, lot("L01", 20, 1, 2), lot("L02", 45, 1, 2));
        Plan before = plan(new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", null, null, null, null));

        Plan after = repair(data, before, new Stop("B1", 1, 1), Map.of("L01", 2));

        assertThat(after.lots()).containsExactly(
                new LotPlan("L01", "B1", 2, "MILL", 2), new LotPlan("L02", null, null, null, null));
    }

    @Test
    void aLotWithAnEarlyNoCanStillBeCollected() {
        // L01 can't be saved: its last day is a stopped day. That leaves room for L02 on day 2.
        MockData data = season(1, lot("L01", 45, 1, 1), lot("L02", 45, 1, 2));
        Plan before = plan(new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", null, null, null, null));

        Plan after = repair(data, before, new Stop("B1", 1, 1), Map.of("L01", 1));

        assertThat(after.lots()).containsExactly(
                new LotPlan("L01", null, null, null, null), new LotPlan("L02", "B1", 2, "MILL", 2));
    }

    private static Plan repair(MockData data, Plan before, Stop stop, Map<String, Integer> dates) {
        Plan after = new SolverPlanner(3).repair(data, before, List.of(stop), stop.fromDay(), dates, Taps.NONE).orElseThrow();
        assertThat(PlanChecker.check(data, List.of(stop), after)).isEmpty();
        return after;
    }

    /** The clear-by day of each collected lot, as a farmer would be told. */
    private static Map<String, Integer> datesOf(MockData data, Plan plan) {
        Map<String, LotPlan> work = byLot(plan);
        Map<String, Integer> dates = new HashMap<>();
        for (Lot lot : data.lots()) {
            Integer liftDay = work.get(lot.id()).liftDay();
            if (liftDay != null) {
                dates.put(lot.id(), Math.min(liftDay + 1, lot.sowByDay()));
            }
        }
        return dates;
    }

    private static long brokenDates(Map<String, Integer> dates, Plan plan) {
        return plan.lots().stream()
                .filter(lot -> dates.containsKey(lot.lotId()))
                .filter(lot -> lot.liftDay() == null || lot.liftDay() > dates.get(lot.lotId()))
                .count();
    }

    private static Map<String, LotPlan> byLot(Plan plan) {
        return plan.lots().stream().collect(Collectors.toMap(LotPlan::lotId, Function.identity()));
    }

    private static Plan plan(LotPlan... lots) {
        return new Plan(PlanKind.OURS, List.of(lots), 0, 0, false);
    }

    private static Lot lot(String id, int tonnes, int readyDay, int sowByDay) {
        return new Lot(id, "Keharpur", 0, 0, tonnes, readyDay, sowByDay, 1);
    }

    private static MockData season(int balers, Lot... lots) {
        return new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(lots),
                List.of(new Buyer("MILL", "Mill", 0, 0, 100, 1000)),
                List.of(new Baler("B1", 0, 0), new Baler("B2", 0, 0)).subList(0, balers),
                4);
    }
}
