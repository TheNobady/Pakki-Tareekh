package pakki.promise;

public enum DateStatus {
    /** The farmer has a date. */
    PROMISED,
    /** After a repair, the date is still good. */
    HELD,
    /** After a repair, the farmer has a later date. */
    MOVED,
    /** The farmer got an early no. */
    REFUSED
}
