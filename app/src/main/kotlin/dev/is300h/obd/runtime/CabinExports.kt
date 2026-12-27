package dev.is300h.obd.runtime

import dev.is300h.obd.audio.AudioCompare
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.ParametricEq
import dev.is300h.obd.audio.RewExport
import dev.is300h.obd.audio.TargetCurve
import java.io.File
import kotlinx.coroutines.flow.update

/** Writes car audio results to files the user can share. */
internal class CabinExports(core: RuntimeCore) {
    private val store = core.store
    private val _state = core.state

    fun exportAudioSession(sessionId: String? = null): File? {
        val measurement = measurementForExport(sessionId) ?: return null
        return store.writeExport("audio-${safeName(measurement)}.csv", RewExport.csv(measurement))
    }

    fun exportAudioRew(sessionId: String? = null): File? {
        val measurement = measurementForExport(sessionId) ?: return null
        return store.writeExport("audio-${safeName(measurement)}.txt", RewExport.text(measurement))
    }

    fun proposeAudioDsp(sessionId: String? = null): File? {
        val measurement = measurementForExport(sessionId) ?: return null
        val text = dspText(measurement)
        _state.update { it.copy(audioDspText = text, audioStatus = "DSP proposal ready. Factory head unit cannot load it.") }
        return store.writeExport("audio-dsp-${safeName(measurement)}.txt", text)
    }

    private fun measurementForExport(sessionId: String?): AudioMeasurement? {
        if (sessionId != null) return AudioCompare.find(_state.value.audioSessions, sessionId)
        return _state.value.audioCurrent
    }

    private fun safeName(measurement: AudioMeasurement): String =
        measurement.label.replace(Regex("[^A-Za-z0-9._-]+"), "_") + "-" + measurement.timestampMs
}

internal fun dspText(measurement: AudioMeasurement): String {
    val filters = ParametricEq.propose(measurement.bands, TargetCurve.bands(measurement.target))
    return ParametricEq.exportText(filters)
}
