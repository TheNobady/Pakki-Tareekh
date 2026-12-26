package pakki.web;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pakki.season.Level;
import pakki.season.MockDataGenerator;
import pakki.season.Season;
import pakki.season.SeasonState;
import pakki.season.SeasonStore;

@RestController
@RequestMapping("/api/seasons")
public class SeasonController {

    public record NewSeason(Level level) {}

    private final SeasonStore store;

    public SeasonController(SeasonStore store) {
        this.store = store;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Season create(@RequestBody NewSeason request) {
        if (request.level() == null) {
            throw ApiException.invalidInput("Choose a level: FEW or ENOUGH.");
        }
        Season season = new Season(
                UUID.randomUUID(),
                SeasonState.DRAFT,
                MockDataGenerator.generate(MockDataGenerator.DEFAULT_SEED, request.level()));
        store.save(season);
        return season;
    }

    @GetMapping("/{id}")
    public Season get(@PathVariable UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound("This season does not exist."));
    }
}
