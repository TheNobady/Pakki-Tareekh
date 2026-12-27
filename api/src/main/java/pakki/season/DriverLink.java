package pakki.season;

/** The secret link of one baler driver, or of all truck drivers together. Then balerId is null. */
public record DriverLink(String token, String balerId) {}
