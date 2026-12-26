package pakki.season;

/** The straw of one group of fields. x and y are km from the south-west corner. callRank 1 called first. */
public record Lot(
        String id, String village, double x, double y, int tonnes, int readyDay, int sowByDay, int callRank) {}
