package dev.is300h.obd.alerts

/** User-configurable alert thresholds. Defaults are conservative starter values. */
data class AlertSettings(
    val hvTempC: Double = 45.0,
    val twelveVoltLow: Double = 12.0,
    val blockDeltaV: Double = 0.30,
    val notifyNewDtcs: Boolean = true,
)

enum class AlertKind { NEW_DTC, HV_TEMP, TWELVE_VOLT, BLOCK_DELTA, COOLANT, INVERTER, TWELVE_VOLT_REST }

data class AlertEvent(
    val kind: AlertKind,
    val title: String,
    val message: String,
    val timestampMs: Long,
    /** The trouble code behind a [AlertKind.NEW_DTC] alert. */
    val code: String? = null,
    /** The driver should act now, so it may interrupt. */
    val urgent: Boolean = false,
)
