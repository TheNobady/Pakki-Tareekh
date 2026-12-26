package pakki.plan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Level;
import pakki.season.Lot;
import pakki.season.MockData;

/**
 * A season small enough to plan on paper. Everything is on one line:
 *
 * <pre>
 *   km 0      5                   20     25     30
 *   baler     L01                 mill   L02    L03
 * </pre>
 *
 * One baler (45 t a day) and one truck (10 hours a day). Road km = straight km x 1.3.
 *
 * <pre>
 *   Lot  Tonnes  Trips  To the mill  Truck km           Truck hours        Days    Call
 *   L01  27      3      19.5 km      3 x 2 x 19.5 = 117  117/25 + 3 = 7.68  1 to 5  1st
 *   L02  18      2       6.5 km      2 x 2 x 6.5  = 26   26/25 + 2 = 3.04   1 to 5  2nd
 *   L03  36      4      13.0 km      4 x 2 x 13   = 104  104/25 + 4 = 8.16  1 only  3rd
 * </pre>
 */
class ThreeLotSeasonTest {

    private final MockData data = new MockData(
            0,
            Level.FEW,
            List.of(),
            List.of(
                    new Lot("L01", "Keharpur", 5, 0, 27, 1, 5, 1),
                    new Lot("L02", "Keharpur", 25, 0, 18, 1, 5, 2),
                    new Lot("L03", "Keharpur", 30, 0, 36, 1, 1, 3)),
            List.of(new Buyer("MILL", "Mill", 20, 0, 100, 1000)),
            List.of(new Baler("B1", 0, 0)),
            1);

    /**
     * Day 1: the baler packs L01 and L02 (27 + 18 = 45 t), so L03 has no room and is lost.
     * The truck takes L01 (7.68 h). L02 would make 10.72 h, so it waits.
     * Day 2: the truck takes L02.
     * Baler: 0 to 5 to 25 = 6.5 + 26 = 32.5 km. Travel: 117 + 26 + 32.5 = 175.5 km.
     */
    @Test
    void firstCallFirstMatchesTheHandCalculation() {
        Plan plan = ManualPlanner.phone(data);

        assertThat(plan.lots()).containsExactly(
                new LotPlan("L01", "B1", 1, "MILL", 1),
                new LotPlan("L02", "B1", 1, "MILL", 2),
                new LotPlan("L03", null, null, null, null));
        assertThat(plan.strawLeftTonnes()).isEqualTo(36);
        assertThat(plan.travelKm()).isCloseTo(175.5, within(1e-9));
        assertThat(PlanChecker.check(data, List.of(), plan)).isEmpty();
    }

    /**
     * Day 1: the baler packs L03 (36 t). No other lot fits. The truck takes it (8.16 h).
     * Day 2: the baler packs L01 and L02. The truck takes L01, the larger one, and L02 waits.
     * Day 3: the truck takes L02.
     * Baler: 0 to 30 to 25 to 5 = 39 + 6.5 + 26 = 71.5 km. Travel: 117 + 26 + 104 + 71.5 = 318.5 km.
     */
    @Test
    void urgentFirstMatchesTheHandCalculation() {
        Plan plan = ManualPlanner.urgent(data);

        assertThat(plan.lots()).containsExactly(
                new LotPlan("L01", "B1", 2, "MILL", 2),
                new LotPlan("L02", "B1", 2, "MILL", 3),
                new LotPlan("L03", "B1", 1, "MILL", 1));
        assertThat(plan.strawLeftTonnes()).isZero();
        assertThat(plan.travelKm()).isCloseTo(318.5, within(1e-9));
        assertThat(PlanChecker.check(data, List.of(), plan)).isEmpty();
    }
}
