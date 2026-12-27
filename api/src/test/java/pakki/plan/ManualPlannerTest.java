package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.MockDataGenerator;

class ManualPlannerTest {

    @Test
    void bothPlansPassTheCheckerForSeeds1To10() {
        for (Level level : Level.values()) {
            for (long seed = 1; seed <= 10; seed++) {
                MockData data = MockDataGenerator.generate(seed, level);
                for (Plan plan : List.of(ManualPlanner.phone(data), ManualPlanner.urgent(data))) {
                    assertThat(PlanChecker.check(data, List.of(), plan))
                            .as("%s, seed %d, %s", plan.kind(), seed, level)
                            .isEmpty();
                }
            }
        }
    }

    @Test
    void aStopChangesNothingBeforeItAndKeepsEveryLimit() {
        List<Stop> stops = List.of(new Stop("B1", 5, 4), new Stop("B2", 7, 2));
        for (Level level : Level.values()) {
            for (long seed = 1; seed <= 10; seed++) {
                MockData data = MockDataGenerator.generate(seed, level);
                List<LotPlan> normal = ManualPlanner.phone(data).lots();
                Plan stopped = ManualPlanner.phone(data, stops);

                assertThat(PlanChecker.check(data, stops, stopped)).isEmpty();
                for (int i = 0; i < normal.size(); i++) {
                    if (normal.get(i).liftDay() != null && normal.get(i).liftDay() < 5) {
                        assertThat(stopped.lots().get(i)).isEqualTo(normal.get(i));
                    }
                }
            }
        }
    }

    @Test
    void onlyTheOrderDiffers() {
        // One baler can pack only one of these 40 t lots a day.
        // L01 called first, but L02 must be cleared by day 0.
        MockData data = new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(new Lot("L01", "Keharpur", 5, 0, 40, 0, 4, 1), new Lot("L02", "Keharpur", 5, 0, 40, 0, 0, 2)),
                List.of(new Buyer("MILL", "Mill", 5, 0, 100, 1000)),
                List.of(new Baler("B1", 5, 0)),
                4);

        Plan phone = ManualPlanner.phone(data);
        assertThat(phone.lots()).containsExactly(
                new LotPlan("L01", "B1", 0, "MILL", 0), new LotPlan("L02", null, null, null, null));
        assertThat(phone.strawLeftTonnes()).isEqualTo(40);

        Plan urgent = ManualPlanner.urgent(data);
        assertThat(urgent.lots()).containsExactly(
                new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 0));
        assertThat(urgent.strawLeftTonnes()).isZero();
    }
}
