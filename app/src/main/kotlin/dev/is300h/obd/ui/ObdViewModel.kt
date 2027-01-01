package dev.is300h.obd.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthReportCodec
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.vehicle.VehicleProfile
import java.io.File
import kotlinx.coroutines.flow.StateFlow

class ObdViewModel(application: Application) : AndroidViewModel(application) {
    private val runtime: ObdRuntime = (application as LexusObdApp).runtime
    val state: StateFlow<ObdUiState> = runtime.state
    internal val faults = runtime.faults
    internal val selfTests = runtime.selfTests
    internal val carTest = runtime.carTest
    internal val replay = runtime.replay
    internal val backup = runtime.backup

    fun setProfile(profile: VehicleProfile) = runtime.setProfile(profile.id)
    fun setScreen(screen: AppScreen) = runtime.setScreen(screen)
    fun startScan() = runtime.scan.startScan()
    fun stopScan() = runtime.scan.stopScan()
    fun connectMock() = runtime.connectMock()
    fun connectDevice(device: DiscoveredDevice) = runtime.connectDevice(device)
    fun disconnect() = runtime.disconnect()
    fun sendTerminal(command: String) = runtime.terminal.send(command)
    fun startLogging() = runtime.log.startLogging()
    fun stopLogging() = runtime.log.stopLogging()
    fun shareLogIntent() = runtime.log.shareLogIntent()
    fun shareFile(file: File, mime: String) = runtime.log.shareFile(file, mime)
    fun setAutoStart(enabled: Boolean) = runtime.setAutoStart(enabled)
    fun setLfaCluster(enabled: Boolean) = runtime.display.setLfaCluster(enabled)
    fun setDialInfo(page: InfoPage) = runtime.display.setDialInfo(page)
    fun setKeepScreenOn(enabled: Boolean) = runtime.display.setKeepScreenOn(enabled)
    fun setLfaSport(enabled: Boolean) = runtime.display.setLfaSport(enabled)

    var lfaStartupPlayed: Boolean = false
        private set

    fun markLfaStartupPlayed() {
        lfaStartupPlayed = true
    }

    fun setEngineSound(enabled: Boolean) = runtime.engineSettings.setEngineSound(enabled)
    fun setEngineForeground(foreground: Boolean) = runtime.setEngineForeground(foreground)
    fun setEngineVolume(volume: Float) = runtime.engineSettings.setEngineVolume(volume)
    fun setEngineParkedOnly(enabled: Boolean) = runtime.engineSettings.setEngineParkedOnly(enabled)
    fun setEngineAllowDriving(enabled: Boolean) = runtime.engineSettings.setEngineAllowDriving(enabled)
    fun setEngineGears(enabled: Boolean) = runtime.engineSettings.setEngineGears(enabled)
    fun setEngineSyncAuto(enabled: Boolean) = runtime.engineSettings.setEngineSyncAuto(enabled)
    fun setEngineSyncMs(latencyMs: Float) = runtime.engineSettings.setEngineSyncMs(latencyMs)
    fun chooseEngineOutput(context: android.content.Context) = runtime.engine.routes.chooseOutput(context)
    fun setEngineIndex(index: Int) = runtime.engineSettings.setIndex(index)
    fun startEngineDemoRev() = runtime.engineDemo.start()

    /** Simulated revs as heard now. The needle reads this on every frame while the gears play. */
    fun simulatedRev() = runtime.engine.output.player.heardRev
    fun updateEngineDrive(rpm: Float, speedKmh: Float?, roadSpeedKmh: Float?, load: Float, powerKw: Float) =
        runtime.engine.updateDrive(rpm, speedKmh, roadSpeedKmh, load, powerKw)
    fun saveAlerts(settings: AlertSettings) = runtime.alerts.save(settings)
    fun saveFuelPrice(price: Double) = runtime.display.saveFuelPrice(price)
    fun startHealthTest() = runtime.health.start()
    fun advanceHealthTest() = runtime.health.advance()
    fun compareHealth(a: BatteryHealthReport, b: BatteryHealthReport) = HealthReportCodec.compare(a, b)
    fun runUsedCarCheck() = runtime.reports.runUsedCarCheck()
    fun startExplorer(header: String, request: String, scanTo: String?) = runtime.explorer.start(header, request, scanTo)
    fun stopExplorer() = runtime.explorer.stop()
    fun annotateExplorer(text: String) = runtime.explorer.annotate(text)
    fun exportExplorer() = runtime.explorer.export()
    fun exportYearlyFuel() = runtime.tripReports.exportYearlyFuel()
    fun weeklyTrendText() = runtime.tripReports.weeklyTrendText()
    fun monthFuelText() = runtime.tripReports.monthFuelText()
    fun exportHealthCertificate() = runtime.reports.exportHealthCertificate()
    fun setAudioTarget(kind: dev.is300h.obd.audio.TargetCurveKind) = runtime.cabin.setAudioTarget(kind)
    fun runAudioDemo() = runtime.cabinAdvice.runAudioDemo()
    fun startSoundCheck() = runtime.soundCheck.start()
    fun stopSoundCheck() = runtime.soundCheck.stop()
    fun setSoundCheckPositions(count: Int) = runtime.soundCheck.setPositions(count)
    fun saveAudioSession(label: String) = runtime.cabin.saveAudioSession(label)
    fun saveAudioCalibration(text: String) = runtime.cabin.saveAudioCalibration(text)
    fun noteAudioStatus(message: String) = runtime.cabin.noteAudioStatus(message)
    fun exportAudioSession(sessionId: String? = null): File? = runtime.cabinExports.exportAudioSession(sessionId)
    fun selectAudioCompare(slot: Int, sessionId: String) = runtime.cabin.selectAudioCompare(slot, sessionId)
    fun proposeAudioDsp(sessionId: String? = null): File? = runtime.cabinExports.proposeAudioDsp(sessionId)
    fun exportAudioRew(sessionId: String? = null): File? = runtime.cabinExports.exportAudioRew(sessionId)
    fun setAudioDspMode(enabled: Boolean) = runtime.cabin.setAudioDspMode(enabled)
    fun setAudioStage(stage: dev.is300h.obd.audio.AudioStage) = runtime.cabin.setAudioStage(stage)
    fun setPolarityKind(kind: dev.is300h.obd.audio.PolarityTestKind) = runtime.speakerCheck.setPolarityKind(kind)
    fun measurePolarity(config: dev.is300h.obd.audio.PolarityConfig, demo: Boolean) = runtime.speakerCheck.measurePolarity(config, demo)
    fun demoPolarity() = runtime.speakerCheck.demoPolarity()
    fun addVolumeStep(huVolume: Int, demo: Boolean) = runtime.cleanVolume.addVolumeStep(huVolume, demo)
    fun clearVolumeSteps() = runtime.cleanVolume.clearVolumeSteps()
    fun runRattleSweep(demo: Boolean) = runtime.rattle.runRattleSweep(demo)
    fun markRattleHeard() = runtime.rattle.markRattleHeard()
    fun evaluateStage2() = runtime.cabinAdvice.evaluateStage2()

    override fun onCleared() {
        runtime.close()
        super.onCleared()
    }
}
