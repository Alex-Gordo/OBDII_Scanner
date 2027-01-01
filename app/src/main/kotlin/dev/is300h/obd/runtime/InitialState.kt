package dev.is300h.obd.runtime

import android.content.Context
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.EngineSoundPlayer
import dev.is300h.obd.audio.NativeEngineSound
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.store.AndroidStore
import dev.is300h.obd.store.CarTestFiles
import dev.is300h.obd.ui.CarChecks
import dev.is300h.obd.ui.CarTestState
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.vehicle.VehicleProfiles

/** The first screen state: saved settings and history, no readings yet. */
internal fun initialUiState(context: Context, store: AndroidStore) = ObdUiState(
    autoStart = store.autoStart,
    engineNative = NativeEngineSound.available,
    engineOutputLabel = EngineSoundPlayer.snapshotOutput(context).label,
    engineOutputBluetooth = EngineSoundPlayer.snapshotOutput(context).bluetooth,
    checks = CarChecks(carTest = CarTestState(saved = CarTestFiles(context).saved())),
    audioTarget = AudioSystemPresets.STAGE1.defaultTarget,
).withSaved(store)

/** Shows everything that a backup file holds as [store] has it now. */
internal fun ObdUiState.withSaved(store: AndroidStore) = copy(
    profile = VehicleProfiles.byId(store.profileId),
    lfaCluster = store.lfaCluster,
    keepScreenOn = store.keepScreenOn,
    lfaSport = store.lfaSport,
    dialInfo = InfoPage.entries.find { it.name == store.dialInfo } ?: InfoPage.TRIP,
    engineSound = store.engineSound,
    engineVolume = store.engineVolume,
    engineParkedOnly = store.engineParkedOnly,
    engineAllowDriving = store.engineAllowDriving,
    engineGears = store.engineGears,
    engineSyncAuto = store.engineSyncAuto,
    engineSyncMs = store.engineSyncMs,
    speakerDelay = store.speakerDelay,
    engineIndex = resolvedEngineIndex(store),
    engineName = engineNameFor(resolvedEngineIndex(store)),
    alertSettings = store.alertSettings(),
    fuelSettings = store.fuelSettings(),
    checks = checks.copy(resting = store.loadResting()),
    healthReports = store.loadHealth(),
    trips = store.loadTrips(),
    audioSessions = store.loadAudio(),
    audioCalibration = store.audioCalibration,
    audioStage = runCatching { AudioStage.valueOf(store.audioStage) }.getOrDefault(AudioStage.STAGE1_HU),
)
