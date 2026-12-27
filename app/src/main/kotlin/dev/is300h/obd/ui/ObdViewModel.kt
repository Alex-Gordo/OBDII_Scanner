package dev.is300h.obd.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.check.UsedCarReport
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.explorer.ExplorerSample
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.trip.TripSummary
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class ObdUiState(
    val profile: VehicleProfile = VehicleProfiles.IS_300H_2019,
    val devices: List<DiscoveredDevice> = emptyList(),
    val scanning: Boolean = false,
    val connecting: Boolean = false,
    val connectedName: String? = null,
    /** The link dropped and is not back yet. Readings are unknown, which is not the same as demo. */
    val linkLost: Boolean = false,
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
    val explorerSamples: List<ExplorerSample> = emptyList(),
    val explorerChanges: List<String> = emptyList(),
    val explorerMessage: String = "Read-only. Modes 01/03/07/09/0A/21/22 only.",
    val explorerRunning: Boolean = false,
    val audioTarget: dev.is300h.obd.audio.TargetCurveKind = dev.is300h.obd.audio.TargetCurveKind.ROCK_METAL,
    val audioStage: dev.is300h.obd.audio.AudioStage = dev.is300h.obd.audio.AudioStage.STAGE1_HU,
    val audioCurrent: dev.is300h.obd.audio.AudioMeasurement? = null,
    val audioPrevious: dev.is300h.obd.audio.AudioMeasurement? = null,
    val audioSessions: List<dev.is300h.obd.audio.AudioMeasurement> = emptyList(),
    val audioStatus: String = "Independent of OBD. No car commands are sent.",
    val audioBusy: Boolean = false,
    val audioCalibration: String = "",
    val audioCompareA: String? = null,
    val audioCompareB: String? = null,
    val audioDspText: String = "",
    val audioDspMode: Boolean = false,
    val lfaCluster: Boolean = true,
    val lfaSport: Boolean = false,
    val engineSound: Boolean = false,
    val engineVolume: Float = 0.55f,
    val engineParkedOnly: Boolean = true,
    val engineAllowDriving: Boolean = false,
    val engineGears: Boolean = true,
    val engineDemoRpm: Float? = null,
    val engineSoundMutedMoving: Boolean = false,
    val engineOutputLabel: String = "Phone speaker",
    val engineOutputBluetooth: Boolean = false,
    val engineLatencyMs: Float = 0f,
    val engineSyncAuto: Boolean = true,
    val engineSyncMs: Float = 200f,
    val engineAudioPaused: Boolean = false,
    val engineAudioDucked: Boolean = false,
    val engineIndex: Int = 0,
    val engineName: String = "Exotic V10",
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
) {
    /** Drop readings that are only true while the adapter is answering. */
    fun withoutLiveReadings(): ObdUiState = copy(
        live = Mode01Decoder.LiveSample(),
        hybrid = HybridSnapshot(),
    )

    /** Start a connection clean, so demo or previous-car data cannot carry over. */
    fun forNewConnection(): ObdUiState = withoutLiveReadings().copy(
        lastHealth = lastHealth?.takeUnless { it.demo },
        usedCar = usedCar?.takeUnless { it.demo },
        lastDtcs = emptyList(),
        dtcsIncomplete = false,
        alerts = emptyList(),
        tripLive = null,
        voltageTrend = dev.is300h.obd.pid.VoltageTrendSnapshot(emptyList(), null, null, null, null),
    )
}

enum class AppScreen {
    CONNECT, DASHBOARD, OVERVIEW, HYBRID, TRIP, MORE,
    TERMINAL, LOG, HEALTH, USEDCAR, EXPLORER, ALERTS, SETTINGS, AUDIO,
}

class ObdViewModel(application: Application) : AndroidViewModel(application) {
    private val runtime: ObdRuntime = (application as LexusObdApp).runtime
    val state: StateFlow<ObdUiState> = runtime.state

    fun setProfile(profile: VehicleProfile) = runtime.setProfile(profile.id)
    fun setScreen(screen: AppScreen) = runtime.setScreen(screen)
    fun startScan() = runtime.startScan()
    fun stopScan() = runtime.stopScan()
    fun connectMock() = runtime.connectMock()
    fun connectDevice(device: DiscoveredDevice) = runtime.connectDevice(device)
    fun disconnect() = runtime.disconnect()
    fun sendTerminal(command: String) = runtime.sendTerminal(command)
    fun startLogging() = runtime.startLogging()
    fun stopLogging() = runtime.stopLogging()
    fun shareLogIntent() = runtime.shareLogIntent()
    fun shareFile(file: File, mime: String) = runtime.shareFile(file, mime)
    fun setAutoStart(enabled: Boolean) = runtime.setAutoStart(enabled)
    fun setLfaCluster(enabled: Boolean) = runtime.setLfaCluster(enabled)
    fun setLfaSport(enabled: Boolean) = runtime.setLfaSport(enabled)

