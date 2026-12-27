package pakki.season;

import java.util.Optional;
import java.util.UUID;

/** Where seasons are kept. A database could replace the memory version behind this interface. */
public interface SeasonStore {

    void save(Season season);

    Optional<Season> find(UUID id);

    /** Finds the season that gave a farmer this token. */
    Optional<Season> findByFarmerToken(String token);

    /** Finds the season that gave a driver this token. */
    Optional<Season> findByDriverToken(String token);
}
