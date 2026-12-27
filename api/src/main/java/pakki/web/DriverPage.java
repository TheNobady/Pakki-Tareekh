package pakki.web;

import java.util.List;
import pakki.plan.Stop;

/**
 * Everything a driver's page shows. balerId is null on the page that all truck drivers share.
 * stop is the breakdown this driver reported, or null.
 * replanning is true while any breakdown of the season is being repaired. Then nobody can tap.
 */
public record DriverPage(String balerId, int currentDay, List<Job> today, List<Job> tomorrow, Stop stop, boolean replanning) {

    /**
     * buyer is null for a baler. canDo is false while a truck still waits for the baler.
     */
    public record Job(String lotId, String village, int tonnes, String buyer, boolean done, boolean canDo) {}
}
