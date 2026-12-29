package dev.is300h.obd.ui

import dev.is300h.obd.audio.EngineSoundPolicy
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.SoundStatus

/** What the sound button on the dial says. A sound that is on but silent always has a reason here. */
internal fun soundStatus(state: ObdUiState, reading: ClusterReading): SoundStatus = when {
    !state.engineSound -> SoundStatus.OFF
    state.engineAudioPaused -> SoundStatus.PAUSED
    state.engineVolume <= 0f -> SoundStatus.NO_VOLUME
    state.engineSoundMutedMoving -> SoundStatus.MOVING
    state.engineGears -> if (state.engineGearsPlaying) SoundStatus.ON else SoundStatus.NO_DATA
    !reading.rpmKnown -> SoundStatus.NO_DATA
    reading.rpm < EngineSoundPolicy.EV_RPM -> SoundStatus.ENGINE_OFF
    else -> SoundStatus.ON
}
