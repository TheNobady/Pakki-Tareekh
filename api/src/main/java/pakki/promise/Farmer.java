package pakki.promise;

/** Everything the farmer's page shows. It says nothing about other lots. */
public record Farmer(
        String lotId,
        String village,
        int tonnes,
        DateStatus status,
        Integer clearByDay,
        boolean pakki,
        Integer percent,
        Integer baleDay,
        Integer liftDay,
        EarlyNo earlyNo,
        int currentDay) {}
