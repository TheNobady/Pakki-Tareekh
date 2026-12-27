package pakki.season;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps the newest seasons in memory. A restart clears them. */
public class InMemorySeasonStore implements SeasonStore {

    static final int MAX_SEASONS = 500;

    private final Map<UUID, Season> seasons = new ConcurrentHashMap<>();
    private final Queue<UUID> oldestFirst = new ArrayDeque<>();

    /** Synchronized, because the map and the queue must change together. */
    @Override
    public synchronized boolean save(Season season) {
        Season saved = seasons.get(season.id());
        if (season.version() != (saved == null ? 0 : saved.version() + 1)) {
            return false;
        }
        seasons.put(season.id(), season);
        if (saved == null) {
            oldestFirst.add(season.id());
        }
        if (oldestFirst.size() > MAX_SEASONS) {
            seasons.remove(oldestFirst.remove());
        }
        return true;
    }

    @Override
    public Optional<Season> find(UUID id) {
        return Optional.ofNullable(seasons.get(id));
    }

    /** Looks through every season. With at most 500 small seasons, that is quick enough. */
    @Override
    public Optional<Season> findByFarmerToken(String token) {
        return seasons.values().stream()
                .filter(season -> season.dates().stream().anyMatch(date -> date.token().equals(token)))
                .findFirst();
    }

    @Override
    public Optional<Season> findByDriverToken(String token) {
        return seasons.values().stream()
                .filter(season -> season.drivers().stream().anyMatch(link -> link.token().equals(token)))
                .findFirst();
    }
}
