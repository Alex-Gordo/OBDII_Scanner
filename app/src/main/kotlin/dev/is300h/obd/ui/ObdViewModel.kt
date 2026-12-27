package dev.is300h.obd.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.vehicle.VehicleProfile
import java.io.File
import kotlinx.coroutines.flow.StateFlow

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
    fun simulatedRev() = runtime.simulatedRev()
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
