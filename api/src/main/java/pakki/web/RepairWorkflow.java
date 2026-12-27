package pakki.web;

import java.util.UUID;

/** Something outside this app that runs the steps of a repair and survives a restart. */
public interface RepairWorkflow {

    /** Asks for a repair of all open breakdowns of a season. Throws if the request can't be sent. */
    void start(UUID seasonId);
}
