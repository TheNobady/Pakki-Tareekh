package pakki.web;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import pakki.plan.LotPlan;
import pakki.plan.Plan;
import pakki.plan.Stop;
import pakki.plan.Taps;
import pakki.plan.WorkOrder;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.DriverLink;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Season;
import pakki.season.SeasonStore;

/** What a driver can see and do. One link belongs to one baler, or to all trucks together. */
@Service
public class DriverService {

    private final SeasonStore store;
    private final SeasonService seasons;

    public DriverService(SeasonStore store, SeasonService seasons) {
        this.store = store;
        this.seasons = seasons;
    }

    public DriverPage page(String token) {
        Season season = find(token);
        return page(season, linkOf(season, token));
    }

    public DriverPage tap(String token, String lotId, boolean done) {
        Season found = find(token);
        DriverLink link = linkOf(found, token);
        Season changed = seasons.change(found.id(), season -> {
            boolean isToday = jobs(season, link, season.currentDay()).stream().anyMatch(job -> job.lotId().equals(lotId));
            if (!isToday) {
                throw ApiException.wrongState("This is not one of today's jobs any more.");
            }
            return season.withTaps(link.balerId() != null ? bale(season, lotId, done) : lift(season, lotId, done));
        });
        return page(changed, link);
    }

    /** The same stop and repair as on the board, from the current day. */
    public DriverPage breakdown(String token, int days) {
        Season season = find(token);
        DriverLink link = linkOf(season, token);
        if (link.balerId() == null) {
            throw ApiException.invalidInput("Only a baler can be stopped.");
        }
        return page(seasons.stopBaler(season.id(), new Stop(link.balerId(), season.currentDay(), days)), link);
    }

    private static Taps bale(Season season, String lotId, boolean done) {
        if (!done && season.taps().lifted().containsKey(lotId)) {
            throw ApiException.wrongState("A truck already took this straw, so it can't be undone.");
        }
        return done ? season.taps().withBaled(lotId, season.currentDay()) : season.taps().withoutBaled(lotId);
    }

    private static Taps lift(Season season, String lotId, boolean done) {
        if (done && !isBaled(season, lotId)) {
            throw ApiException.wrongState("The baler is not done with this straw yet.");
        }
        return done ? season.taps().withLifted(lotId, season.currentDay()) : season.taps().withoutLifted(lotId);
    }

    /** Tapped, or planned for a day that is over. Past jobs without a tap count as done. */
    private static boolean isBaled(Season season, String lotId) {
        Integer baleDay = season.currentPlan().lots().stream()
                .filter(work -> work.lotId().equals(lotId))
                .findFirst()
                .orElseThrow()
                .baleDay();
        return season.taps().baled().containsKey(lotId) || (baleDay != null && baleDay < season.currentDay());
    }

    private static DriverPage page(Season season, DriverLink link) {
        int today = season.currentDay();
        Stop stop = season.stops().stream()
                .filter(each -> each.balerId().equals(link.balerId()))
                .findFirst()
                .orElse(null);
        List<DriverPage.Job> tomorrow = today < MockData.LAST_DAY ? jobs(season, link, today + 1) : List.of();
        return new DriverPage(link.balerId(), today, jobs(season, link, today), tomorrow, stop,
                !season.openStops().isEmpty());
    }

    private static List<DriverPage.Job> jobs(Season season, DriverLink link, int day) {
        MockData data = season.data();
        Plan plan = season.currentPlan();
        if (link.balerId() != null) {
            Baler baler = data.balers().stream().filter(each -> each.id().equals(link.balerId())).findFirst().orElseThrow();
            return WorkOrder.balerDay(data, plan, baler, day).stream()
                    .map(lot -> job(lot, null, season.taps().baled().containsKey(lot.id()), true))
                    .toList();
        }
        Map<String, Lot> lots = data.lots().stream().collect(Collectors.toMap(Lot::id, Function.identity()));
        Map<String, String> buyers = data.buyers().stream().collect(Collectors.toMap(Buyer::id, Buyer::name));
        return WorkOrder.truckDay(data, plan, day).stream()
                .map(work -> job(
                        lots.get(work.lotId()),
                        buyers.get(work.buyerId()),
                        season.taps().lifted().containsKey(work.lotId()),
                        isBaled(season, work.lotId())))
                .toList();
    }

    private static DriverPage.Job job(Lot lot, String buyer, boolean done, boolean canDo) {
        return new DriverPage.Job(lot.id(), lot.village(), lot.tonnes(), buyer, done, canDo);
    }

    private Season find(String token) {
        return store.findByDriverToken(token)
                .orElseThrow(() -> ApiException.notFound("This link does not work any more."));
    }

    private static DriverLink linkOf(Season season, String token) {
        return season.drivers().stream().filter(link -> link.token().equals(token)).findFirst().orElseThrow();
    }
}
