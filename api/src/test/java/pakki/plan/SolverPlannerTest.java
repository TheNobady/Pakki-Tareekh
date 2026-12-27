package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.ortools.Loader;
import java.util.Comparator;
import java.util.List;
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
class SolverPlannerTest {

    @BeforeAll
    static void loadSolver() {
        Loader.loadNativeLibraries();
    }

    @ParameterizedTest
    @CsvSource({
        "FEW,1", "FEW,2", "FEW,3", "FEW,4", "FEW,5", "FEW,6", "FEW,7", "FEW,8", "FEW,9", "FEW,10",
        "TIGHT,1", "TIGHT,2", "TIGHT,3", "TIGHT,4", "TIGHT,5",
        "TIGHT,6", "TIGHT,7", "TIGHT,8", "TIGHT,9", "TIGHT,10",
        "ENOUGH,1", "ENOUGH,2", "ENOUGH,3", "ENOUGH,4", "ENOUGH,5",
        "ENOUGH,6", "ENOUGH,7", "ENOUGH,8", "ENOUGH,9", "ENOUGH,10"
    })
    void passesTheCheckerAndNeverLeavesMoreStraw(Level level, long seed) {
        MockData data = MockDataGenerator.generate(seed, level);
        Plan phone = ManualPlanner.phone(data);
        Plan urgent = ManualPlanner.urgent(data);

        Plan ours = new SolverPlanner(4).plan(data, phone, urgent);

        assertThat(PlanChecker.check(data, List.of(), ours)).isEmpty();
        assertThat(ours.strawLeftTonnes()).isLessThanOrEqualTo(phone.strawLeftTonnes());
        assertThat(ours.strawLeftTonnes()).isLessThanOrEqualTo(urgent.strawLeftTonnes());

        // Each answer the solver reports is better than the one before it.
        assertThat(ours.search().goals()).hasSize(3).allSatisfy(goal ->
                assertThat(goal.found()).isNotEmpty().isSortedAccordingTo(
                        Comparator.comparingDouble(SolverSearch.Found::value).reversed()));
        // A later goal may still find a little more straw, but never less.
        assertThat(ours.search().goals().get(0).found().getLast().value())
                .isGreaterThanOrEqualTo(ours.strawLeftTonnes());
    }

    @Test
    void looksAheadAndPicksTheNearestBuyer() {
        // One baler packs one 40 t lot a day.
        // L01 calls first but can wait. L02 can't.
        MockData data = new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(new Lot("L01", "Keharpur", 0, 0, 40, 0, 1, 1), new Lot("L02", "Keharpur", 0, 0, 40, 0, 0, 2)),
                List.of(new Buyer("FAR", "Far", 9, 0, 100, 1000), new Buyer("NEAR", "Near", 1, 0, 100, 1000)),
                List.of(new Baler("B1", 0, 0)),
                4);

        Plan ours = new SolverPlanner(4).plan(data, ManualPlanner.phone(data), ManualPlanner.urgent(data));

        assertThat(ours.lots()).containsExactly(
                new LotPlan("L01", "B1", 1, "NEAR", 1), new LotPlan("L02", "B1", 0, "NEAR", 0));
        assertThat(ours.provenBest()).isTrue();
    }

    @Test
    void worksEarlyWhenNothingElseMatters() {
        // Straw and distance are the same on every day, so only the spare days decide.
        MockData data = new MockData(
                0,
                Level.TIGHT,
                List.of(),
                List.of(new Lot("L01", "Keharpur", 0, 0, 40, 2, 9, 1)),
                List.of(new Buyer("MILL", "Mill", 1, 0, 100, 1000)),
                List.of(new Baler("B1", 0, 0)),
                4);

        Plan ours = new SolverPlanner(4).plan(data, ManualPlanner.phone(data), ManualPlanner.urgent(data));

        assertThat(ours.lots()).containsExactly(new LotPlan("L01", "B1", 2, "MILL", 2));
    }

    @Test
    void usesTheBestManualPlanWhenTheSolverHasNoTime() {
        // On seed 3, first-call-first leaves less straw than urgent-first.
        MockData data = MockDataGenerator.generate(3, Level.FEW);
        Plan phone = ManualPlanner.phone(data);

        Plan ours = new SolverPlanner(0).plan(data, phone, ManualPlanner.urgent(data));

        assertThat(ours.kind()).isEqualTo(PlanKind.OURS);
        assertThat(ours.lots()).isEqualTo(phone.lots());
        assertThat(ours.provenBest()).isFalse();
    }
}
