package pakki.season;

/** Distance and truck rules for the planners. The plan checker has its own copy on purpose. */
public final class Travel {

    /** Roads are longer than a straight line. */
    private static final double ROAD_FACTOR = 1.3;
    private static final int TONNES_PER_TRIP = 9;
    private static final double TRUCK_KM_PER_HOUR = 25;
    private static final int LOADING_HOURS_PER_TRIP = 1;

    private Travel() {}

    public static double km(double x1, double y1, double x2, double y2) {
        return Math.hypot(x2 - x1, y2 - y1) * ROAD_FACTOR;
    }

    /** A part load still needs a full trip. */
    public static int trips(int tonnes) {
        return Math.ceilDiv(tonnes, TONNES_PER_TRIP);
    }

    /** Every trip goes from the buyer to the lot and back. */
    public static double truckKm(Lot lot, Buyer buyer) {
        return 2 * trips(lot.tonnes()) * km(lot.x(), lot.y(), buyer.x(), buyer.y());
    }

    public static double truckHours(Lot lot, Buyer buyer) {
        return truckKm(lot, buyer) / TRUCK_KM_PER_HOUR + trips(lot.tonnes()) * LOADING_HOURS_PER_TRIP;
    }
}
