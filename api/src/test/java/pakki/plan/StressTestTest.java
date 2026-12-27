package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.MockDataGenerator;

/** Each test makes one thing go wrong for certain, so the result can be worked out by hand. */
class StressTestTest {

    private static final BadDays ALWAYS_LATE = new BadDays(100, 0, 1, 0, 100, 1, 0, 90);
    private static final BadDays ALWAYS_A_TRUCK_SHORT = new BadDays(100, 0, 1, 0, 0, 1, 100, 90);
    private static final BadDays ALWAYS_A_WET_DAY = new BadDays(4000, 0, 1, 100, 0, 1, 0, 90);
    private static final BadDays ALWAYS_A_BREAKDOWN = new BadDays(4000, 100, 1, 0, 0, 1, 0, 90);

    @Test
    void withoutBadDaysEveryLotIsClearedOnItsPlannedDay() {
        for (Level level : Level.values()) {
            for (long seed = 1; seed <= 10; seed++) {
                MockData data = MockDataGenerator.generate(seed, level);
                Plan plan = ManualPlanner.urgent(data);
                Map<String, List<Integer>> days = StressTest.run(data, plan, List.of(), 0, Taps.NONE, BadDays.NONE);
                for (LotPlan lot : plan.lots()) {
                    assertThat(days.get(lot.lotId()).indexOf(1))
                            .as("%s, seed %d, %s", lot.lotId(), seed, level)
                            .isEqualTo(lot.liftDay() == null ? -1 : lot.liftDay());
                }
            }
        }
    }

    @Test
    void theSameInputGivesTheSameResult() {
        MockData data = MockDataGenerator.generate(10, Level.TIGHT);
        Plan plan = ManualPlanner.urgent(data);
        assertThat(StressTest.run(data, plan, List.of(), 0, Taps.NONE, BadDays.DEFAULT))
                .isEqualTo(StressTest.run(data, plan, List.of(), 0, Taps.NONE, BadDays.DEFAULT));
    }

    @Test
    void aLateLotSlipsByOneDay() {
        MockData data = season(4, 100, lot("L01", 40, 2, 5));
        assertClearedOnlyOn(3, 100, run(data, ALWAYS_LATE, new LotPlan("L01", "B1", 2, "MILL", 2)).get("L01"));
    }

    @Test
    void aLateLotWithSpareDaysIsStillInTime() {
        // It is ready on day 3 now, and the baler was only planned for day 3.
        MockData data = season(4, 100, lot("L01", 40, 2, 5));
        assertClearedOnlyOn(3, 100, run(data, ALWAYS_LATE, new LotPlan("L01", "B1", 3, "MILL", 3)).get("L01"));
    }

    @Test
    void nobodyComesAfterTheSowByDay() {
        MockData data = season(4, 100, lot("L01", 40, 2, 2));
        assertThat(run(data, ALWAYS_LATE, new LotPlan("L01", "B1", 2, "MILL", 2)).get("L01")).containsOnly(0);
    }

    @Test
    void aBalerCatchesUpOneDayAtATime() {
        // Both lots are late, and 40 + 40 t is too much for one day. L02 must be sown first.
        MockData data = season(4, 100, lot("L01", 40, 2, 9), lot("L02", 40, 2, 8));
        Map<String, List<Integer>> days = run(
                data, ALWAYS_LATE, new LotPlan("L01", "B1", 3, "MILL", 3), new LotPlan("L02", "B1", 2, "MILL", 2));
        assertClearedOnlyOn(3, 100, days.get("L02"));
        assertClearedOnlyOn(4, 100, days.get("L01"));
    }

    @Test
    void aMissingTruckOnlyHurtsIfNoOtherTruckHasTime() {
        MockData one = season(1, 100, lot("L01", 40, 2, 5));
        assertThat(run(one, ALWAYS_A_TRUCK_SHORT, new LotPlan("L01", "B1", 2, "MILL", 2)).get("L01")).containsOnly(0);
        MockData two = season(2, 100, lot("L01", 40, 2, 5));
        assertClearedOnlyOn(
                2, 100, run(two, ALWAYS_A_TRUCK_SHORT, new LotPlan("L01", "B1", 2, "MILL", 2)).get("L01"));
    }

