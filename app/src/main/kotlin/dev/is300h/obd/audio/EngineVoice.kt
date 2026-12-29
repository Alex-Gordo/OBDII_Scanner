package dev.is300h.obd.audio

import android.os.Process

/** What the engine should sound like now. A new one replaces the old one whole. */
internal class EngineTarget(
    val rpm: Float = 0f,
    val load: Float = 0.2f,
    val volume: Float = 0.55f,
    val audible: Boolean = false,
    val drive: EngineDrive? = null,
    val leadSec: Float = 0f,
)

/** The worker loops that feed the native core or the Kotlin fallback until [running] turns false. */
internal class EngineVoice(
    private val focus: EngineAudioFocus,
    private val target: () -> EngineTarget,
    private val running: () -> Boolean,
    private val publishRoute: () -> Unit,
) {
    val gearbox = GearboxDriver()
    private val synth by lazy { V10Synth(FallbackTrack.SAMPLE_RATE) }

    /** The native core renders on its own audio thread. This only moves its targets. */
    fun driveNative(engineIndex: () -> Int) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        gearbox.reset()
        var ticks = 0
        while (running()) {
            pushNative(engineIndex())
            if (ticks++ % ROUTE_EVERY_TICKS == 0) lookAround()
            try {
                Thread.sleep(TICK_MS)
            } catch (_: InterruptedException) {
                return
            }
        }
    }

    private fun lookAround() {
        focus.retryIfRefused()
        publishRoute()
    }

    private fun pushNative(engineIndex: Int) {
        val now = target()
        val gain = now.volume * focus.gain
        val play = now.audible && !focus.paused
        val geared = gearbox.step(now.drive, engineIndex, now.leadSec)
        if (geared == null) {
            NativeEngineSound.setTarget(now.rpm, now.load, gain, play, sparkCut = false, slewMs = TACH_SLEW_MS)
            return
        }
        NativeEngineSound.setTarget(geared.rpm, geared.load, gain, play, geared.sparkCut, GEARBOX_SLEW_MS)
        if (geared.gearIn) NativeEngineSound.gearIn()
    }

    fun playFallback(out: FallbackTrack) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        gearbox.reset()
        var routeAt = System.nanoTime()
        while (running()) {
            val now = target()
            val geared = gearbox.step(now.drive, GearboxDriver.FALLBACK_ENGINE, now.leadSec)
            synth.setTarget(
                geared?.rpm ?: now.rpm,
                geared?.load ?: now.load,
                now.volume * focus.gain,
                now.audible && !focus.paused,
            )
            if (!out.write(synth, running)) return
            if (System.nanoTime() - routeAt >= ROUTE_EVERY_NS) {
                routeAt = System.nanoTime()
                lookAround()
            }
        }
    }

    private companion object {
        const val TICK_MS = 10L
        const val ROUTE_EVERY_TICKS = 25
        const val ROUTE_EVERY_NS = 250_000_000L

        /** Tach readings arrive in steps, so they are smoothed more than the gearbox, which moves every tick. */
        const val TACH_SLEW_MS = 40f
        const val GEARBOX_SLEW_MS = 12f
    }
}
