package pakki.promise;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.plan.BadDays;
import pakki.plan.LotPlan;
import pakki.plan.Plan;
import pakki.plan.PlanKind;
import pakki.plan.Stop;
import pakki.plan.StressTest;
import pakki.plan.Taps;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;

class PromisesTest {

    private static final LotPlan LEFT_OUT = new LotPlan("OUT", null, null, null, null);

    /** Every lot is one day late in 20 of 100 seasons, more or less. */
    private static final BadDays SOMETIMES_LATE = new BadDays(2000, 0, 1, 0, 20, 1, 0, 90);

    @Test
    void theDateIsTheFirstDayThatHoldsInNineOfTenSeasons() {
        // About 80 of 100 seasons clear it on day 3 and the others on day 4.
        LotDate date = giveOne(lot("L01", 20, 3, 9), new LotPlan("L01", "B1", 3, "MILL", 3));

        assertThat(date.clearByDay()).isEqualTo(4);
        assertThat(date.pakki()).isTrue();
        assertThat(date.percent()).isEqualTo(100);
        assertThat(date.dayCounts()).hasSize(16);
        assertThat(date.dayCounts().get(3)).isBetween(1500, 1700);
        assertThat(date.dayCounts().get(3) + date.dayCounts().get(4)).isEqualTo(2000);
    }

    @Test
    void aDateThatIsNeverFirmEnoughIsKacchiOnTheSowByDay() {
        // Day 3 is the last day, so the late seasons lose this lot.
        LotDate date = giveOne(lot("L01", 20, 3, 3), new LotPlan("L01", "B1", 3, "MILL", 3));

        assertThat(date.status()).isEqualTo(DateStatus.PROMISED);
        assertThat(date.clearByDay()).isEqualTo(3);
        assertThat(date.pakki()).isFalse();
        assertThat(date.percent()).isBetween(75, 85);
    }

    @Test
    void aDateThatHoldsAfterARepairIsTestedAgain() {
        MockData data = season(4, 100, 1000, lot("L01", 20, 3, 5));
        List<LotDate> before = Promises.give(data, plan(new LotPlan("L01", "B1", 3, "MILL", 3)), SOMETIMES_LATE);
        assertThat(before.get(0).clearByDay()).isEqualTo(4);
        // The truck now comes on day 4 at the earliest, still in time. Nobody can be late for that.
        Plan repaired = plan(new LotPlan("L01", "B1", 4, "MILL", 4));

        LotDate held = update(data, repaired, before, List.of(new Stop("B1", 3, 1)), 3, SOMETIMES_LATE).get(0);
        assertThat(held.status()).isEqualTo(DateStatus.HELD);
        assertThat(held.clearByDay()).isEqualTo(4);
        assertThat(held.pakki()).isTrue();

        // With a wet day in every season, day 4 is sometimes lost. The date stays, but it is kacchi if that is too often.
        BadDays wet = new BadDays(2000, 0, 1, 100, 0, 1, 0, 95);
        LotDate shaky = update(data, repaired, before, List.of(new Stop("B1", 3, 1)), 3, wet).get(0);
        assertThat(shaky.status()).isEqualTo(DateStatus.HELD);
        assertThat(shaky.clearByDay()).isEqualTo(4);
        assertThat(shaky.pakki()).isFalse();
        assertThat(shaky.percent()).isBetween(91, 94);
    }

    private static LotDate giveOne(Lot lot, LotPlan work) {
        return Promises.give(season(4, 100, 1000, lot), plan(work), SOMETIMES_LATE).get(0);
    }

    @Test
    void collectedLotsGetADateAndTheOthersAnEarlyNo() {
        MockData data = season(1, 100, 1000, lot("L01", 40, 0, 3), lot("OUT", 40, 0, 0));

        List<LotDate> dates =
                Promises.give(data, plan(new LotPlan("L01", "B1", 0, "MILL", 1), LEFT_OUT), BadDays.NONE);

        assertThat(dates).extracting(LotDate::status).containsExactly(DateStatus.PROMISED, DateStatus.REFUSED);
        assertThat(dates).extracting(LotDate::clearByDay).containsExactly(1, null);
        assertThat(dates).extracting(LotDate::percent).containsExactly(100, null);
        assertThat(dates).extracting(LotDate::pakki).containsExactly(true, false);
        assertThat(dates).extracting(LotDate::earlyNo).containsExactly(null, EarlyNo.NO_BALER);
        assertThat(dates).extracting(LotDate::token).doesNotHaveDuplicates().allMatch(token -> token.length() == 22);
    }

    // In each case below, L01 uses up one thing on day 0, the only day that OUT can be served.
    // All places are the same, so a lot needs only its loading hours: 1 for each 9 t.

    @Test
    void noBaler() {
        // 40 + 10 = 50 t for the only baler. Its limit is 45.
        assertCause(EarlyNo.NO_BALER, season(4, 100, 1000, lot("L01", 40, 0, 0), lot("OUT", 10, 0, 0)), 0);
    }

