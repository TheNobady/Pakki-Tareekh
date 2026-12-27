package pakki.season;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pakki.plan.BadDays;
import pakki.plan.ManualPlanner;
import pakki.plan.Plan;
import pakki.plan.Taps;
import pakki.promise.Promises;
import pakki.promise.Tokens;
import tools.jackson.databind.json.JsonMapper;

/** Needs a real database, so it only runs when TEST_DATABASE_URL is set. */
@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")
class PostgresSeasonStoreTest {

    private final String url = System.getenv("TEST_DATABASE_URL");

    @Test
    void aSeasonSurvivesARestart() {
        MockData data = MockDataGenerator.generate(1, Level.TIGHT);
        Plan plan = ManualPlanner.urgent(data);
        Season draft = new Season(UUID.randomUUID(), data);
        Season planned = draft.planned(List.of(ManualPlanner.phone(data), plan, plan));
        Season issued = planned.issued(
                Promises.give(data, plan, BadDays.DEFAULT), List.of(new DriverLink(Tokens.next(), "B1")));
        Season season = issued.withTaps(Taps.NONE.withBaled("L01", 3));
        try (PostgresSeasonStore store = open()) {
            for (Season version : List.of(draft, planned, issued, season)) {
                assertThat(store.save(version)).isTrue();
            }
        }
        try (PostgresSeasonStore store = open()) {
            assertThat(store.find(season.id())).contains(season);
            assertThat(store.findByFarmerToken(season.dates().get(7).token())).contains(season);
            assertThat(store.findByDriverToken(season.drivers().get(0).token())).contains(season);
            assertThat(store.findByFarmerToken("nobody")).isEmpty();
            assertThat(store.find(UUID.randomUUID())).isEmpty();
        }
    }

    @Test
    void anOldVersionNeverOverwritesANewerOne() {
        Season first = new Season(UUID.randomUUID(), MockDataGenerator.generate(1, Level.FEW));
        try (PostgresSeasonStore store = open()) {
            store.save(first);
            assertThat(store.save(first.onDay(3))).isTrue();
            assertThat(store.save(first.onDay(4))).isFalse();
            assertThat(store.find(first.id()).orElseThrow().currentDay()).isEqualTo(3);
        }
    }

    private PostgresSeasonStore open() {
        return new PostgresSeasonStore(url, JsonMapper.builder().build());
    }
}