    var lfaStartupPlayed: Boolean = false
        private set

    fun markLfaStartupPlayed() {
        lfaStartupPlayed = true
    }

    fun setEngineSound(enabled: Boolean) = runtime.setEngineSound(enabled)
    fun setEngineForeground(foreground: Boolean) = runtime.setEngineForeground(foreground)
    fun setEngineVolume(volume: Float) = runtime.setEngineVolume(volume)
    fun setEngineParkedOnly(enabled: Boolean) = runtime.setEngineParkedOnly(enabled)
    fun setEngineAllowDriving(enabled: Boolean) = runtime.setEngineAllowDriving(enabled)
    fun setEngineGears(enabled: Boolean) = runtime.setEngineGears(enabled)
    fun setEngineSyncAuto(enabled: Boolean) = runtime.setEngineSyncAuto(enabled)
    fun setEngineSyncMs(latencyMs: Float) = runtime.setEngineSyncMs(latencyMs)
    fun chooseEngineOutput(context: android.content.Context) = runtime.chooseEngineOutput(context)
    fun setEngineIndex(index: Int) = runtime.setEngineIndex(index)
    fun startEngineDemoRev() = runtime.startEngineDemoRev()
    fun updateEngineDrive(rpm: Float, speedKmh: Float?, roadSpeedKmh: Float?, load: Float, powerKw: Float) =
        runtime.updateEngineDrive(rpm, speedKmh, roadSpeedKmh, load, powerKw)
    fun saveAlerts(settings: AlertSettings) = runtime.saveAlerts(settings)
    fun saveFuelPrice(price: Double) = runtime.saveFuelPrice(price)
    fun startHealthTest() = runtime.startHealthTest()
    fun advanceHealthTest() = runtime.advanceHealthTest()
    fun compareHealth(a: BatteryHealthReport, b: BatteryHealthReport) = runtime.compareHealth(a, b)
    fun runUsedCarCheck() = runtime.runUsedCarCheck()
    fun startExplorer(header: String, request: String, scanTo: String?) = runtime.startExplorer(header, request, scanTo)
    fun stopExplorer() = runtime.stopExplorer()
    fun annotateExplorer(text: String) = runtime.annotateExplorer(text)
    fun exportExplorer() = runtime.exportExplorer()
    fun exportYearlyFuel() = runtime.exportYearlyFuel()
    fun weeklyTrendText() = runtime.weeklyTrendText()
    fun monthFuelText() = runtime.monthFuelText()
    fun exportHealthCertificate() = runtime.exportHealthCertificate()
    fun setAudioTarget(kind: dev.is300h.obd.audio.TargetCurveKind) = runtime.setAudioTarget(kind)
    fun runAudioDemo() = runtime.runAudioDemo()
    fun measureAudio(balance: Boolean) = runtime.measureAudio(balance)
    fun saveAudioSession(label: String) = runtime.saveAudioSession(label)
    fun saveAudioCalibration(text: String) = runtime.saveAudioCalibration(text)
    fun noteAudioStatus(message: String) = runtime.noteAudioStatus(message)
    fun exportAudioSession(sessionId: String? = null): File? = runtime.exportAudioSession(sessionId)
    fun selectAudioCompare(slot: Int, sessionId: String) = runtime.selectAudioCompare(slot, sessionId)
    fun proposeAudioDsp(sessionId: String? = null): File? = runtime.proposeAudioDsp(sessionId)
    fun exportAudioRew(sessionId: String? = null): File? = runtime.exportAudioRew(sessionId)
    fun setAudioDspMode(enabled: Boolean) = runtime.setAudioDspMode(enabled)
    fun setAudioStage(stage: dev.is300h.obd.audio.AudioStage) = runtime.setAudioStage(stage)
    fun setPolarityKind(kind: dev.is300h.obd.audio.PolarityTestKind) = runtime.setPolarityKind(kind)
    fun measurePolarity(config: dev.is300h.obd.audio.PolarityConfig, demo: Boolean) = runtime.measurePolarity(config, demo)
    fun demoPolarity() = runtime.demoPolarity()
    fun addVolumeStep(huVolume: Int, demo: Boolean) = runtime.addVolumeStep(huVolume, demo)
    fun clearVolumeSteps() = runtime.clearVolumeSteps()
    fun runRattleSweep(demo: Boolean) = runtime.runRattleSweep(demo)
    fun markRattleHeard() = runtime.markRattleHeard()
    fun evaluateStage2() = runtime.evaluateStage2()

    override fun onCleared() {
        runtime.close()
        super.onCleared()
    }
}
