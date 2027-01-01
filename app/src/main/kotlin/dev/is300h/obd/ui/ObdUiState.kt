package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.check.UsedCarReport
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.explorer.ExplorerSample
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.trip.TripSummary
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File

data class ObdUiState(
    val profile: VehicleProfile = VehicleProfiles.IS_300H_2019,
    val devices: List<DiscoveredDevice> = emptyList(),
    val scanning: Boolean = false,
    val connecting: Boolean = false,
    val connectedName: String? = null,
    /** The link dropped and is not back yet. Readings are unknown, which is not the same as demo. */
    val linkLost: Boolean = false,
    /** The app is trying to get the lost link back by itself. */
    val reconnecting: Boolean = false,
    /** The lost link is so recent that the drive may still be going on. */
    val driveMayGoOn: Boolean = false,
    /** The adapter is connected, but the car was switched off. */
    val carOff: Boolean = false,
    /** The readings come from a recorded drive. */
    val replay: Boolean = false,
    /** An adapter has connected since the app started. The demo drive then never returns. */
    val hadCar: Boolean = false,
    val status: String = "Pick a vehicle profile and an adapter.",
    val live: Mode01Decoder.LiveSample = Mode01Decoder.LiveSample(),
    val hybrid: HybridSnapshot = HybridSnapshot(),
    val terminal: List<String> = emptyList(),
    val logging: Boolean = false,
    val lastLog: File? = null,
    val lastLogMime: String = "text/csv",
    val screen: AppScreen = AppScreen.CONNECT,
    val autoStart: Boolean = false,
    val alertSettings: AlertSettings = AlertSettings(),
    val alerts: List<AlertEvent> = emptyList(),
    val lastDtcs: List<DtcDecoder.Dtc> = emptyList(),
    val dtcsIncomplete: Boolean = false,
    val checks: CarChecks = CarChecks(),
    val fuelSettings: FuelSettings = FuelSettings(),
    val healthPhase: HealthPhase = HealthPhase.IDLE,
    val healthInstruction: String = "Park safely. Start the guided test when ready.",
    val healthReports: List<BatteryHealthReport> = emptyList(),
    val lastHealth: BatteryHealthReport? = null,
    val usedCar: UsedCarReport? = null,
    val usedCarFile: File? = null,
    val trips: List<TripSummary> = emptyList(),
    val lastTrip: TripSummary? = null,
    val tripLive: TripSummary? = null,
    /** What the last backup or restore did. */
    val backupNote: String? = null,
    val explorerSamples: List<ExplorerSample> = emptyList(),
    val explorerChanges: List<String> = emptyList(),
    val explorerMessage: String = "Read-only. Modes 01/03/07/09/0A/13/21/22 only.",
    val explorerRunning: Boolean = false,
    val audioTarget: dev.is300h.obd.audio.TargetCurveKind = dev.is300h.obd.audio.TargetCurveKind.ROCK_METAL,
    val audioStage: dev.is300h.obd.audio.AudioStage = dev.is300h.obd.audio.AudioStage.STAGE1_HU,
    val audioCurrent: dev.is300h.obd.audio.AudioMeasurement? = null,
    val audioPrevious: dev.is300h.obd.audio.AudioMeasurement? = null,
    val audioSessions: List<dev.is300h.obd.audio.AudioMeasurement> = emptyList(),
    val audioStatus: String = "Independent of OBD. No car commands are sent.",
    val audioBusy: Boolean = false,
    val soundCheck: dev.is300h.obd.audio.SoundCheck = dev.is300h.obd.audio.SoundCheck(),
    val audioCalibration: String = "",
    val audioCompareA: String? = null,
    val audioCompareB: String? = null,
    val audioDspText: String = "",
    val audioDspMode: Boolean = false,
    val lfaCluster: Boolean = true,
    val lfaSport: Boolean = false,
    val keepScreenOn: Boolean = true,
    val dialInfo: InfoPage = InfoPage.TRIP,
    val engineSound: Boolean = false,
    val engineVolume: Float = 0.55f,
    val engineParkedOnly: Boolean = false,
    val engineAllowDriving: Boolean = true,
    val engineGears: Boolean = true,
    val engineDemoRpm: Float? = null,
    val engineDemoSpeedKmh: Float? = null,
    val engineGearsPlaying: Boolean = false,
    val engineSoundMutedMoving: Boolean = false,
    val engineOutputLabel: String = "Phone speaker",
    val engineOutputBluetooth: Boolean = false,
    val engineLatencyMs: Float = 0f,
    val engineSyncAuto: Boolean = true,
    val engineSyncMs: Float = 200f,
    val speakerDelay: dev.is300h.obd.audio.SpeakerDelay? = null,
    val engineAudioPaused: Boolean = false,
    val engineAudioDucked: Boolean = false,
    val engineIndex: Int = 0,
    val engineName: String = "LFA-style V10",
    val engineNative: Boolean = false,
    val polarityKind: dev.is300h.obd.audio.PolarityTestKind = dev.is300h.obd.audio.PolarityTestKind.DOOR_AB,
    val polarityA: dev.is300h.obd.audio.PolarityCapture? = null,
    val polarityB: dev.is300h.obd.audio.PolarityCapture? = null,
    val polarityAdvice: String = "",
    val volumeSteps: List<dev.is300h.obd.audio.VolumeStep> = emptyList(),
    val volumeSummary: String = dev.is300h.obd.audio.CleanVolumeFinder.CAVEAT,
    val rattleHz: Double? = null,
    val rattleSummary: String = "",
    val stage2Summary: String = "",
    val voltageTrend: dev.is300h.obd.pid.VoltageTrendSnapshot = dev.is300h.obd.pid.VoltageTrendSnapshot(emptyList(), null, null, null, null),
)
