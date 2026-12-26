package pakki.season;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class TravelTest {

    // The lot is 3 km east and 4 km north of the buyer: 5 km in a straight line, 6.5 km by road.
    private final Lot lot = new Lot("L01", "Keharpur", 13, 24, 20, 0, 5, 1);
    private final Buyer buyer = new Buyer("PELLET", "Pellet plant", 10, 20, 70, 750);

    @Test
    void roadDistanceIsLongerThanAStraightLine() {
        assertThat(Travel.km(10, 20, 13, 24)).isCloseTo(6.5, within(1e-9));
        assertThat(Travel.km(10, 20, 10, 20)).isZero();
    }

    @Test
    void tripsAreRoundedUp() {
        assertThat(Travel.trips(18)).isEqualTo(2);
        assertThat(Travel.trips(19)).isEqualTo(3);
        assertThat(Travel.trips(45)).isEqualTo(5);
    }

    @Test
    void truckKmCountsEveryTripBothWays() {
        // 20 t needs 3 trips. 3 trips x 2 ways x 6.5 km = 39 km.
        assertThat(Travel.truckKm(lot, buyer)).isCloseTo(39, within(1e-9));
    }

    @Test
    void truckHoursAddDrivingAndLoading() {
        // 39 km at 25 km/h is 1.56 h, plus 1 h for each of 3 trips.
        assertThat(Travel.truckHours(lot, buyer)).isCloseTo(4.56, within(1e-9));
    }
}
