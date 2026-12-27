package pakki.plan;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/**
 * Answers one question about a finished plan: what still had room for a lot that was left out?
 * After a repair, only the days from the stop on count, and a stopped baler has no room.
 */
public final class SpareRoom {

    private final MockData data;
    private final Lot lot;
    private final List<Stop> stops;
    private final int fromDay;
    private final boolean alreadyPacked;
    /** The work of all the other lots. */
    private final List<LotPlan> others;
    private final Map<String, Lot> lots;
    private final Map<String, Buyer> buyers;

    public SpareRoom(MockData data, Plan plan, Lot lot, List<Stop> stops, int fromDay) {
        this.data = data;
        this.lot = lot;
        this.stops = stops;
        this.fromDay = fromDay;
        this.alreadyPacked = plan.lots().stream()
                .anyMatch(each -> each.lotId().equals(lot.id()) && each.baleDay() != null);
        this.others = plan.lots().stream().filter(other -> !other.lotId().equals(lot.id())).toList();
        this.lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        this.buyers = data.buyers().stream().collect(Collectors.toMap(Buyer::id, Function.identity()));
    }

    /** Could any baler pack the lot on any of its days? */
    public boolean balerHasRoom() {
        return alreadyPacked || data.balers().stream().anyMatch(baler -> anyDay(day ->
                stops.stream().noneMatch(stop -> stop.covers(baler.id(), day))
                        && tonnes(other -> baler.id().equals(other.balerId()) && other.baleDay() == day) + lot.tonnes()
                                <= Limits.BALER_TONNES_PER_DAY));
    }

    /** Are there enough truck hours on any of its days, for the buyer that needs the fewest? */
    public boolean truckHasRoom() {
        double needed = data.buyers().stream()
                .mapToDouble(buyer -> Travel.truckHours(lot, buyer))
                .min()
                .orElseThrow();
        return anyDay(day -> {
            double used = others.stream()
                    .filter(other -> other.liftDay() != null && other.liftDay() == day)
                    .mapToDouble(other -> Travel.truckHours(lots.get(other.lotId()), buyers.get(other.buyerId())))
                    .sum();
            return used + needed <= data.trucks() * Limits.HOURS_PER_TRUCK_PER_DAY;
        });
    }

    /** Could any buyer take the lot on any of its days? */
    public boolean buyerHasRoom() {
        return data.buyers().stream().anyMatch(buyer ->
                tonnes(other -> buyer.id().equals(other.buyerId())) + lot.tonnes() <= buyer.totalTonnes()
                        && anyDay(day -> tonnes(other -> buyer.id().equals(other.buyerId()) && other.liftDay() == day)
                                + lot.tonnes() <= buyer.dailyTonnes()));
    }

    private boolean anyDay(IntPredicate hasRoom) {
        return IntStream.rangeClosed(Math.max(lot.readyDay(), fromDay), lot.sowByDay()).anyMatch(hasRoom);
    }

    private int tonnes(Predicate<LotPlan> counts) {
        return others.stream().filter(counts).mapToInt(other -> lots.get(other.lotId()).tonnes()).sum();
    }
}
