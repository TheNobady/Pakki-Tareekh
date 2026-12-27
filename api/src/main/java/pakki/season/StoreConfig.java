package pakki.season;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/** Seasons go to Postgres if DATABASE_URL is set, and stay in memory if it is not. */
@Configuration
public class StoreConfig {

    @Bean
    SeasonStore seasonStore(@Value("${DATABASE_URL:}") String url, JsonMapper json) {
        return url.isBlank() ? new InMemorySeasonStore() : new PostgresSeasonStore(url, json);
    }
}
