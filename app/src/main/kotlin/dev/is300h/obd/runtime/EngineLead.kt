package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineSoundSync

/** Runs the sound a little ahead of the needle, to make up for a slow output such as Bluetooth. */
internal class EngineLead {
    private var lastSoundRpm = 0f
    private var lastSoundRpmAtNs = 0L
    private var lastLedRpm = 0f

    fun rpm(rpm: Float, now: Long, latency: Float): Float =
        if (rpm != lastSoundRpm || lastSoundRpmAtNs == 0L) {
            val dt = if (lastSoundRpmAtNs == 0L) 0f else (now - lastSoundRpmAtNs) / 1_000_000_000f
            EngineSoundSync.leadRpm(rpm, lastSoundRpm, dt, latency).also {
                lastSoundRpm = rpm
                lastSoundRpmAtNs = now
                lastLedRpm = it
            }
        } else {
            if (now - lastSoundRpmAtNs > 400_000_000L) lastLedRpm = rpm
            lastLedRpm
        }
}
