package pakki.promise;

/** Why a lot can't be served. The first cause that fits is used, in this order. */
public enum EarlyNo {
    NO_BALER,
    NO_TRUCK,
    BUYER_FULL,
    /** Each machine and buyer has room on some day, but not in an order that works. */
    NO_TIME
}
