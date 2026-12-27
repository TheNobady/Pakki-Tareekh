package pakki.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import pakki.promise.Farmer;

@RestController
public class FarmerController {

    private final SeasonService seasons;

    public FarmerController(SeasonService seasons) {
        this.seasons = seasons;
    }

    @GetMapping("/api/farmer/{token}")
    public Farmer farmer(@PathVariable String token) {
        return seasons.farmer(token);
    }
}
