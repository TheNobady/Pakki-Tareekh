package pakki.season;

import java.util.Optional;
import java.util.UUID;

/** Where seasons are kept: in memory, or in Postgres. */
public interface SeasonStore {

    /**
     * Saves a new season, or the next version of one.
     * Returns false and changes nothing if someone else saved that version first.
     */
    boolean save(Season season);

    Optional<Season> find(UUID id);

    /** Finds the season that gave a farmer this token. */
    Optional<Season> findByFarmerToken(String token);

    /** Finds the season that gave a driver this token. */
    Optional<Season> findByDriverToken(String token);
}
