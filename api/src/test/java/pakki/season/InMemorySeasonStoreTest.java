package pakki.season;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InMemorySeasonStoreTest {

    private final InMemorySeasonStore store = new InMemorySeasonStore();

    @Test
    void savingAgainReplacesTheSeason() {
        Season draft = newSeason();
        store.save(draft);
        Season planned = new Season(draft.id(), SeasonState.PLANNED, draft.data(), List.of(), List.of(), List.of());
        store.save(planned);

        assertThat(store.find(draft.id())).contains(planned);
    }

    @Test
    void onlyTheOldestSeasonIsRemovedWhenFull() {
        Season first = newSeason();
        Season second = newSeason();
        store.save(first);
        store.save(second);
        for (int i = 2; i <= InMemorySeasonStore.MAX_SEASONS; i++) {
            store.save(newSeason());
        }

        assertThat(store.find(first.id())).isEmpty();
        assertThat(store.find(second.id())).contains(second);
    }

    private static Season newSeason() {
        return new Season(UUID.randomUUID(), SeasonState.DRAFT, MockDataGenerator.generate(1, Level.FEW), List.of(), List.of(), List.of());
    }
}
