package pakki.plan;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/**
 * Plays a finished plan through many bad seasons and records the day each lot is empty.
 * There is no solver here. Work keeps its planned order, never starts before its planned day,
 * and waits for the next day when it can't be done.
 */
public final class StressTest {

    /** Always the same bad seasons, so two plans can be compared fairly. */
    private static final long SEED = 1;
    private static final int DAYS = MockData.LAST_DAY + 1;
    private static final int NEVER = -1;
    /** Allows for tiny rounding differences in truck hours. */
    private static final double TOLERANCE = 1e-6;

    /** One lot of the plan. Its day is NEVER if the plan does not pack or lift it. */
    private record Job(
            int index, Lot lot, String balerId, int baleDay, Buyer buyer, int liftDay, double truckHours,
            boolean baled, boolean lifted) {}

    /** What goes wrong in one test season. */
    private record Luck(Map<String, Stop> breakdowns, int wetDay, int[] daysLate, boolean[] truckMissing) {}

    private final MockData data;
    private final List<Stop> stops;
    private final int fromDay;
    private final BadDays rates;
    private final Taps taps;
    private final Random random = new Random(SEED);
    private final List<Job> jobs;
    private final List<Job> baleOrder;
    private final List<Job> liftOrder;
    /** How many test seasons cleared lot i on day d. */
    private final int[][] cleared;

    private StressTest(MockData data, Plan plan, List<Stop> stops, int fromDay, Taps taps, BadDays rates) {
        this.data = data;
        this.stops = stops;
        this.fromDay = fromDay;
        this.rates = rates;
        this.taps = taps;
        this.jobs = jobs(data, plan);
        // On the same day, the lot with the nearest sow-by day goes first.
        this.baleOrder = inOrder(Job::baleDay);
        this.liftOrder = inOrder(Job::liftDay);
        this.cleared = new int[jobs.size()][DAYS];
    }

    /**
     * Work before fromDay and tapped work already happened, so nothing can go wrong with it any more.
     *
     * @return for each lot ID, how many test seasons cleared it on each day from 0 to 15.
     *     A season that never cleared it in time is not counted anywhere.
     */
    public static Map<String, List<Integer>> run(
            MockData data, Plan plan, List<Stop> stops, int fromDay, Taps taps, BadDays rates) {
        StressTest test = new StressTest(data, plan, stops, fromDay, taps, rates);
        for (int season = 0; season < rates.seasons(); season++) {
            test.play(test.drawLuck());
        }
        return test.jobs.stream().collect(Collectors.toMap(
                job -> job.lot.id(), job -> Arrays.stream(test.cleared[job.index]).boxed().toList()));
    }

    /** Always draws everything, even if this plan can't be hurt by it. So every plan meets the same bad luck. */
    private Luck drawLuck() {
        Map<String, Stop> breakdowns = new HashMap<>();
        for (Baler baler : data.balers()) {
            boolean breaks = happens(rates.breakdownChance());
            Stop breakdown = new Stop(baler.id(), random.nextInt(DAYS), random.nextInt(1, rates.breakdownMaxDays() + 1));
            if (breaks) {
                breakdowns.put(baler.id(), breakdown);
            }
        }
        boolean rains = happens(rates.wetDayChance());
        int rainDay = random.nextInt(DAYS);
        int[] daysLate = new int[jobs.size()];
        for (int i = 0; i < daysLate.length; i++) {
            boolean isLate = happens(rates.lateLotChance());
            int late = random.nextInt(1, rates.lateMaxDays() + 1);
            daysLate[i] = isLate ? late : 0;
        }
        boolean[] truckMissing = new boolean[DAYS];
        for (int day = 0; day < DAYS; day++) {
            truckMissing[day] = happens(rates.missingTruckChance());
        }
        return new Luck(breakdowns, rains ? rainDay : NEVER, daysLate, truckMissing);
    }

    private boolean happens(int percent) {
        return random.nextInt(100) < percent;
    }

    private void play(Luck luck) {
        boolean[] baled = new boolean[jobs.size()];
        boolean[] lifted = new boolean[jobs.size()];
        for (Job job : jobs) {
            baled[job.index] = job.baled;
            if (job.lifted) {
                lifted[job.index] = true;
                cleared[job.index][job.liftDay]++;
            }
        }
        for (int day = fromDay; day < DAYS; day++) {
            if (day != luck.wetDay) {
                bale(day, luck, baled);
                lift(day, luck, baled, lifted);
            }
        }
    }

