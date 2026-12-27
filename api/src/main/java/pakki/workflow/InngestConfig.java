package pakki.workflow;

import com.inngest.Inngest;
import com.inngest.InngestFunction;
import com.inngest.ServeConfig;
import com.inngest.springboot.InngestConfiguration;
import java.util.HashMap;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pakki.web.RepairWorkflow;
import pakki.web.SeasonService;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@UsesInngest
public class InngestConfig extends InngestConfiguration {

    private final ObjectProvider<SeasonService> seasons;
    private final JsonMapper json;
    private final boolean isDev;

    /** The service is looked up later, because it needs the workflow bean from this class. */
    public InngestConfig(
            ObjectProvider<SeasonService> seasons, JsonMapper json, @Value("${INNGEST_DEV:}") String dev) {
        this.seasons = seasons;
        this.json = json;
        this.isDev = dev.equals("1");
    }

    @Override
    protected HashMap<String, InngestFunction> functions() {
        HashMap<String, InngestFunction> functions = new HashMap<>();
        functions.put(ReplanBlock.ID, new ReplanBlock(seasons.getObject(), json));
        return functions;
    }

    /** The mode is set by hand, because the SDK would take a missing INNGEST_DEV as a local server. */
    @Bean
    @Override
    protected Inngest inngestClient() {
        return new Inngest("pakki-tareekh", null, null, null, isDev);
    }

    @Bean
    @Override
    protected ServeConfig serve(Inngest client) {
        return new ServeConfig(client);
    }

    @Bean
    RepairWorkflow repairWorkflow(Inngest client) {
        return (UUID seasonId) -> client.send(ReplanBlock.disrupted(seasonId));
    }
}
