package dev.is300h.obd.audio

enum class TargetCurveKind { FLAT, CAR_HOUSE }

object TargetCurve {
    fun bands(kind: TargetCurveKind): List<RtaBand> = OctaveRta.CENTERS_HZ.map { hz ->
        RtaBand(hz, targetDb(kind, hz))
    }

    fun targetDb(kind: TargetCurveKind, hz: Double): Double = when (kind) {
        TargetCurveKind.FLAT -> 0.0
        TargetCurveKind.CAR_HOUSE -> house(hz)
    }

    /**
     * Gentle car house curve: a few dB of bass lift below ~120 Hz and a mild
     * treble roll-off. Not a published Lexus curve.
     */
    private fun house(hz: Double): Double = when {
        hz <= 40.0 -> 4.0
        hz <= 80.0 -> 3.0
        hz <= 125.0 -> 1.5
        hz >= 12500.0 -> -2.0
        hz >= 8000.0 -> -1.0
        else -> 0.0
    }
}
