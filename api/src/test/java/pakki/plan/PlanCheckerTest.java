package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;

/**
 * Everything is on one line, so the distances are easy to check by hand:
 * baler at 0 km, L01 at 10 km, buyer at 15 km, L02 at 20 km. Road km = straight km x 1.3.
 *
 * L01: 20 t, 3 trips, 3 x 2 x 6.5 = 39 truck km, 39 / 25 + 3 = 4.56 truck hours.
 * L02: 30 t, 4 trips, 4 x 2 x 6.5 = 52 truck km, 52 / 25 + 4 = 6.08 truck hours.
 * Baler: 13 km to L01 and 13 km more to L02 = 26 km. Total travel = 39 + 52 + 26 = 117 km.
 */
class PlanCheckerTest {

    private static final LotPlan L01 = new LotPlan("L01", "B1", 2, "MILL", 3);
    private static final LotPlan L02 = new LotPlan("L02", "B1", 3, "MILL", 4);

    private final MockData normal = season(1, 40, 60);

    @Test
    void aGoodPlanPasses() {
        assertThat(PlanChecker.check(normal, List.of(), plan(0, 117, L01, L02))).isEmpty();
    }

    @Test
    void aPackedLotWithNoTruckCountsAsStrawLeft() {
        LotPlan leftInField = new LotPlan("L02", "B1", 3, null, null);
        // The baler still drove to it: 39 + 26 = 65 km.
        assertThat(PlanChecker.check(normal, List.of(), plan(30, 65, L01, leftInField))).isEmpty();
    }

    @Test
    void theBalerVisitsTheNearestLotFirstWithinADay() {
        MockData data = season(4, 100, 100, 20, 25);
        LotPlan far = new LotPlan("L02", "B1", 2, "MILL", 3);
        // L02 is now 25 t and 3 trips, so 39 + 39 + 26 = 104 km, although L02 is listed first.
        assertThat(PlanChecker.check(data, List.of(), plan(0, 104, far, L01))).isEmpty();
    }

    @Test
    void l1RejectsWorkOutsideTheWindow() {
        assertOnlyBreaks("L1", normal, new LotPlan("L01", "B1", 1, "MILL", 3), L02);
        assertOnlyBreaks("L1", normal, new LotPlan("L01", "B1", 2, "MILL", 9), L02);
    }

    @Test
    void l1RejectsMissingRepeatedAndHalfEntries() {
        assertOnlyBreaks("L1", normal, L01);
        assertOnlyBreaks("L1", normal, L01, L01, L02);
        assertOnlyBreaks("L1", normal, new LotPlan("L01", null, null, "MILL", 3), L02);
        assertOnlyBreaks("L1", normal, new LotPlan("L01", "B1", null, null, null), L02);
        assertOnlyBreaks("L1", normal, new LotPlan("L01", "B9", 2, "MILL", 3), L02);
    }

    @Test
    void l2RejectsLiftingBeforePacking() {
        assertOnlyBreaks("L2", normal, new LotPlan("L01", "B1", 4, "MILL", 3), new LotPlan("L02", "B1", 3, "MILL", 4));
    }

    @Test
    void l3RejectsTooManyTonnesForABaler() {
        // 20 + 30 = 50 t on day 2. The limit is 45.
        assertOnlyBreaks("L3", normal, L01, new LotPlan("L02", "B1", 2, "MILL", 4));
    }

    @Test
    void l4RejectsTooManyTruckHours() {
        // 4.56 + 6.08 = 10.64 hours on day 4. One truck has 10.
        assertOnlyBreaks("L4", season(1, 100, 100), new LotPlan("L01", "B1", 2, "MILL", 4), L02);
    }

    @Test
    void l5RejectsTooManyTonnesForABuyerInADay() {
        // 50 t on day 4. The buyer takes 40.
        assertOnlyBreaks("L5", season(2, 40, 60), new LotPlan("L01", "B1", 2, "MILL", 4), L02);
    }

    @Test
    void l6RejectsTooManyTonnesForABuyerInTotal() {
        // 50 t over two days. The buyer takes 49 in total.
        assertOnlyBreaks("L6", season(1, 40, 49), L01, L02);
    }

    @Test
    void l7RejectsWorkOnAStoppedDay() {
        Plan plan = plan(0, 117, L01, L02);
        // L02 is packed on day 3.
        assertThat(PlanChecker.check(normal, List.of(new Stop("B1", 3, 1)), plan))
                .hasSize(1).allMatch(problem -> problem.startsWith("L7"));
        assertThat(PlanChecker.check(normal, List.of(new Stop("B1", 4, 7)), plan)).isEmpty();
    }

    @Test
    void aTappedJobMayBeOnTheStoppedDayAndMustStayInThePlan() {
        Plan plan = plan(0, 117, L01, L02);
        List<Stop> stops = List.of(new Stop("B1", 3, 1));
        assertThat(PlanChecker.check(normal, stops, plan, Taps.NONE.withBaled("L02", 3))).isEmpty();
        assertThat(PlanChecker.check(normal, List.of(), plan, Taps.NONE.withBaled("L01", 3)))
                .hasSize(1).allMatch(problem -> problem.startsWith("Tap"));
        assertThat(PlanChecker.check(normal, List.of(), plan, Taps.NONE.withLifted("L02", 3)))
                .hasSize(1).allMatch(problem -> problem.startsWith("Tap"));
    }

    @Test
    void wrongResultsAreRejected() {
        assertThat(PlanChecker.check(normal, List.of(), plan(5, 117, L01, L02))).hasSize(1);
        assertThat(PlanChecker.check(normal, List.of(), plan(0, 116, L01, L02))).hasSize(1);
    }

    /** The claimed results may be wrong too, so only the limits are compared. */
    private static void assertOnlyBreaks(String limit, MockData data, LotPlan... lots) {
        List<String> limits = PlanChecker.check(data, List.of(), plan(0, 117, lots)).stream()
                .filter(problem -> !problem.startsWith("Result"))
                .map(problem -> problem.substring(0, 2))
                .distinct()
                .toList();
        assertThat(limits).containsExactly(limit);
    }

    private static Plan plan(int strawLeft, double km, LotPlan... lots) {
        return new Plan(PlanKind.OURS, List.of(lots), strawLeft, km, false);
    }

    private static MockData season(int trucks, int dailyTonnes, int totalTonnes) {
        return season(trucks, dailyTonnes, totalTonnes, 20, 30);
    }

    private static MockData season(int trucks, int dailyTonnes, int totalTonnes, int tonnes1, int tonnes2) {
        return new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(
                        new Lot("L01", "Keharpur", 10, 0, tonnes1, 2, 8, 1),
                        new Lot("L02", "Keharpur", 20, 0, tonnes2, 2, 8, 2)),
                List.of(new Buyer("MILL", "Mill", 15, 0, dailyTonnes, totalTonnes)),
                List.of(new Baler("B1", 0, 0)),
                trucks);
    }
}
