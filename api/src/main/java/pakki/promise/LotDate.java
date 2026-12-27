package pakki.promise;

import java.util.List;

/**
 * What one farmer is told. The token is the secret part of the farmer's link.
 * clearByDay is null for an early no, and earlyNo is null for a date.
 * pakki is true if the date held in enough test seasons. If not, the date is kacchi, which means provisional.
 * percent is in how many of 100 test seasons the field was empty by the date. It is null for an early no.
 * dayCounts has 16 numbers: how many test seasons emptied the field on each day.
 * oldClearByDay is the date before the last repair. It is null if there was no repair or no date.
 */
public record LotDate(
        String lotId,
        String token,
        DateStatus status,
        Integer clearByDay,
        boolean pakki,
        Integer percent,
        List<Integer> dayCounts,
        EarlyNo earlyNo,
        Integer oldClearByDay) {}
