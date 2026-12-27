package dev.is300h.obd.runtime

import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.ChannelMode
import dev.is300h.obd.audio.HeadUnitAdvisor
import dev.is300h.obd.audio.MicCalibration
import dev.is300h.obd.audio.OctaveRta
import dev.is300h.obd.audio.RtaBand
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.audio.ToneAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Plays test noise, records the mic and turns the capture into head unit advice. */
internal class CabinMeasureControl(core: RuntimeCore) {
    private val context = core.context
    private val scope = core.scope
    private val now = core.now
    private val _state = core.state

    fun measureAudio(balance: Boolean) {
        if (_state.value.audioBusy) return
        _state.update { it.copy(audioBusy = true, audioStatus = "Playing pink noise and recording the mic…") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val engine = CabinAudioEngine(context)
                val stereo = analyzeCapture(engine.measure(ChannelMode.BOTH))
                val balanceAdvice = if (balance) {
                    val left = HeadUnitAdvisor.levelDb(engine.measure(ChannelMode.LEFT), 48_000)
                    val right = HeadUnitAdvisor.levelDb(engine.measure(ChannelMode.RIGHT), 48_000)
                    HeadUnitAdvisor.balance(left, right, null, null)
                } else {
                    null
                }
                val target = _state.value.audioTarget
                AudioMeasurement(
                    label = "live",
                    timestampMs = now(),
                    profileId = _state.value.profile.id,
                    target = target,
                    bands = stereo,
                    tone = HeadUnitAdvisor.tone(stereo, TargetCurve.bands(target)),
                    balance = balanceAdvice,
                    demo = false,
                    calibrated = MicCalibration.parse(_state.value.audioCalibration).isNotEmpty(),
                )
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { measurement ->
                        current.copy(
                            audioBusy = false,
                            audioPrevious = current.audioCurrent,
                            audioCurrent = measurement,
                            audioStatus = measureStatus(measurement),
                            audioDspText = if (current.audioDspMode) dspText(measurement) else current.audioDspText,
                        )
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, audioStatus = "Audio measure failed: ${error.message}")
                    },
                )
            }
        }
    }

    private fun measureStatus(measurement: AudioMeasurement): String =
        if (_state.value.audioDspMode) {
            "Measured. DSP mode: use the parametric filter proposal."
        } else {
            "Measured. Set the head unit by hand: ${measurement.tone.summary()}"
        }

    private fun analyzeCapture(pcm: ShortArray): List<RtaBand> {
        val bands = OctaveRta.analyzeCapture(ToneAnalysis.pcmToDouble(pcm), 48_000)
        val raw = OctaveRta.smooth(OctaveRta.normalizeMidband(bands))
        return MicCalibration.apply(raw, MicCalibration.parse(_state.value.audioCalibration))
    }
}
