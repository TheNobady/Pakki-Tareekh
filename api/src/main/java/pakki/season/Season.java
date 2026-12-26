package pakki.season;

import java.util.UUID;

/** One visitor's season. It is a record, so a change always makes a new Season. */
public record Season(UUID id, SeasonState state, MockData data) {}
