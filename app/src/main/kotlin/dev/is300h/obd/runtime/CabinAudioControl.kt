package dev.is300h.obd.runtime

import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.ui.ObdUiState
import kotlinx.coroutines.flow.update

/** Target, stage and saved sessions of the car audio screen. Independent of OBD. */
internal class CabinAudioControl(core: RuntimeCore) {
    private val store = core.store
    private val _state = core.state

    fun noteAudioStatus(message: String) {
        _state.update { it.copy(audioStatus = message) }
    }

    /** Also judges the measurement on screen anew, so that the choice shows at once. */
    fun setAudioTarget(kind: TargetCurveKind) {
        _state.update { it.withTarget(kind) }
    }

    private fun ObdUiState.withTarget(kind: TargetCurveKind): ObdUiState {
        val judged = audioCurrent?.withTarget(kind) ?: return copy(audioTarget = kind)
        return copy(
            audioTarget = kind,
            audioCurrent = judged,
            audioDspText = if (audioDspMode) dspText(judged) else audioDspText,
            audioStatus = if (audioDspMode) {
                "Filters changed to the new target."
            } else {
                "For this target, set the head unit by hand: ${judged.tone.summary()}"
            },
        )
    }

    fun saveAudioCalibration(text: String) {
        store.audioCalibration = text
        _state.update { it.copy(audioCalibration = text, audioStatus = "Calibration saved. Phone mics stay relative.") }
    }

    fun saveAudioSession(label: String) {
        val current = _state.value.audioCurrent ?: return
        val named = current.withLabel(label)
        store.saveAudio(named)
        _state.update {
            it.copy(audioCurrent = named, audioSessions = store.loadAudio(), audioStatus = "Saved ${named.label}")
        }
    }

    fun selectAudioCompare(slot: Int, sessionId: String) {
        _state.update {
            if (slot == 0) it.copy(audioCompareA = sessionId) else it.copy(audioCompareB = sessionId)
        }
    }

    fun setAudioDspMode(enabled: Boolean) {
        if (enabled && _state.value.audioStage != AudioStage.STAGE3_DSP) {
            _state.update {
                it.copy(
                    audioDspMode = false,
                    audioStatus = "Stage 1 and Stage 2 stay on Bass, Mid, Treble, Balance, Fader, and ASL. DSP mode is for Stage 3.",
                )
            }
            return
        }
        val current = _state.value.audioCurrent
        _state.update {
            it.copy(
                audioDspMode = enabled,
                audioDspText = if (enabled && current != null) dspText(current) else it.audioDspText,
                audioStatus = if (enabled) {
                    "DSP mode. Parametric filters replace the 3-band head-unit advice."
                } else {
                    "Head-unit mode. Bass, Mid, and Treble advice only."
                },
            )
        }
    }

    fun setAudioStage(stage: AudioStage) {
        store.audioStage = stage.name
        val preset = AudioSystemPresets.byStage(stage)
        _state.update {
            it.copy(
                audioStage = stage,
                audioDspMode = if (preset.hasDsp) it.audioDspMode else false,
                audioStatus = preset.summary,
            ).withTarget(preset.defaultTarget).copy(audioStatus = preset.summary)
        }
    }
}
