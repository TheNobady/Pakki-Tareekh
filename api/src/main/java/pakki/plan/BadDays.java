package pakki.plan;

/**
 * What can go wrong in one test season. All of these rates are assumptions, not measurements.
 * Each chance is a percentage.
 *
 * @param seasons how many test seasons are played
 * @param breakdownChance each baler: one breakdown of 1 to breakdownMaxDays days
 * @param wetDayChance everyone: one day without any work
 * @param lateLotChance each lot: ready 1 to lateMaxDays days late
 * @param missingTruckChance each day: one truck is missing
 * @param firmPercent a date is pakki if it holds in at least this many of 100 test seasons
 */
public record BadDays(
        int seasons,
        int breakdownChance,
        int breakdownMaxDays,
        int wetDayChance,
        int lateLotChance,
        int lateMaxDays,
        int missingTruckChance,
        int firmPercent) {

    public static final BadDays DEFAULT = new BadDays(2000, 35, 3, 40, 15, 2, 10, 90);

    /** Nothing goes wrong, so every lot is cleared on its planned day. */
    public static final BadDays NONE = new BadDays(1, 0, 1, 0, 0, 1, 0, 90);
}
