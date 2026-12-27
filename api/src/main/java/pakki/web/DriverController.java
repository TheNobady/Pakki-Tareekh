package pakki.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/driver/{token}")
public class DriverController {

    /** done is false to undo a tap. */
    public record NewTap(String lotId, Boolean done) {}

    public record NewBreakdown(Integer days) {}

    private final DriverService drivers;

    public DriverController(DriverService drivers) {
        this.drivers = drivers;
    }

    @GetMapping
    public DriverPage page(@PathVariable String token) {
        return drivers.page(token);
    }

    @PostMapping("/taps")
    public DriverPage tap(@PathVariable String token, @RequestBody NewTap request) {
        if (request.lotId() == null || request.done() == null) {
            throw ApiException.invalidInput("Choose a job.");
        }
        return drivers.tap(token, request.lotId(), request.done());
    }

    @PostMapping("/breakdown")
    public DriverPage breakdown(@PathVariable String token, @RequestBody NewBreakdown request) {
        SeasonController.requireStopLength(request.days());
        return drivers.breakdown(token, request.days());
    }
}
