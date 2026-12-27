package dev.is300h.obd.runtime

import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.PolarityCapture
import dev.is300h.obd.audio.PolarityCheck
import dev.is300h.obd.audio.PolarityConfig
import dev.is300h.obd.audio.PolarityTestKind
import dev.is300h.obd.audio.SignalGen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Compares two wirings of a speaker to find the one in phase. */
internal class SpeakerCheckControl(core: RuntimeCore) {
    private val context = core.context
    private val scope = core.scope
    private val _state = core.state

    fun setPolarityKind(kind: PolarityTestKind) {
        _state.update {
            it.copy(polarityKind = kind, polarityA = null, polarityB = null, polarityAdvice = PolarityCheck.instruction(kind, PolarityConfig.A))
        }
    }

    fun demoPolarity() {
        val kind = _state.value.polarityKind
        val a = PolarityCheck.demoCapture(kind, PolarityConfig.A)
        val b = PolarityCheck.demoCapture(kind, PolarityConfig.B)
        val advice = PolarityCheck.recommend(a, b).summary
        _state.update { it.copy(polarityA = a, polarityB = b, polarityAdvice = advice, audioStatus = advice) }
    }

    fun measurePolarity(config: PolarityConfig, demo: Boolean) {
        if (_state.value.audioBusy) return
        val kind = _state.value.polarityKind
        _state.update { it.copy(audioBusy = true, audioStatus = PolarityCheck.instruction(kind, config)) }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                if (demo) {
                    PolarityCheck.demoCapture(kind, config)
                } else {
                    val tones = PolarityCheck.tones(kind)
                    val pcm = CabinAudioEngine(context).playAndRecord(
                        SignalGen.toneSequence(tones, 48_000),
                        recordTailSeconds = 0.55,
                    )
                    PolarityCheck.levelsFromMono(pcm, 48_000, tones).let {
                        PolarityCapture(kind, config, it)
                    }
                }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { capture ->
                        val a = if (config == PolarityConfig.A) capture else current.polarityA
                        val b = if (config == PolarityConfig.B) capture else current.polarityB
                        val advice = if (a != null && b != null) PolarityCheck.recommend(a, b).summary else PolarityCheck.instruction(kind, PolarityConfig.B)
                        current.copy(audioBusy = false, polarityA = a, polarityB = b, polarityAdvice = advice, audioStatus = advice)
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, audioStatus = "Polarity measure failed: ${error.message}")
                    },
                )
            }
        }
    }
}
