package pakki.promise;

/**
 * What one farmer is told. The token is the secret part of the farmer's link.
 * clearByDay is null for an early no, and earlyNo is null for a date.
 * oldClearByDay is the date before the last repair. It is null if there was no repair or no date.
 */
public record LotDate(
        String lotId, String token, DateStatus status, Integer clearByDay, EarlyNo earlyNo, Integer oldClearByDay) {}
