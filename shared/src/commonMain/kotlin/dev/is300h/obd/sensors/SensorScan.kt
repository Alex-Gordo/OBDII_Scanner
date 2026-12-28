package dev.is300h.obd.sensors

/** What the connected car offers through Mode 01, and the latest values of the extra sensors. */
data class SensorScan(
    /** Every reading the car says it has. Empty until it has answered. */
    val supported: Set<Int> = emptySet(),
    /** The car has been asked for its list, whether it answered or not. */
    val asked: Boolean = false,
    /** By PID. A null value means the car did not answer. A missing one has not been read yet. */
    val values: Map<Int, Double?> = emptyMap(),
    /** Data bytes of readings the app cannot decode, read once. Empty text means no answer. */
    val raw: Map<Int, String> = emptyMap(),
    /** The car's extra engine values by request. Null means no answer, a missing one has not been read yet. */
    val engine: Map<String, List<Double>?> = emptyMap(),
) {
    /** The list stays true while connected, but values get old as soon as nobody reads them. */
    fun withoutValues(): SensorScan = copy(values = emptyMap(), engine = emptyMap())
}
