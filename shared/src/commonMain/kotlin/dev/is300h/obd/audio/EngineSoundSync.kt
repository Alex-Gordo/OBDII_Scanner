package dev.is300h.obd.audio

/**
 * Bluetooth A2DP adds output latency. The sound is led by the recent RPM slope
 * so the speakers line up with the tach the driver is looking at.
 */
object EngineSoundSync {
    const val MAX_LATENCY_MS = 400f
    const val MAX_LEAD_RPM = 900f
    const val BLUETOOTH_FALLBACK_MS = 200f
    const val BLUETOOTH_FLOOR_MS = 80f

    fun latencyMs(writtenFrames: Long, presentedFrames: Long, sampleRate: Int): Float {
        if (sampleRate <= 0 || writtenFrames <= presentedFrames) return 0f
        val ms = (writtenFrames - presentedFrames) * 1000f / sampleRate
        return ms.coerceIn(0f, MAX_LATENCY_MS)
    }

    /**
     * Prefer the measured output latency. On Bluetooth, a reading that only
     * covers the phone buffer is replaced with a typical A2DP delay until a
     * larger timestamp arrives. [heardLaterMs] comes from the speaker check: how
     * much later than the phone believes the sound really reached the microphone.
     * Until the phone reports a delay there is nothing to add it to.
     */
    fun autoLatencyMs(measuredMs: Float, bluetooth: Boolean, heardLaterMs: Float? = null): Float {
        if (heardLaterMs != null && measuredMs > 0f) return (measuredMs + heardLaterMs).coerceIn(0f, MAX_LATENCY_MS)
        val measured = measuredMs.coerceIn(0f, MAX_LATENCY_MS)
        if (bluetooth && measured < BLUETOOTH_FLOOR_MS) return BLUETOOTH_FALLBACK_MS
        return measured
    }

    fun leadRpm(rpm: Float, previousRpm: Float, dtSec: Float, latencyMs: Float): Float {
        if (dtSec <= 0.001f || dtSec > 0.4f || latencyMs <= 0f) return rpm.coerceIn(0f, 8_000f)
        val rate = (rpm - previousRpm) / dtSec
        val lead = (rate * latencyMs / 1000f).coerceIn(-MAX_LEAD_RPM, MAX_LEAD_RPM)
        return (rpm + lead).coerceIn(0f, 8_000f)
    }

    fun effectiveLatencyMs(auto: Boolean, measuredMs: Float, bluetooth: Boolean, manualMs: Float, heardLaterMs: Float? = null): Float {
        val chosen = if (auto) autoLatencyMs(measuredMs, bluetooth, heardLaterMs) else manualMs
        return chosen.coerceIn(0f, MAX_LATENCY_MS)
    }
}