    @Test
    void theBuyersDailyLimitStillCounts() {
        // L01 slips to day 3. There the mill already takes L02, and 40 + 40 t is over its 50 t.
        MockData data = season(4, 50, lot("L01", 40, 2, 9), lot("L02", 40, 2, 5));
        Map<String, List<Integer>> days = run(
                data, ALWAYS_LATE, new LotPlan("L01", "B1", 2, "MILL", 2), new LotPlan("L02", "B2", 3, "MILL", 3));
        // Planned order comes first, so L01 goes on day 3 and L02 on day 4.
        assertClearedOnlyOn(3, 100, days.get("L01"));
        assertClearedOnlyOn(4, 100, days.get("L02"));
    }

    @Test
    void aWetDayAndABreakdownHitOneDayInSixteen() {
        MockData data = season(4, 100, lot("L01", 40, 2, 5));
        for (BadDays rates : List.of(ALWAYS_A_WET_DAY, ALWAYS_A_BREAKDOWN)) {
            List<Integer> days = run(data, rates, new LotPlan("L01", "B1", 2, "MILL", 2)).get("L01");
            assertThat(days.get(2) + days.get(3)).isEqualTo(4000);
            // 4000 / 16 = 250. Chance moves it a little.
            assertThat(days.get(3)).isBetween(190, 310);
        }
    }

    @Test
    void theRealStopCountsAndThePastDoesNotChange() {
        MockData data = season(4, 100, lot("L01", 40, 0, 9), lot("L02", 40, 0, 9), lot("L03", 40, 0, 9));
        Plan plan = plan(
                new LotPlan("L01", "B1", 1, "MILL", 2),
                new LotPlan("L02", "B1", 2, "MILL", 4),
                new LotPlan("L03", "B1", 3, "MILL", 3));
        Map<String, List<Integer>> days =
                StressTest.run(data, plan, List.of(new Stop("B1", 3, 3)), 3, Taps.NONE, BadDays.NONE);
        assertClearedOnlyOn(2, 1, days.get("L01"));
        assertClearedOnlyOn(4, 1, days.get("L02"));
        assertClearedOnlyOn(6, 1, days.get("L03"));
    }

    @Test
    void aTappedJobCanNotGoWrongAnyMore() {
        // Both lots are always late, but the driver already packed L01 today. That uses up B1 for today.
        MockData data = season(4, 100, lot("L01", 40, 2, 9), lot("L02", 40, 0, 9));
        Plan plan = plan(new LotPlan("L01", "B1", 2, "MILL", 2), new LotPlan("L02", "B1", 2, "MILL", 2));
        Map<String, List<Integer>> days =
                StressTest.run(data, plan, List.of(), 2, Taps.NONE.withBaled("L01", 2), ALWAYS_LATE);
        assertClearedOnlyOn(2, 100, days.get("L01"));
        assertClearedOnlyOn(3, 100, days.get("L02"));
    }

    private static void assertClearedOnlyOn(int day, int seasons, List<Integer> days) {
        assertThat(days).hasSize(16);
        assertThat(days.get(day)).isEqualTo(seasons);
        assertThat(days.stream().mapToInt(Integer::intValue).sum()).isEqualTo(seasons);
    }

    private static Map<String, List<Integer>> run(MockData data, BadDays rates, LotPlan... lots) {
        return StressTest.run(data, plan(lots), List.of(), 0, Taps.NONE, rates);
    }

    private static Plan plan(LotPlan... lots) {
        return new Plan(PlanKind.OURS, List.of(lots), 0, 0, false);
    }

    private static Lot lot(String id, int tonnes, int readyDay, int sowByDay) {
        return new Lot(id, "Keharpur", 0, 0, tonnes, readyDay, sowByDay, 1);
    }

    private static MockData season(int trucks, int dailyTonnes, Lot... lots) {
        return new MockData(
                0,
                Level.TIGHT,
                List.of(),
                List.of(lots),
                List.of(new Buyer("MILL", "Mill", 0, 0, dailyTonnes, 1000)),
                List.of(new Baler("B1", 0, 0), new Baler("B2", 0, 0)),
                trucks);
    }
}
