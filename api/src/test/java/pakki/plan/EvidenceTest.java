package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.ortools.Loader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import pakki.promise.DateStatus;
import pakki.promise.LotDate;
import pakki.promise.Promises;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.MockDataGenerator;
import pakki.season.Travel;

/**
 * Prints the numbers in the README: 30 random TIGHT seasons, four ways to plan each.
 * All plans get their dates from the same stress test and are repaired by the same solver.
 *
 * <p>Run it with: mvn -f api/pom.xml test -Dtest=EvidenceTest -Devidence=1-30
 */
@EnabledIfSystemProperty(named = "evidence", matches = "\\d+-\\d+")
class EvidenceTest {

    private static final Stop BREAKDOWN = new Stop("B1", 5, 4);

    @Test
    void thirtyRandomSeasons() {
        Loader.loadNativeLibraries();
        String[] range = System.getProperty("evidence").split("-");
        SolverPlanner solver = new SolverPlanner(8);
        System.out.println("EVIDENCE seed,plan,tonnesLeft,truckKm,travelKm,pakki,dates,waitingDays,held");
        for (long seed = Long.parseLong(range[0]); seed <= Long.parseLong(range[1]); seed++) {
            MockData data = MockDataGenerator.generate(seed, Level.TIGHT);
            Plan phone = ManualPlanner.phone(data);
            Plan urgent = ManualPlanner.urgent(data);
            Map<String, Plan> plans = new LinkedHashMap<>();
            plans.put("First call first", phone);
            plans.put("Urgent first", urgent);
            plans.put("Solver without the firmness goal", solver.plan(data, phone, urgent, false));
            plans.put("Ours", solver.plan(data, phone, urgent));
            for (Map.Entry<String, Plan> plan : plans.entrySet()) {
                print(seed, plan.getKey(), data, plan.getValue(), solver);
            }
        }
    }

    private static double truckKm(MockData data, Plan plan) {
        Map<String, Lot> lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        Map<String, Buyer> buyers = data.buyers().stream().collect(Collectors.toMap(Buyer::id, Function.identity()));
        return plan.lots().stream()
                .filter(work -> work.liftDay() != null)
                .mapToDouble(work -> Travel.truckKm(lots.get(work.lotId()), buyers.get(work.buyerId())))
                .sum();
    }

    private static void print(long seed, String name, MockData data, Plan plan, SolverPlanner solver) {
        assertThat(PlanChecker.check(data, List.of(), plan)).isEmpty();
        List<LotDate> dates = Promises.give(data, plan, BadDays.DEFAULT);
        long waiting = plan.lots().stream()
                .filter(lot -> lot.liftDay() != null)
                .mapToInt(lot -> lot.liftDay() - lot.baleDay())
                .sum();

        List<Stop> stops = List.of(BREAKDOWN);
        Map<String, Integer> days = dates.stream()
                .filter(date -> date.clearByDay() != null)
                .collect(Collectors.toMap(LotDate::lotId, LotDate::clearByDay));
        Plan repaired = solver.repair(data, plan, stops, BREAKDOWN.fromDay(), days, Taps.NONE).orElseThrow();
        assertThat(PlanChecker.check(data, stops, repaired)).isEmpty();
        long held = Promises.update(data, repaired, dates, stops, BREAKDOWN.fromDay(),
                        StressTest.run(data, repaired, stops, BREAKDOWN.fromDay(), Taps.NONE, BadDays.DEFAULT),
                        BadDays.DEFAULT)
                .stream().filter(date -> date.status() == DateStatus.HELD).count();

        System.out.printf(Locale.ROOT, "EVIDENCE %d,%s,%d,%.0f,%.0f,%d,%d,%d,%d%n",
                seed, name, plan.strawLeftTonnes(), truckKm(data, plan), plan.travelKm(),
                dates.stream().filter(LotDate::pakki).count(), days.size(), waiting, held);
    }
}
