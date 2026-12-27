package dev.is300h.obd.runtime

import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.RattleFinder
import dev.is300h.obd.audio.RattleMarker
import dev.is300h.obd.audio.SignalGen
import dev.is300h.obd.audio.ToneAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Slow bass sweep that looks for rattling trim. */
internal class RattleControl(core: RuntimeCore) {
    private val context = core.context
    private val scope = core.scope
    private val _state = core.state

    @Volatile private var rattleMarkRequested = false

    fun markRattleHeard() {
        rattleMarkRequested = true
    }

    fun runRattleSweep(demo: Boolean) {
        if (_state.value.audioBusy) return
        rattleMarkRequested = false
        _state.update { it.copy(audioBusy = true, rattleSummary = "", audioStatus = "Slow 20–200 Hz sweep. Tap Rattle heard if you hear a buzz.") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val markers = mutableListOf<RattleMarker>()
                val duration = 12.0
                val chunk = 0.5
                var elapsed = 0.0
                val engine = if (demo) null else CabinAudioEngine(context)
                val audio = engine?.open(48_000)
                try {
                    while (elapsed < duration) {
                        val hz = RattleFinder.sweepHz(elapsed + chunk / 2.0, duration)
                        _state.update { it.copy(rattleHz = hz) }
                        val samples = if (demo) {
                            val n = 4096
                            DoubleArray(n) { i ->
                                val tone = 0.25 * kotlin.math.sin(2.0 * Math.PI * hz * i / 48_000.0)
                                val buzz = if (hz in 75.0..90.0) 0.2 * kotlin.math.sin(2.0 * Math.PI * 113.0 * i / 48_000.0) else 0.0
                                tone + buzz
                            }
                        } else {
                            val frames = (chunk * 48_000).toInt()
                            ToneAnalysis.pcmToDouble(audio!!.playAndRecord(SignalGen.sine(frames, 48_000, hz, amplitude = 0.25)))
                        }
                        val heard = rattleMarkRequested
                        rattleMarkRequested = false
                        RattleFinder.analyzeWindow(samples, 48_000, hz, heard)?.let { markers += it }
                        elapsed += chunk
                    }
                    RattleFinder.report(markers)
                } finally {
                    audio?.close()
                }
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
}
