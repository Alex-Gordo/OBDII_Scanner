package dev.is300h.obd.runtime

import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.audio.SignalGen
import dev.is300h.obd.audio.ToneAnalysis
import dev.is300h.obd.audio.VolumeStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Finds the loudest head unit volume that stays clean. */
internal class CleanVolumeControl(core: RuntimeCore) {
    private val context = core.context
    private val scope = core.scope
    private val _state = core.state

    fun addVolumeStep(huVolume: Int, demo: Boolean) {
        if (_state.value.audioBusy) return
        _state.update { it.copy(audioBusy = true, audioStatus = "Playing ${CleanVolumeFinder.TEST_HZ.toInt()} Hz. ${CleanVolumeFinder.CAVEAT}") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                if (demo) {
                    val thd = if (huVolume >= 28) 0.11 else 0.03
                    VolumeStep(huVolume, CleanVolumeFinder.TEST_HZ, -30.0 + huVolume, thd)
                } else {
                    val frames = 48_000
                    val pcm = CabinAudioEngine(context).playAndRecord(SignalGen.sine(frames, 48_000, CleanVolumeFinder.TEST_HZ, amplitude = 0.28))
                    val samples = ToneAnalysis.pcmToDouble(pcm)
                    VolumeStep(
                        huVolume = huVolume,
                        fundamentalHz = CleanVolumeFinder.TEST_HZ,
                        fundamentalDb = ToneAnalysis.levelDb(samples, 48_000, CleanVolumeFinder.TEST_HZ),
                        thd = ToneAnalysis.thd(samples, 48_000, CleanVolumeFinder.TEST_HZ),
                    )
                }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { step ->
                        val steps = current.volumeSteps.filter { it.huVolume != step.huVolume } + step
                        val evaluated = CleanVolumeFinder.evaluate(steps)
                        current.copy(audioBusy = false, volumeSteps = evaluated.steps, volumeSummary = evaluated.summary, audioStatus = evaluated.summary)
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, audioStatus = "Volume step failed: ${error.message}")
                    },
                )
            }
        }
    }

    fun clearVolumeSteps() {
        _state.update { it.copy(volumeSteps = emptyList(), volumeSummary = CleanVolumeFinder.CAVEAT) }
    }
}
