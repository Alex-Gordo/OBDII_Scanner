package dev.is300h.obd.audio

enum class PolarityConfig { A, B }

enum class PolarityTestKind { DOOR_AB, LEFT_RIGHT }

data class ToneLevel(val hz: Double, val db: Double)

data class PolarityCapture(
    val kind: PolarityTestKind,
    val config: PolarityConfig,
    val levels: List<ToneLevel>,
) {
    fun averageDb(): Double = if (levels.isEmpty()) -120.0 else levels.map { it.db }.average()
}

data class PolarityRecommendation(
    val winner: PolarityConfig,
    val deltaDb: Double,
    val criticalHz: Double?,
    val summary: String,
)
