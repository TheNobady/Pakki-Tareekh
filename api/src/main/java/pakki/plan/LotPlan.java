package pakki.plan;

/**
 * What happens to one lot. Baler and bale day are null if it is never packed.
 * Buyer and lift day are null if no truck takes it, and then it is not collected.
 */
public record LotPlan(String lotId, String balerId, Integer baleDay, String buyerId, Integer liftDay) {}
