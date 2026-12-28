package dev.is300h.obd.cartest

/** What "Test my car" is doing. */
enum class CarTestStep {
    /** Neither engine speed nor speed came back, so the car is asleep or the adapter is stuck. */
    NO_CAR,

    /** Asking everything once. The car has to stand still. */
    ASKING,

    /** The drive has begun, and the car stands still for a moment. Some open questions fit in. */
    CATCHING_UP,

    /** Questions are left, but the car moves. They wait for the next stop. */
    MOVING,

    /** Questions are left, and without a speed the app cannot tell that the car stands still. */
    NO_SPEED,

    /** Like [RECORDING], but the adapter was too slow to ask the control units that need an address of their own. */
    TOO_SLOW,

    /** Everything was asked. What the car answers is read again and again. */
    RECORDING,
}

/** Why a test ended. */
enum class CarTestEnd(val text: String) {
    STOPPED("You stopped the test."),
    QUIET("The car did not answer for five minutes, so the test ended by itself."),
    LINK_LOST("The adapter was out of reach for five minutes, so the test ended by itself."),
    LONG_ENOUGH("Two hours are recorded, which is plenty, so the test ended by itself."),
    DISCONNECTED("The connection was closed, so the test ended."),
    NOT_SAVED("The phone could not save more, so the test ended. Is its storage full?"),
}