    private void bale(int day, Luck luck, boolean[] baled) {
        // Jobs that were already done on this day used a part of it.
        Map<String, Integer> tonnesToday = new HashMap<>();
        for (Job job : jobs) {
            if (job.baled && job.baleDay == day) {
                tonnesToday.merge(job.balerId, job.lot.tonnes(), Integer::sum);
            }
        }
        for (Job job : baleOrder) {
            if (baled[job.index] || !isOpen(job, job.baleDay, day)
                    || day < job.lot.readyDay() + luck.daysLate[job.index] || !works(job.balerId, day, luck)) {
                continue;
            }
            int tonnes = tonnesToday.getOrDefault(job.balerId, 0) + job.lot.tonnes();
            if (tonnes <= Limits.BALER_TONNES_PER_DAY) {
                tonnesToday.put(job.balerId, tonnes);
                baled[job.index] = true;
            }
        }
    }

    private void lift(int day, Luck luck, boolean[] baled, boolean[] lifted) {
        int trucks = Math.max(0, data.trucks() - (luck.truckMissing[day] ? 1 : 0));
        double hoursLeft = trucks * Limits.HOURS_PER_TRUCK_PER_DAY + TOLERANCE;
        Map<String, Integer> tonnesToday = new HashMap<>();
        for (Job job : jobs) {
            if (job.lifted && job.liftDay == day) {
                hoursLeft -= job.truckHours;
                tonnesToday.merge(job.buyer.id(), job.lot.tonnes(), Integer::sum);
            }
        }
        for (Job job : liftOrder) {
            if (lifted[job.index] || !baled[job.index] || !isOpen(job, job.liftDay, day)) {
                continue;
            }
            int tonnes = tonnesToday.getOrDefault(job.buyer.id(), 0) + job.lot.tonnes();
            if (job.truckHours <= hoursLeft && tonnes <= job.buyer.dailyTonnes()) {
                hoursLeft -= job.truckHours;
                tonnesToday.put(job.buyer.id(), tonnes);
                lifted[job.index] = true;
                cleared[job.index][day]++;
            }
        }
    }

    /** Not before the planned day. After the sow-by day the farmer can't wait any longer, so nobody comes. */
    private static boolean isOpen(Job job, int plannedDay, int day) {
        return plannedDay != NEVER && day >= plannedDay && day <= job.lot.sowByDay();
    }

    private boolean works(String balerId, int day, Luck luck) {
        Stop breakdown = luck.breakdowns.get(balerId);
        return (breakdown == null || !breakdown.covers(balerId, day))
                && stops.stream().noneMatch(stop -> stop.covers(balerId, day));
    }

    private List<Job> inOrder(Function<Job, Integer> plannedDay) {
        return jobs.stream()
                .sorted(Comparator.comparing(plannedDay)
                        .thenComparing(job -> job.lot.sowByDay())
                        .thenComparing(job -> job.lot.id()))
                .toList();
    }

    private List<Job> jobs(MockData data, Plan plan) {
        Map<String, LotPlan> planOf = plan.lots().stream().collect(Collectors.toMap(LotPlan::lotId, Function.identity()));
        Map<String, Buyer> buyers = data.buyers().stream().collect(Collectors.toMap(Buyer::id, Function.identity()));
        Job[] jobs = new Job[data.lots().size()];
        for (int i = 0; i < jobs.length; i++) {
            Lot lot = data.lots().get(i);
            LotPlan work = planOf.get(lot.id());
            Buyer buyer = work.buyerId() == null ? null : buyers.get(work.buyerId());
            jobs[i] = new Job(
                    i,
                    lot,
                    work.balerId(),
                    work.baleDay() == null ? NEVER : work.baleDay(),
                    buyer,
                    work.liftDay() == null ? NEVER : work.liftDay(),
                    buyer == null ? 0 : Travel.truckHours(lot, buyer),
                    taps.isBaled(work) || (work.baleDay() != null && work.baleDay() < fromDay),
                    taps.isLifted(work) || (work.liftDay() != null && work.liftDay() < fromDay));
        }
        return List.of(jobs);
    }
}
