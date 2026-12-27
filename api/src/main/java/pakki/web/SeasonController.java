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
import pakki.plan.Stop;
import pakki.season.Level;
import pakki.season.MockData;
import pakki.season.Season;

@RestController
@RequestMapping("/api/seasons")
public class SeasonController {

    public record NewSeason(Level level) {}

    public record NewStop(String balerId, Integer fromDay, Integer days) {}

    public record NewDay(Integer day) {}

    private final SeasonService seasons;

    public SeasonController(SeasonService seasons) {
        this.seasons = seasons;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Season create(@RequestBody NewSeason request) {
        if (request.level() == null) {
            throw ApiException.invalidInput("Choose a level: FEW, TIGHT or ENOUGH.");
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

    @PostMapping("/{id}/stops")
    public Season stopBaler(@PathVariable UUID id, @RequestBody NewStop request) {
        if (request.balerId() == null) {
            throw ApiException.invalidInput("Choose a baler.");
        }
        if (request.fromDay() == null || request.fromDay() < 1 || request.fromDay() > 14) {
            throw ApiException.invalidInput("The first stopped day must be from 1 to 14.");
        }
        requireStopLength(request.days());
        return seasons.stopBaler(id, new Stop(request.balerId(), request.fromDay(), request.days()));
    }

    @PostMapping("/{id}/day")
    public Season moveTo(@PathVariable UUID id, @RequestBody NewDay request) {
        if (request.day() == null || request.day() < 0 || request.day() > MockData.LAST_DAY) {
            throw ApiException.invalidInput("The day must be from 0 to 15.");
        }
        return seasons.moveTo(id, request.day());
    }

    static void requireStopLength(Integer days) {
        if (days == null || days < 1 || days > 7) {
            throw ApiException.invalidInput("A stop must be 1 to 7 days long.");
        }
    }
}
