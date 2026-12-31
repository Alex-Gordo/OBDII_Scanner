package dev.is300h.obd.runtime

import android.content.Context
import dev.is300h.obd.connection.BluetoothTransportFactory
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.TransportFactory
import dev.is300h.obd.store.AndroidStore
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-wide OBD session so the UI and the foreground trip service share one
 * connection. Business logic stays in :shared; this package is Android glue, one
 * class per part of the app.
 */
class ObdRuntime(
    context: Context,
    transports: TransportFactory = BluetoothTransportFactory(context),
    now: () -> Long = System::currentTimeMillis,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val store = AndroidStore(context).apply { runCatching { recoverTrip() } }

    private val _state = MutableStateFlow(initialUiState(context, store))
    val state: StateFlow<ObdUiState> = _state

    private val core = RuntimeCore(context, scope, _state, store, now)
    internal val engine = EngineSoundControl(core)
    internal val engineSettings = EngineSoundSettings(core, engine)
    internal val engineDemo = EngineDemoRev(core, engine)
    internal val cabin = CabinAudioControl(core)
    internal val cabinExports = CabinExports(core)
    internal val cabinMeasure = CabinMeasureControl(core)
    internal val cabinAdvice = CabinAdviceControl(core)
    internal val speakerCheck = SpeakerCheckControl(core)
    internal val cleanVolume = CleanVolumeControl(core)
    internal val rattle = RattleControl(core)
    internal val health = HealthTestControl(core)
    internal val reports = ReportControl(core)
    internal val faults = FaultControl(core)
    internal val selfTests = SelfTestControl(core)
    internal val carTest = CarTestControl(core)
    internal val tripReports = TripReports(core)
    internal val alerts = AlertControl(core)
    internal val log = SessionLog(core)
    internal val scan = ScanControl(core)
    internal val display = DisplaySettings(core)
    internal val backup = BackupControl(core, engineSettings, cabin)
    internal val terminal = TerminalControl(core)
    internal val explorer = ExplorerControl(core)
    private val parts = PollParts(engine, health, TripControl(core), alerts, log, faults, selfTests, carTest, reports, RestingVoltageControl(core, alerts))
    private val connection = ConnectionControl(core, Connector(core, parts, terminal, explorer), transports)

    internal val replay = ReplayControl(core) {
        // A test that began meanwhile records the real car.
        if (!carTest.runs) {
            health.cancel()
            connection.play(it)
        }
    }

    fun setEngineForeground(foreground: Boolean) = engine.setForeground(foreground)

    fun close() {
        engineDemo.stop()
        engine.close()
    }

    fun setProfile(id: String) {
        val profile = VehicleProfiles.byId(id)
        if (profile.id != _state.value.profile.id) health.cancel()
        store.profileId = profile.id
        _state.update { it.copy(profile = profile, status = "Profile: ${profile.displayName}") }
    }

    fun setScreen(screen: AppScreen) = _state.update { it.copy(screen = screen) }

    fun connectMock() {
        replay.cancel()
        health.cancel()
        connection.connectMock()
    }

    fun connectDevice(device: DiscoveredDevice) {
        val address = device.address ?: return
        replay.cancel()
        val possible = connection.connectDevice(device, address) {
            scan.stopScan()
            health.cancel()
        }
        if (!possible) {
            _state.update { it.copy(status = "Bluetooth is not available on this phone.") }
        }
    }

    /** Connect to the saved adapter unless a connection is up or on its way. */
    fun connectIfIdle() = connection.connectIfIdle()

    fun disconnect() {
        replay.cancel()
        connection.disconnect()
    }

    /** A trip is being recorded, or its link is only just lost. */
    val keepsTrip: Boolean get() = core.keeper.active

    fun setAutoStart(enabled: Boolean) = connection.reconnect.setAutoStart(enabled)
}
