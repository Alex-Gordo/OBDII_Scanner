package dev.is300h.obd.sensors

/** How a value compares with a known limit. Most values have none, and then the app says nothing about them. */
enum class SensorStatus(val label: String) {
    OK("OK"),
    WATCH("Watch"),
    BAD("Not OK"),
    NO_LIMIT(""),
}

/** A verdict and the limit behind it. */
data class Judgement(val status: SensorStatus, val note: String)

data class SensorRow(
    val name: String,
    /** Null when there is no reading. */
    val value: String?,
    val judgement: Judgement? = null,
    /** The car was asked and did not answer. Otherwise a missing value has just not been read yet. */
    val silent: Boolean = false,
    /** More about the value, without a verdict. */
    val detail: String? = null,
) {
    /** A missing value is never OK. */
    val status: SensorStatus get() = if (value == null) SensorStatus.NO_LIMIT else judgement?.status ?: SensorStatus.NO_LIMIT
    val shown: String get() = value ?: if (silent) "No answer" else "—"
    val note: String? get() = judgement?.note?.takeIf { value != null } ?: detail
}

data class SensorSection(val title: String, val rows: List<SensorRow>, val note: String? = null)
