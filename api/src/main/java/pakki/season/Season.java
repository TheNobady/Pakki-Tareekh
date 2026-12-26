package pakki.season;

import java.util.List;
import java.util.UUID;
import pakki.plan.Plan;

/**
 * One visitor's season. It is a record, so a change always makes a new Season.
 * plans is empty in DRAFT. After that it holds PHONE, URGENT and OURS, in that order.
 */
public record Season(UUID id, SeasonState state, MockData data, List<Plan> plans) {}
