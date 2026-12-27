package pakki.plan;

/** A baler that can't work for some days, starting on fromDay. */
public record Stop(String balerId, int fromDay, int days) {

    public boolean covers(String baler, int day) {
        return balerId.equals(baler) && day >= fromDay && day < fromDay + days;
    }
}
