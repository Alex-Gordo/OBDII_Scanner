package dev.is300h.obd.runtime

import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.DemoMeasurement
import dev.is300h.obd.audio.SoundCheck
import dev.is300h.obd.audio.SoundNotes
import dev.is300h.obd.audio.SpeakerDelay
import dev.is300h.obd.audio.Stage2Decision
import kotlinx.coroutines.flow.update

/** Demo measurement and the check whether a speaker upgrade is worth it. */
internal class CabinAdviceControl(core: RuntimeCore) {
    private val now = core.now
    private val _state = core.state

    fun runAudioDemo() {
        val profile = _state.value.profile.id
        val target = _state.value.audioTarget
        val measurement = DemoMeasurement.measurement(profile, target, now())
        publishAudio(
            measurement,
            if (_state.value.audioDspMode) {
                "Demo measurement. DSP mode: use the parametric filter proposal."
            } else {
                "Demo measurement. Synthetic cabin, not the car."
            },
        )
        _state.update { it.copy(soundCheck = SoundCheck(it.soundCheck.positions, status = "Demo. Made-up numbers, not your car.", fresh = true, notes = SoundNotes.of(DemoMeasurement.findings(target), SpeakerDelay("the demo car", 180f)))) }
        if (_state.value.audioDspMode) {
            _state.update { it.copy(audioDspText = dspText(measurement)) }
        }
    }

    fun evaluateStage2() {
        val bands = _state.value.audioCurrent?.bands
        if (bands == null) {
            _state.update { it.copy(stage2Summary = "Measure or run demo first, preferably after break-in.") }
            return
        }
        val report = Stage2Decision.evaluate(bands)
        _state.update { it.copy(stage2Summary = report.summary, audioStatus = report.summary) }
    }

    private fun publishAudio(measurement: AudioMeasurement, status: String) {
        _state.update {
            it.copy(audioPrevious = it.audioCurrent, audioCurrent = measurement, audioStatus = status)
        }
    }
}
