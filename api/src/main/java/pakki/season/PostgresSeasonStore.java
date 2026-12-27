package pakki.season;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

/** Keeps each season as one JSON document in Postgres, so a restart loses nothing. */
public class PostgresSeasonStore implements SeasonStore, AutoCloseable {

    private final HikariDataSource database;
    private final JdbcClient sql;
    private final JsonMapper json;

    /** @param url as hosts give it: postgresql://user:password@host:port/name */
    public PostgresSeasonStore(String url, JsonMapper json) {
        this.database = connect(URI.create(url));
        this.sql = JdbcClient.create(database);
        this.json = json;
        sql.sql("create table if not exists season (id uuid primary key, version int not null, body jsonb not null)")
                .update();
        // Farmers and drivers come with a token, not with a season ID.
        sql.sql("create index if not exists season_dates on season using gin ((body -> 'dates') jsonb_path_ops)").update();
        sql.sql("create index if not exists season_drivers on season using gin ((body -> 'drivers') jsonb_path_ops)").update();
    }

    private static HikariDataSource connect(URI url) {
        String[] login = url.getRawUserInfo().split(":", 2);
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://%s:%d%s".formatted(
                url.getHost(), url.getPort() == -1 ? 5432 : url.getPort(), url.getRawPath()));
        config.setUsername(decode(login[0]));
        config.setPassword(decode(login[1]));
        config.setMaximumPoolSize(5);
        return new HikariDataSource(config);
    }

    /** Not URLDecoder, because that one turns a plus sign into a space. */
    private static String decode(String part) {
        return URI.create("x:/" + part).getPath().substring(1);
    }

    /** One statement checks the version and writes, so of two savers only one can win. */
    @Override
    public boolean save(Season season) {
        String body = json.writeValueAsString(season);
        if (season.version() == 0) {
            return sql.sql("insert into season (id, version, body) values (:id, 0, :body::jsonb) on conflict do nothing")
                    .param("id", season.id())
                    .param("body", body)
                    .update() == 1;
        }
        return sql.sql("update season set version = :version, body = :body::jsonb where id = :id and version = :version - 1")
                .param("id", season.id())
                .param("version", season.version())
                .param("body", body)
                .update() == 1;
    }

    @Override
    public Optional<Season> find(UUID id) {
        return sql.sql("select body from season where id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .map(this::read);
    }

    @Override
    public Optional<Season> findByFarmerToken(String token) {
        return findByToken("dates", token);
    }

    @Override
    public Optional<Season> findByDriverToken(String token) {
        return findByToken("drivers", token);
    }

    private Optional<Season> findByToken(String list, String token) {
        return sql.sql("select body from season where body -> '" + list + "' @> :wanted::jsonb")
                .param("wanted", json.writeValueAsString(List.of(Map.of("token", token))))
                .query(String.class)
                .optional()
                .map(this::read);
    }

    private Season read(String body) {
        return json.readValue(body, Season.class);
    }

    @Override
    public void close() {
        database.close();
    }
}
