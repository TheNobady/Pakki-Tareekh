package pakki.season;

/** How many machines the season has. */
public enum Level {
    FEW(2, 4),
    TIGHT(3, 5),
    ENOUGH(4, 7);

    public final int balers;
    public final int trucks;

    Level(int balers, int trucks) {
        this.balers = balers;
        this.trucks = trucks;
    }
}
