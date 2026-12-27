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

class BalerRoutesTest {

    @Test
    void swapsTwoLotsWhenNeitherCanMoveAlone() {
        // Two 40 t lots can't share a baler. B1 starts at km 0 and B2 at km 30, so each has the far lot.
        List<LotPlan> plan = List.of(new LotPlan("L01", "B2", 0, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 1));

        assertThat(shorten(2, 40, plan)).containsExactly(
                new LotPlan("L01", "B1", 0, "MILL", 1), new LotPlan("L02", "B2", 0, "MILL", 1));
    }

    @Test
    void neverMovesWorkToALaterDay() {
        // Going to km 20 and back to km 10 is 39 road km. The other way round is 26, but L02 would be a day later.
        List<LotPlan> plan = List.of(new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 1));

        assertThat(shorten(1, 40, plan)).isEqualTo(plan);
    }

    @Test
    void movesALotToAnotherDay() {
        // Two 20 t lots fit in one day, so the baler can visit both on the way out.
        List<LotPlan> plan = List.of(new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 0));

        assertThat(shorten(1, 20, plan)).containsExactly(
                new LotPlan("L01", "B1", 0, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 0));
    }

    @Test
    void neverPacksALotAfterItsLift() {
        // The swap would be shorter, but L02 is lifted on day 0.
        List<LotPlan> plan = List.of(new LotPlan("L01", "B1", 1, "MILL", 1), new LotPlan("L02", "B1", 0, "MILL", 0));

        assertThat(shorten(1, 40, plan)).isEqualTo(plan);
    }

    @Test
    void aRealSeasonGetsShorterAndKeepsItsLifts() {
        MockData data = MockDataGenerator.generate(10, Level.FEW);
        Plan before = ManualPlanner.urgent(data);

        List<LotPlan> lots = BalerRoutes.shorten(data, List.of(), Past.NONE, before.lots(), 0.5);
        Plan after = PlanResults.finish(PlanKind.URGENT, data, lots, false);

        assertThat(PlanChecker.check(data, List.of(), after)).isEmpty();
        assertThat(after.travelKm()).isLessThan(before.travelKm());
        assertThat(after.lots()).extracting(LotPlan::liftDay)
                .isEqualTo(before.lots().stream().map(LotPlan::liftDay).toList());
        for (int i = 0; i < before.lots().size(); i++) {
            Integer oldDay = before.lots().get(i).baleDay();
            assertThat(oldDay == null || after.lots().get(i).baleDay() <= oldDay).isTrue();
        }
    }

    /** B1 starts at km 0 and B2 at km 30. L01 is at km 10 and L02 at km 20, both open on days 0 and 1. */
    private static List<LotPlan> shorten(int balers, int tonnesEach, List<LotPlan> plan) {
        MockData data = new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(
                        new Lot("L01", "Keharpur", 10, 0, tonnesEach, 0, 1, 1),
                        new Lot("L02", "Keharpur", 20, 0, tonnesEach, 0, 1, 2)),
                List.of(new Buyer("MILL", "Mill", 15, 0, 100, 1000)),
                List.of(new Baler("B1", 0, 0), new Baler("B2", 30, 0)).subList(0, balers),
                4);
        return BalerRoutes.shorten(data, List.of(), Past.NONE, plan, 1);
    }
}
