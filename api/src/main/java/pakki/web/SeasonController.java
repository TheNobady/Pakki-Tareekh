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
import pakki.season.Season;

@RestController
@RequestMapping("/api/seasons")
public class SeasonController {

    public record NewSeason(Level level) {}

    private final SeasonService seasons;

    public SeasonController(SeasonService seasons) {
        this.seasons = seasons;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Season create(@RequestBody NewSeason request) {
        if (request.level() == null) {
            throw ApiException.invalidInput("Choose a level: FEW or ENOUGH.");
        }
        return seasons.create(request.level());
    }

    @GetMapping("/{id}")
    public Season get(@PathVariable UUID id) {
        return seasons.get(id);
    }

    @PostMapping("/{id}/plans")
    public Season makePlans(@PathVariable UUID id) {
        return seasons.makePlans(id);
    }

    @PostMapping("/{id}/dates")
    public Season giveDates(@PathVariable UUID id) {
        return seasons.giveDates(id);
    }
}
