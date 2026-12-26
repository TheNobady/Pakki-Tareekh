package pakki.season;

import java.util.List;

/** Everything a planner needs to know about one season. It never changes after it is made. */
public record MockData(
        long seed,
        Level level,
        List<Village> villages,
        List<Lot> lots,
        List<Buyer> buyers,
        List<Baler> balers,
        int trucks) {

    /** Days run from 0 to 15. */
    public static final int LAST_DAY = 15;
}
