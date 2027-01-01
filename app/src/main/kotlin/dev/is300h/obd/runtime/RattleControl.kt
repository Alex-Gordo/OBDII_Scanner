package dev.is300h.obd.runtime

import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.RattleFinder
import dev.is300h.obd.audio.RattleReport
import dev.is300h.obd.audio.RattleSweep
import dev.is300h.obd.audio.SignalGen
import dev.is300h.obd.audio.SweepIssue
import dev.is300h.obd.audio.SweepRetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList

/** Slow bass sweep that looks for rattling trim. */
internal class RattleControl(core: RuntimeCore) {
    private val context = core.context
    private val scope = core.scope
    private val _state = core.state

    /** How much is recorded so far, and how much there was at each tap. */
    @Volatile private var recorded = 0
    private val heardAt = CopyOnWriteArrayList<Int>()

    fun markRattleHeard() {
        heardAt += recorded
    }

    fun runRattleSweep(demo: Boolean) {
        if (_state.value.audioBusy) return
        heardAt.clear()
        recorded = 0
        _state.update { it.copy(audioBusy = true, rattleSummary = "", audioStatus = "Slow 20–200 Hz sweep. Tap Rattle heard if you hear a buzz.") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val recording = if (demo) demoRecording() else record()
                RattleSweep.analyze(recording, heardAt.toList())?.let(RattleFinder::report)
                    ?: RattleReport(emptyList(), SweepRetry.advice(SweepIssue.NOT_HEARD))
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { report ->
                        current.copy(audioBusy = false, rattleHz = null, rattleSummary = report.summary, audioStatus = report.summary)
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, rattleHz = null, audioStatus = "Rattle sweep failed: ${error.message}")
                    },
                )
            }
        }
    }

    private fun record(): ShortArray {
        val audio = CabinAudioEngine(context).open(RattleSweep.RATE)
        try {
            val parts = mutableListOf<ShortArray>()
            fun play(sound: ShortArray, tail: Double = 0.0) {
                parts += audio.playAndRecord(sound, tail)
                recorded += parts.last().size
            }
            play(RattleSweep.intro())
            for (step in 0 until RattleSweep.STEPS) {
                _state.update { it.copy(rattleHz = RattleSweep.hz(step)) }
                play(RattleSweep.step(step), if (step == RattleSweep.STEPS - 1) RattleSweep.TAIL_SECONDS else 0.0)
            }
            return joined(parts)
        } finally {
            audio.close()
        }
    }

    /** The sweep as it was sent, with a made-up buzz between 75 and 90 Hz. */
    private fun demoRecording(): ShortArray {
        val parts = listOf(RattleSweep.intro()) + (0 until RattleSweep.STEPS).map { step ->
            val buzz = if (RattleSweep.hz(step) in 75.0..90.0) SignalGen.sine(RattleSweep.STEP_FRAMES, RattleSweep.RATE, 113.0, amplitude = 0.35) else null
            RattleSweep.step(step).let { tone -> if (buzz == null) tone else ShortArray(tone.size) { (tone[it] + buzz[it]).toShort() } }
        }
        return joined(parts.map { stereo -> ShortArray(stereo.size / 2) { stereo[it * 2] } })
    }

    private fun joined(parts: List<ShortArray>): ShortArray {
        val all = ShortArray(parts.sumOf { it.size })
        parts.fold(0) { at, part -> part.copyInto(all, at); at + part.size }
        return all
    }
}
