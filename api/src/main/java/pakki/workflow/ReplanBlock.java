package pakki.workflow;

import com.inngest.FunctionContext;
import com.inngest.InngestEvent;
import com.inngest.InngestFunction;
import com.inngest.InngestFunctionConfigBuilder;
import com.inngest.Step;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import pakki.web.RepairDraft;
import pakki.web.SeasonService;
import tools.jackson.databind.json.JsonMapper;

/**
 * Repairs the plan after a breakdown, one saved step at a time. After a restart it goes on at the next step.
 * Breakdowns within three seconds become one repair, and a season never has two repairs at once.
 *
 * <p>The SDK ends every step by throwing, so nothing here may catch exceptions around step calls.
 */
public class ReplanBlock extends InngestFunction {

    static final String ID = "replan-block";
    static final String TRIGGER = "block/disrupted";

    private final SeasonService seasons;
    private final JsonMapper json;

    ReplanBlock(SeasonService seasons, JsonMapper json) {
        this.seasons = seasons;
        this.json = json;
    }

    static InngestEvent disrupted(UUID seasonId) {
        return new InngestEvent(TRIGGER, Map.of("seasonId", seasonId.toString()));
    }

    @Override
    public InngestFunctionConfigBuilder config(InngestFunctionConfigBuilder builder) {
        return builder.id(ID)
                .name("Re-plan the block")
                .triggerEvent(TRIGGER)
                .debounce(Duration.ofSeconds(3), "event.data.seasonId")
                .concurrency(1, "event.data.seasonId", null)
                .retries(2);
    }

    @Override
    public Object execute(FunctionContext ctx, Step step) {
        UUID id = UUID.fromString((String) ctx.getEvent().getData().get("seasonId"));

        // Step results travel as JSON text, so our own mapper reads and writes the records.
        String solved = step.run("solve", () -> json.writeValueAsString(seasons.solveRepair(id)), String.class);
        RepairDraft draft = json.readValue(solved, RepairDraft.class);
        if (draft.stops().isEmpty()) {
            return "Nothing to repair";
        }

        boolean good = step.run("check", () -> seasons.isGoodRepair(id, draft), Boolean.class);
        if (!good) {
            step.run("keep-the-old-plan", () -> giveUp(id, draft), String.class);
            return "No good plan";
        }

        String tested = step.run("stress-test", () -> json.writeValueAsString(seasons.testRepair(id, draft)), String.class);

        // Null if the season changed since "solve". Then this draft is out of date and must not go live.
        String published = step.run(
                "publish",
                () -> seasons.publishRepair(id, draft, json.readValue(tested, RepairDraft.TestResult.class))
                        .map(json::writeValueAsString)
                        .orElse(null),
                String.class);
        if (published == null) {
            step.sendEvent("solve-again", disrupted(id));
            return "The season changed meanwhile";
        }

        InngestEvent[] changes = json.readValue(published, RepairDraft.Published.class).changes().stream()
                .map(change -> promiseChanged(id, change))
                .toArray(InngestEvent[]::new);
        if (changes.length > 0) {
            step.sendEvent("tell-the-farmers", changes);
        }
        return changes.length + " dates changed";
    }

    /** All retries failed. The old plan and dates stay, and drivers can tap again. */
    @Override
    public Object onFailure(FunctionContext ctx, Step step) {
        Map<?, ?> failed = (Map<?, ?>) ctx.getEvent().getData().get("event");
        UUID id = UUID.fromString((String) ((Map<?, ?>) failed.get("data")).get("seasonId"));
        return step.run("keep-the-old-plan", () -> {
            seasons.giveUpRepair(id, seasons.get(id).version());
            return "Old plan kept";
        }, String.class);
    }

    private String giveUp(UUID id, RepairDraft draft) {
        seasons.giveUpRepair(id, draft.version());
        return "Old plan kept";
    }

    private static InngestEvent promiseChanged(UUID seasonId, RepairDraft.Change change) {
        Map<String, Object> data = new HashMap<>();
        data.put("seasonId", seasonId.toString());
        data.put("lotId", change.lotId());
        data.put("oldClearByDay", change.oldClearByDay());
        data.put("clearByDay", change.clearByDay());
        return new InngestEvent("promise/changed", data);
    }
}
