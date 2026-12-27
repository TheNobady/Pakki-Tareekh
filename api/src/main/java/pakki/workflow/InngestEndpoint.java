package pakki.workflow;

import com.inngest.springboot.InngestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Inngest calls this path to run one step at a time. Outside of dev mode, every call must be signed. */
@RestController
@RequestMapping("/api/inngest")
@UsesInngest
public class InngestEndpoint extends InngestController {}
