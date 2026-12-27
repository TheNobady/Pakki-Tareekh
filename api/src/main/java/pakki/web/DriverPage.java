package pakki.web;

import java.util.List;
import pakki.plan.Stop;

/**
 * Everything a driver's page shows. balerId is null on the page that all truck drivers share.
 * stop is the breakdown this driver reported, or null.
 */
public record DriverPage(String balerId, int currentDay, List<Job> today, List<Job> tomorrow, Stop stop) {

    /**
     * buyer is null for a baler. canDo is false while a truck still waits for the baler.
     */
    public record Job(String lotId, String village, int tonnes, String buyer, boolean done, boolean canDo) {}
}