    @Test
    void noTruck() {
        // The baler has room: 25 + 20 = 45 t.
        // With no truck at all, no hours are free.
        assertCause(EarlyNo.NO_TRUCK, season(0, 100, 1000, lot("L01", 25, 0, 0), lot("OUT", 20, 0, 0)), 0);
    }

    @Test
    void buyerFullForTheDay() {
        // 25 + 20 = 45 t. The buyer takes 40 a day.
        assertCause(EarlyNo.BUYER_FULL, season(4, 40, 1000, lot("L01", 25, 0, 0), lot("OUT", 20, 0, 0)), 0);
    }

    @Test
    void buyerFullForTheSeason() {
        assertCause(EarlyNo.BUYER_FULL, season(4, 100, 44, lot("L01", 25, 0, 0), lot("OUT", 20, 0, 0)), 0);
    }

    @Test
    void noTimeWhenEachThingHasRoomButOnTheWrongDay() {
        // The baler is free only on day 1, and the buyer only on day 0.
        MockData data = season(4, 40, 1000, lot("L01", 40, 0, 1), lot("OUT", 20, 0, 1));
        assertCause(EarlyNo.NO_TIME, data, 1);
    }

    @Test
    void aRepairTellsEachFarmerWhatChanged() {
        MockData data = season(
                4, 100, 1000, lot("L01", 20, 0, 9), lot("L02", 20, 0, 9), lot("L03", 20, 0, 4), lot("L04", 20, 0, 9));
        List<LotDate> before = Promises.give(data, plan(
                new LotPlan("L01", "B1", 2, "MILL", 2),
                new LotPlan("L02", "B1", 3, "MILL", 3),
                new LotPlan("L03", "B1", 4, "MILL", 4),
                new LotPlan("L04", null, null, null, null)), BadDays.NONE);
        // B1 stops on days 2 to 4. L01 is packed before that, so it holds. L02 is late. L03 is lost. L04 is new.
        Stop stop = new Stop("B1", 2, 3);
        Plan repaired = plan(
                new LotPlan("L01", "B1", 1, "MILL", 2),
                new LotPlan("L02", "B1", 5, "MILL", 6),
                new LotPlan("L03", null, null, null, null),
                new LotPlan("L04", "B1", 5, "MILL", 5));

        List<LotDate> after = update(data, repaired, before, List.of(stop), 2, BadDays.NONE);

        assertThat(after).extracting(LotDate::status)
                .containsExactly(DateStatus.HELD, DateStatus.MOVED, DateStatus.REFUSED, DateStatus.PROMISED);
        assertThat(after).extracting(LotDate::clearByDay).containsExactly(2, 6, null, 5);
        assertThat(after).extracting(LotDate::oldClearByDay).containsExactly(2, 3, 4, null);
        assertThat(after.get(2).earlyNo()).isEqualTo(EarlyNo.NO_BALER);
        assertThat(after).extracting(LotDate::token)
                .isEqualTo(before.stream().map(LotDate::token).toList());
    }

    @Test
    void aPackedLotWithNoTruckDoesNotBlameTheBaler() {
        // The baler is full on day 0, but it already packed this lot.
        MockData data = season(0, 100, 1000, lot("L01", 25, 0, 0), lot("OUT", 20, 0, 0));
        Plan plan = plan(new LotPlan("L01", "B1", 0, "MILL", 0), new LotPlan("OUT", "B1", 0, null, null));
        assertThat(Promises.cause(data, plan, data.lots().get(1), List.of(new Stop("B1", 0, 7)), 0))
                .isEqualTo(EarlyNo.NO_TRUCK);
    }

    private static void assertCause(EarlyNo expected, MockData data, int liftDayOfL01) {
        Plan plan = plan(new LotPlan("L01", "B1", 0, "MILL", liftDayOfL01), LEFT_OUT);
        assertThat(Promises.cause(data, plan, data.lots().get(1), List.of(), 0)).isEqualTo(expected);
    }

    private static Plan plan(LotPlan... lots) {
        return new Plan(PlanKind.OURS, List.of(lots), 0, 0, false);
    }

    private static Lot lot(String id, int tonnes, int readyDay, int sowByDay) {
        return new Lot(id, "Keharpur", 0, 0, tonnes, readyDay, sowByDay, 1);
    }

    private static MockData season(int trucks, int dailyTonnes, int totalTonnes, Lot... lots) {
        return new MockData(
                0,
                Level.FEW,
                List.of(),
                List.of(lots),
                List.of(new Buyer("MILL", "Mill", 0, 0, dailyTonnes, totalTonnes)),
                List.of(new Baler("B1", 0, 0)),
                trucks);
    }

    /** Tests the repaired plan and gives the new dates, as the season service does. */
    private static List<LotDate> update(
            MockData data, Plan repaired, List<LotDate> before, List<Stop> stops, int fromDay, BadDays rates) {
        return Promises.update(data, repaired, before, stops, fromDay,
                StressTest.run(data, repaired, stops, fromDay, Taps.NONE, rates), rates);
    }
}
