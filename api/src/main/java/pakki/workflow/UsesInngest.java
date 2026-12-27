package pakki.workflow;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

/** Only exists when Inngest is set up. Without it, the app repairs the plan by itself. */
@Retention(RetentionPolicy.RUNTIME)
@ConditionalOnExpression("'${INNGEST_EVENT_KEY:}' != '' or '${INNGEST_DEV:}' == '1'")
@interface UsesInngest {}
