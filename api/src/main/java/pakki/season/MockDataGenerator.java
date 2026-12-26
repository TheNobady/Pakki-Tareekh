package pakki.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/** Makes a mock season. The same seed and level always give the same season. */
public final class MockDataGenerator {

    public static final long DEFAULT_SEED = 10;
    public static final int LAST_DAY = 15;

    private static final double AREA_KM = 45;
    private static final int LOT_COUNT = 44;
    private static final List<String> VILLAGE_NAMES =
            List.of("Keharpur", "Sonkhera", "Neelwal", "Jandgarh", "Motipind", "Rattanwas");

    private MockDataGenerator() {}

    public static MockData generate(long seed, Level level) {
        Random random = new Random(seed);
        List<Village> villages = VILLAGE_NAMES.stream()
                .map(name -> new Village(name, uniform(random, 5, 40), uniform(random, 5, 40)))
                .toList();
        List<Lot> lots = lots(random, villages);
        List<Buyer> buyers = List.of(
                buyer(random, "PELLET", "Pellet plant", 70, 750),
                buyer(random, "POWER", "Power plant", 60, 550),
                buyer(random, "PAPER", "Paper mill", 45, 400));
        // Balers come last, so both levels have the same lots and buyers.
        List<Baler> balers = IntStream.rangeClosed(1, level.balers)
                .mapToObj(n -> new Baler("B" + n, uniform(random, 0, AREA_KM), uniform(random, 0, AREA_KM)))
                .toList();
        return new MockData(seed, level, villages, lots, buyers, balers, level.trucks);
    }

    private static List<Lot> lots(Random random, List<Village> villages) {
        record Call(Lot lot, double time) {}

        List<Call> calls = new ArrayList<>();
        for (int n = 1; n <= LOT_COUNT; n++) {
            Village village = villages.get(random.nextInt(villages.size()));
            double x = Math.clamp(gaussian(random, village.x(), 4), 0, AREA_KM);
            double y = Math.clamp(gaussian(random, village.y(), 4), 0, AREA_KM);
            int tonnes = random.nextInt(18, 46);
            int readyDay = Math.clamp((int) gaussian(random, 4, 2.6), 0, 9);
            int sowByDay = Math.min(readyDay + random.nextInt(4, 9), LAST_DAY);
            double callTime = readyDay + uniform(random, -2, 2);
            Lot lot = new Lot("L%02d".formatted(n), village.name(), x, y, tonnes, readyDay, sowByDay, 0);
            calls.add(new Call(lot, callTime));
        }

        // The rank is only known once every farmer has a call time.
        calls.sort(Comparator.comparingDouble(Call::time));
        return IntStream.range(0, calls.size())
                .mapToObj(i -> withCallRank(calls.get(i).lot(), i + 1))
                .sorted(Comparator.comparing(Lot::id))
                .toList();
    }

    private static Lot withCallRank(Lot lot, int rank) {
        return new Lot(lot.id(), lot.village(), lot.x(), lot.y(), lot.tonnes(), lot.readyDay(), lot.sowByDay(), rank);
    }

    private static Buyer buyer(Random random, String id, String name, int dailyTonnes, int totalTonnes) {
        return new Buyer(id, name, uniform(random, 0, AREA_KM), uniform(random, 0, AREA_KM), dailyTonnes, totalTonnes);
    }

    private static double uniform(Random random, double from, double to) {
        return from + random.nextDouble() * (to - from);
    }

    private static double gaussian(Random random, double mean, double spread) {
        return mean + random.nextGaussian() * spread;
    }
}
