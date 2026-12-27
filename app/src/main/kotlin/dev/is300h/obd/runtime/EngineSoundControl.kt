package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineDrive
import dev.is300h.obd.audio.EngineSoundPolicy
import dev.is300h.obd.audio.PedalScale
import kotlinx.coroutines.flow.update

/** Plays the simulated engine and keeps it in step with the car, the settings and the output. */
internal class EngineSoundControl(core: RuntimeCore) {
    private val _state = core.state
    val output = EngineOutput(core.context)
    val routes = EngineRouteWatcher(core, output.player, ::sync)
    private val lead = EngineLead()

    /** The app is on screen. */
    @Volatile var foreground = false
        private set
    @Volatile private var closed = false
    private var car = CarInput(rpm = 0f, speedKmh = 0f, load = 0.15f, drive = null)
    var demoDrive: EngineDrive? = null
    val pedalScale = PedalScale()

    init {
        output.player.setEngine(resolvedEngineIndex(core.store))
        routes.register()
        routes.refresh()
    }

    fun setForeground(foreground: Boolean) {
        this.foreground = foreground
        if (!foreground) {
            output.stop()
        } else {
            closed = false
            routes.register()
            sync()
        }
    }

    fun close() {
        closed = true
        foreground = false
        output.stop()
        routes.unregister()
    }

    /**
     * [speedKmh] decides whether the sound may play. [roadSpeedKmh] drives the
     * simulated gears and differs only in the offline demo, which counts as parked.
     */
    fun updateDrive(rpm: Float, speedKmh: Float?, roadSpeedKmh: Float?, load: Float, powerKw: Float) {
        val pedal = _state.value.live.acceleratorPedalPct?.let { pedalScale.fraction(it.toFloat()) }
        car = CarInput(rpm, speedKmh, load, roadSpeedKmh?.let { EngineDrive(it, pedal, powerKw) })
        sync()
    }

    /** True while the simulated gears are playing and need quick speed and pedal readings. */
    fun followsDrive(): Boolean {
        val state = _state.value
        return state.engineSound && state.engineGears && !state.engineSoundMutedMoving && foreground && !closed
    }

    fun sync() {
        val state = _state.value
        val demo = state.engineDemoRpm != null
        val play = EngineSoundPolicy.shouldPlay(
            enabled = state.engineSound,
            speedKmh = car.speedKmh,
            parkedOnly = state.engineParkedOnly,
            allowDriving = state.engineAllowDriving,
            demoRev = demo,
        )
        val gears = if (!state.engineGears) null else if (demo) demoDrive else car.drive
        val rpm = state.engineDemoRpm ?: car.rpm.coerceAtLeast(0f)
        val load = if (demo) 0.35f + (rpm / 8_000f) * 0.6f else car.load
        val latency = latencyMs(state)
        val ledRpm = lead.rpm(rpm, System.nanoTime(), latency)
        // With gears on and no road speed there is nothing to simulate, so stay silent.
        val audible = play && (gears != null || !state.engineGears)
        output.player.update(ledRpm, load, state.engineVolume, audible, gears, latency / 1000f)
        val wantPlay = foreground && !closed && (state.engineSound || demo)
        if (wantPlay && gears == null && kotlin.math.abs(ledRpm - rpm) > 1f) {
            output.settleLater(::sync)
        } else {
            output.cancelSettle()
        }
        output.play(wantPlay)
        showMuted(demo)
    }

    private fun showMuted(demo: Boolean) {
        val state = _state.value
        val mutedMoving = state.engineSound && !demo &&
            EngineSoundPolicy.mutedWhileMoving(state.engineParkedOnly, state.engineAllowDriving) &&
            (car.speedKmh ?: 0f) > 0.5f
        if (state.engineSoundMutedMoving != mutedMoving) {
            _state.update { it.copy(engineSoundMutedMoving = mutedMoving) }
        }
    }
}
