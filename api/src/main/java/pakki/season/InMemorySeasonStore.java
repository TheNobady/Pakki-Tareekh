package pakki.season;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Keeps the newest seasons in memory. A restart clears them. */
@Component
public class InMemorySeasonStore implements SeasonStore {

    static final int MAX_SEASONS = 500;

    private final Map<UUID, Season> seasons = new ConcurrentHashMap<>();
    private final Queue<UUID> oldestFirst = new ArrayDeque<>();

    /** Synchronized, because the map and the queue must change together. */
    @Override
    public synchronized void save(Season season) {
        boolean isNew = seasons.put(season.id(), season) == null;
        if (isNew) {
            oldestFirst.add(season.id());
        }
        if (oldestFirst.size() > MAX_SEASONS) {
            seasons.remove(oldestFirst.remove());
        }
    }

    @Override
    public Optional<Season> find(UUID id) {
        return Optional.ofNullable(seasons.get(id));
    }
}
