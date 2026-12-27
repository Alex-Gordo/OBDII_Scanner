package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineDemoRun
import dev.is300h.obd.audio.EngineDrive
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The rev button: runs the needle and the sound without a car. */
internal class EngineDemoRev(core: RuntimeCore, private val sound: EngineSoundControl) {
    private val scope = core.scope
    private val _state = core.state
    private var job: Job? = null

    fun stop() {
        job?.cancel()
    }

    fun start() {
        job?.cancel()
        job = scope.launch {
            val started = System.nanoTime()
            while (isActive) {
                val t = (System.nanoTime() - started) / 1_000_000_000f
                val gears = _state.value.engineGears
                val rpm = if (gears) demoGearsRpm(t) else demoRevRpm(t)
                if (rpm == null) break
                sound.demoDrive = if (gears) EngineDrive(EngineDemoRun.speedKmh(t), EngineDemoRun.pedal(t), 0f) else null
                _state.update { it.copy(engineDemoRpm = rpm) }
                sound.sync()
                delay(16)
            }
            sound.demoDrive = null
            _state.update { it.copy(engineDemoRpm = null) }
            sound.sync()
        }
        sound.sync()
    }

    /** The needle follows the simulated gearbox during the demo, so the shifts are visible. */
    private fun demoGearsRpm(t: Float): Float? = when {
        t >= EngineDemoRun.SECONDS -> null
        t < 0.3f -> 900f
        else -> sound.output.player.gearboxRpm.coerceAtMost(9_000f)
    }

    private fun demoRevRpm(t: Float): Float? = when {
        t < 0.6f -> 900f
        t < 4.2f -> 900f + (t - 0.6f) / 3.6f * 5_500f
        t < 5.4f -> 6_400f
        t < 8.0f -> 6_400f - (t - 5.4f) / 2.6f * 5_200f
        t < 8.8f -> 1_200f
        else -> null
    }
}
