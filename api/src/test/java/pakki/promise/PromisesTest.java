package pakki.promise;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.plan.LotPlan;
import pakki.plan.Plan;
import pakki.plan.PlanKind;
import pakki.plan.Stop;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;

class PromisesTest {

    private static final LotPlan LEFT_OUT = new LotPlan("OUT", null, null, null, null);

    @Test
    void theDateIsTheDayAfterTheLift() {
        assertThat(Promises.clearByDay(lot("L01", 20, 0, 5), 3)).isEqualTo(4);
    }

    @Test
    void theDateIsNeverAfterTheSowByDay() {
        assertThat(Promises.clearByDay(lot("L01", 20, 0, 5), 5)).isEqualTo(5);
    }

    @Test
    void collectedLotsGetADateAndTheOthersAnEarlyNo() {
        MockData data = season(1, 100, 1000, lot("L01", 40, 0, 3), lot("OUT", 40, 0, 0));

        List<LotDate> dates = Promises.give(data, plan(new LotPlan("L01", "B1", 0, "MILL", 1), LEFT_OUT));

        assertThat(dates).extracting(LotDate::status).containsExactly(DateStatus.PROMISED, DateStatus.REFUSED);
        assertThat(dates).extracting(LotDate::clearByDay).containsExactly(2, null);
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
                new LotPlan("L04", null, null, null, null)));
        // B1 stops on days 2 to 4. L01 is one day later but still in time. L02 is late. L03 is lost. L04 is new.
        Stop stop = new Stop("B1", 2, 3);
        Plan repaired = plan(
                new LotPlan("L01", "B1", 1, "MILL", 3),
                new LotPlan("L02", "B1", 5, "MILL", 6),
                new LotPlan("L03", null, null, null, null),
                new LotPlan("L04", "B1", 5, "MILL", 5));

        List<LotDate> after = Promises.update(data, repaired, before, List.of(stop), 2);

        assertThat(after).extracting(LotDate::status)
                .containsExactly(DateStatus.HELD, DateStatus.MOVED, DateStatus.REFUSED, DateStatus.PROMISED);
        assertThat(after).extracting(LotDate::clearByDay).containsExactly(3, 7, null, 6);
        assertThat(after).extracting(LotDate::oldClearByDay).containsExactly(3, 4, 4, null);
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
}
