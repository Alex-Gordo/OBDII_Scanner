package dev.is300h.obd.runtime

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import dev.is300h.obd.audio.AudioCompare
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.EngineAudioRoute
import dev.is300h.obd.audio.NativeEngineSound
import dev.is300h.obd.audio.EngineDemoRun
import dev.is300h.obd.audio.EngineDrive
import dev.is300h.obd.audio.EngineSoundPlayer
import dev.is300h.obd.audio.EngineSoundPolicy
import dev.is300h.obd.audio.EngineSoundSync
import dev.is300h.obd.audio.PedalScale
import dev.is300h.obd.audio.ChannelMode
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.audio.DemoMeasurement
import dev.is300h.obd.audio.HeadUnitAdvisor
import dev.is300h.obd.audio.MicCalibration
import dev.is300h.obd.audio.OctaveRta
import dev.is300h.obd.audio.ParametricEq
import dev.is300h.obd.audio.PolarityCheck
import dev.is300h.obd.audio.PolarityConfig
import dev.is300h.obd.audio.PolarityTestKind
import dev.is300h.obd.audio.RattleFinder
import dev.is300h.obd.audio.RattleMarker
import dev.is300h.obd.audio.RewExport
import dev.is300h.obd.audio.SignalGen
import dev.is300h.obd.audio.Stage2Decision
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.audio.ToneAnalysis
import dev.is300h.obd.audio.VolumeStep
import dev.is300h.obd.pid.VoltageTrend
import dev.is300h.obd.alerts.AlertEngine
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.alerts.NotificationHelper
import dev.is300h.obd.check.UsedCarCheck
import dev.is300h.obd.check.UsedCarReport
import dev.is300h.obd.connection.BluetoothTransportFactory
import dev.is300h.obd.connection.DeviceScanner
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportFactory
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.SafetyFilter
import dev.is300h.obd.explorer.ExplorerTarget
import dev.is300h.obd.explorer.PidExplorer
import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.BatteryHealthSession
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.health.HealthCertificate
import dev.is300h.obd.health.HealthReportCodec
import dev.is300h.obd.health.HealthScore
import dev.is300h.obd.logging.AndroidCsvLogger
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.report.PdfReport
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.session.DashboardPoller
import dev.is300h.obd.session.DriveSampler
import dev.is300h.obd.session.DiagnosticPoller
import dev.is300h.obd.service.ObdForegroundService
import dev.is300h.obd.session.HybridPoller
import dev.is300h.obd.session.HybridSchedule
import dev.is300h.obd.store.AndroidStore
import dev.is300h.obd.trip.TripCodec
import dev.is300h.obd.trip.TripSummary
import dev.is300h.obd.trip.TripTracker
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.forNewConnection
import dev.is300h.obd.ui.withoutLiveReadings
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.io.File
import java.util.Calendar

/**
 * Process-wide OBD session so the UI and the foreground trip service share one
 * connection. Business logic stays in :shared; this class is Android glue.
 */
class ObdRuntime(
    private val context: Context,
    private val transports: TransportFactory = BluetoothTransportFactory(context),
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val engineAudio = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "engine-sound-ctl").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val engineScope = CoroutineScope(SupervisorJob() + engineAudio)
    val store = AndroidStore(context)
    val scanner = DeviceScanner(context)
    private val logger = AndroidCsvLogger(context)
    private val notifications = NotificationHelper(context)

    private val _state = MutableStateFlow(
        ObdUiState(
            profile = VehicleProfiles.byId(store.profileId),
            autoStart = store.autoStart,
            lfaCluster = store.lfaCluster,
            lfaSport = store.lfaSport,
            engineSound = store.engineSound,
            engineVolume = store.engineVolume,
            engineParkedOnly = store.engineParkedOnly,
            engineAllowDriving = store.engineAllowDriving,
            engineGears = store.engineGears,
            engineSyncAuto = store.engineSyncAuto,
            engineSyncMs = store.engineSyncMs,
            engineIndex = resolvedEngineIndex(),
            engineName = engineNameFor(resolvedEngineIndex()),
            engineNative = NativeEngineSound.available,
            engineOutputLabel = EngineSoundPlayer.snapshotOutput(context).label,
            engineOutputBluetooth = EngineSoundPlayer.snapshotOutput(context).bluetooth,
            alertSettings = store.alertSettings(),
            fuelSettings = store.fuelSettings(),
            healthReports = store.loadHealth(),
            trips = store.loadTrips(),
            audioSessions = store.loadAudio(),
            audioCalibration = store.audioCalibration,
            audioStage = runCatching { AudioStage.valueOf(store.audioStage) }.getOrDefault(AudioStage.STAGE1_HU),
            audioTarget = AudioSystemPresets.STAGE1.defaultTarget,
        ),
    )
    val state: StateFlow<ObdUiState> = _state

    private var transport: ObdTransport? = null
    private var session: Elm327Session? = null
    private var pollJob: Job? = null
    private var trafficJob: Job? = null
    private var trip: TripTracker? = null
    private val enginePlayer = EngineSoundPlayer(context)
    private var engineDemoJob: Job? = null
    private var leadSettleJob: Job? = null
    private var lastSoundRpm = 0f
    private var lastSoundRpmAtNs = 0L
    private var lastLedRpm = 0f
    @Volatile private var engineForeground = false
    @Volatile private var engineClosed = false
    @Volatile private var engineRouteRegistered = false
    private val engineRouteCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshEngineRoute()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshEngineRoute()
    }
    private var driveRpm = 0f
    private var driveSpeed: Float? = 0f
    private var driveLoad = 0.15f
    private var engineDrive: EngineDrive? = null
    private var engineDemoDrive: EngineDrive? = null
    private val pedalScale = PedalScale()
    private var alertEngine = AlertEngine(store.alertSettings())
    val healthSession = BatteryHealthSession()
    val explorer = PidExplorer()
    private var explorerJob: Job? = null
    private var linkJob: Job? = null
    private var connectJob: Job? = null
    private var reconnectJob: Job? = null
    private val connectMutex = Mutex()
    @Volatile private var reconnectWanted = false
    private var dtcTick = 0
    private val voltageTrend = VoltageTrend()
    @Volatile private var rattleMarkRequested = false

    init {
        scope.launch {
            scanner.devices.collect { list -> _state.update { it.copy(devices = list) } }
        }
        enginePlayer.setEngine(resolvedEngineIndex())
        enginePlayer.onRoute = { route -> applyEngineRoute(route) }
        if (store.engineParkedOnly == store.engineAllowDriving) {
            store.engineParkedOnly = !store.engineAllowDriving
            _state.update {
                it.copy(
                    engineParkedOnly = store.engineParkedOnly,
                    engineAllowDriving = store.engineAllowDriving,
                )
            }
        }
        registerEngineRouteCallback()
        refreshEngineRoute()
    }

    fun setEngineForeground(foreground: Boolean) {
        engineForeground = foreground
        if (!foreground) {
            leadSettleJob?.cancel()
            leadSettleJob = null
            engineScope.launch { enginePlayer.stop() }
        } else {
            engineClosed = false
            registerEngineRouteCallback()
            syncEngineSound()
        }
    }

    fun close() {
        engineClosed = true
        engineForeground = false
        engineDemoJob?.cancel()
        leadSettleJob?.cancel()
        leadSettleJob = null
        engineScope.launch { enginePlayer.stop() }
        unregisterEngineRouteCallback()
    }

    private fun registerEngineRouteCallback() {
        if (engineRouteRegistered) return
        context.getSystemService(AudioManager::class.java)
            .registerAudioDeviceCallback(engineRouteCallback, Handler(Looper.getMainLooper()))
        engineRouteRegistered = true
    }

    private fun unregisterEngineRouteCallback() {
        if (!engineRouteRegistered) return
        runCatching {
            context.getSystemService(AudioManager::class.java)
                .unregisterAudioDeviceCallback(engineRouteCallback)
        }
        engineRouteRegistered = false
    }

    fun setProfile(id: String) {
        val profile = VehicleProfiles.byId(id)
        if (profile.id != _state.value.profile.id) cancelHealthTest()
        store.profileId = profile.id
        _state.update { it.copy(profile = profile, status = "Profile: ${profile.displayName}") }
    }

    fun setScreen(screen: AppScreen) = _state.update { it.copy(screen = screen) }

    fun startScan() {
        val error = scanner.start()
        if (error != null) {
            _state.update { it.copy(scanning = false, status = error) }
            return
        }
        _state.update { it.copy(scanning = true, status = "Scanning for BLE and Classic adapters…") }
    }

    fun stopScan() {
        scanner.stop()
        _state.update { it.copy(scanning = false) }
    }

    fun connectMock() {
        reconnectWanted = false
        cancelHealthTest()
        launchConnect(MockObdTransport(_state.value.profile), persist = false)
    }

    fun connectDevice(device: DiscoveredDevice) {
        val address = device.address ?: return
        val next = transports.create(device.kind, address, device.name)
        if (next == null) {
            _state.update { it.copy(status = "Bluetooth is not available on this phone.") }
            return
        }
        store.lastAdapterId = device.id
        store.lastAdapterKind = device.kind.name
        store.lastAdapterAddress = device.address
        store.lastAdapterName = device.name
        stopScan()
        cancelHealthTest()
        launchConnect(next, persist = true)
    }

    /**
     * Connect to the saved adapter unless a connection is up or on its way.
     *
     * The foreground service and the Bluetooth broadcast call this, often because
     * of a connection this class is already making. A second one would drop it.
     */
    fun connectIfIdle() {
        if (session != null || _state.value.connecting || connectJob?.isActive == true) return
        val next = lastAdapterTransport() ?: return
        launchConnect(next, persist = true)
    }

    /** Replace whatever connection attempt is running with this one. */
    private fun launchConnect(next: ObdTransport, persist: Boolean) {
        reconnectJob?.cancel()
        reconnectJob = null
        connectJob?.cancel()
        connectJob = scope.launch {
            // reconnectWanted stays true from an earlier session that lost its link.
            if (!connectNow(next, persist) && reconnectWanted && store.autoStart) startReconnect()
        }
    }

    private fun lastAdapterTransport(): ObdTransport? {
        val address = store.lastAdapterAddress ?: return null
        val kind = TransportKind.entries.firstOrNull { it.name == store.lastAdapterKind } ?: return null
        return transports.create(kind, address, store.lastAdapterName ?: address)
    }

    private suspend fun connectNow(next: ObdTransport, persist: Boolean): Boolean = connectMutex.withLock {
        disconnectInternal(saveTrip = true)
        voltageTrend.clear()
        dtcTick = 0
        pedalScale.reset()
        _state.update {
            it.forNewConnection().copy(connecting = true, status = "Connecting to ${next.displayName}…")
        }
        var opened: Elm327Session? = null
        try {
            val session = Elm327Session(next, scope)
            opened = session
            trafficJob = scope.launch {
                session.traffic.collect { line ->
                    val prefix = when (line.direction) {
                        Elm327Session.Direction.TX -> "> "
                        Elm327Session.Direction.RX -> "< "
                        Elm327Session.Direction.INFO -> "# "
                    }
                    _state.update { s ->
                        s.copy(terminal = (s.terminal + (prefix + line.text)).takeLast(400))
                    }
                }
            }
            session.open()
            session.initialize()
            transport = next
            this@ObdRuntime.session = session
            trip = TripTracker("trip_${now()}", _state.value.profile.id, now())
            alertEngine = AlertEngine(store.alertSettings())
            reconnectWanted = persist && store.autoStart
            watchLink(next)
            _state.update {
                it.copy(
                    connecting = false,
                    linkLost = false,
                    hadCar = true,
                    connectedName = next.displayName,
                    status = "Connected. Polling live data.",
                    screen = if (_state.value.profile.hybridSupported) AppScreen.OVERVIEW else AppScreen.DASHBOARD,
                )
            }
            startPolling()
            true
        } catch (cancelled: CancellationException) {
            trafficJob?.cancel()
            trafficJob = null
            // Without NonCancellable the transport would stay open and hold the adapter.
            withContext(NonCancellable) { runCatching { opened?.close() } }
            _state.update { it.copy(connecting = false) }
            throw cancelled
        } catch (t: Throwable) {
            trafficJob?.cancel()
            trafficJob = null
            runCatching { opened?.close() }
            transport = null
            this.session = null
            _state.update { it.copy(connecting = false, connectedName = null, status = "Connect failed: ${t.message}") }
            false
        }
    }

    fun disconnect() {
        reconnectWanted = false
        reconnectJob?.cancel()
        reconnectJob = null
        connectJob?.cancel()
        connectJob = null
        ObdForegroundService.stop(context)
        scope.launch {
            connectMutex.withLock {
                disconnectInternal(saveTrip = true)
                _state.update { it.copy(linkLost = false) }
            }
        }
    }

    private fun watchLink(next: ObdTransport) {
        linkJob?.cancel()
        linkJob = scope.launch {
            next.linkDrops.collect { handleLinkDrop(next) }
        }
    }

    private fun handleLinkDrop(dropped: ObdTransport) {
        scope.launch {
            connectMutex.withLock {
                // The user may have connected to something else while this waited.
                if (transport !== dropped) return@launch
                disconnectInternal(saveTrip = true)
                _state.update { it.copy(status = "Adapter link lost", linkLost = true) }
            }
            if (reconnectWanted && store.autoStart) startReconnect()
        }
    }

    private fun startReconnect() {
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            var waitMs = 1_000L
            while (isActive && reconnectWanted && store.autoStart && session == null) {
                _state.update { it.copy(status = "Adapter link lost. Reconnecting in ${waitMs / 1000}s…") }
                delay(waitMs)
                if (!reconnectWanted || !store.autoStart || session != null) return@launch
                val next = lastAdapterTransport() ?: return@launch
                if (connectNow(next, persist = true)) return@launch
                waitMs = (waitMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    private suspend fun disconnectInternal(saveTrip: Boolean) {
        pollJob?.cancel()
        pollJob = null
        explorerJob?.cancel()
        explorerJob = null
        trafficJob?.cancel()
        trafficJob = null
        linkJob?.cancel()
        linkJob = null
        if (saveTrip) finishTrip()
        stopUnfinishedHealthTest()
        withContext(NonCancellable) { runCatching { session?.close() } }
        session = null
        transport = null
        logger.stop()
        _state.update {
            it.withoutLiveReadings().copy(connectedName = null, logging = false, status = "Disconnected")
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            val session = session ?: return@launch
            val dash = DashboardPoller(session)
            val drive = DriveSampler(session)
            val hybridSchedule = HybridSchedule()
            val slowSchedule = HybridSchedule()
            val diag = DiagnosticPoller(session)
            while (isActive) {
                val screen = _state.value.screen
                try {
                    val followDrive = followsDrive()
                    var live = dash.poll(_state.value.live, drive.takeIf { followDrive }, followRpm = showsTach()) { sample ->
                        _state.update { it.copy(live = sample) }
                    }
                    live = diag.pollTripPids(live)
                    voltageTrend.add(now(), live.controlModuleVoltage)
                    _state.update { it.copy(live = live, voltageTrend = voltageTrend.snapshot()) }
                    val needHybrid = _state.value.profile.hybridSupported &&
                        (screen == AppScreen.OVERVIEW || screen == AppScreen.HYBRID ||
                            screen == AppScreen.HEALTH || screen == AppScreen.ALERTS ||
                            logger.isLogging || trip != null)
                    val includePowertrain = screen == AppScreen.OVERVIEW || screen == AppScreen.HYBRID
                    // The hybrid queries take the bus for a while. While the engine sound follows the
                    // car they run less often, unless a test or a log needs every reading.
                    val everyReading = logger.isLogging || healthTestRuns()
                    val everyCycle = !followDrive || everyReading
                    val reuseHybrid = needHybrid && !hybridSchedule.due(everyCycle, screen)
                    val hybrid = when {
                        reuseHybrid -> _state.value.hybrid
                        needHybrid -> {
                            val readAll = slowSchedule.due(everyReading || followDrive, screen to _state.value.profile.id)
                            val slowFrom = _state.value.hybrid.takeUnless { readAll }
                            HybridPoller(session, _state.value.profile).poll(includePowertrain, slowFrom)
                        }
                        else -> HybridSnapshot().also {
                            hybridSchedule.reset()
                            slowSchedule.reset()
                        }
                    }
                    _state.update { it.copy(hybrid = hybrid) }
                    if (healthTestRuns()) {
                        healthSession.record(now(), hybrid)
                        _state.update {
                            it.copy(
                                healthPhase = healthSession.phase,
                                healthInstruction = healthSession.instruction(),
                            )
                        }
                    }
                    trip?.add(TripTracker.sampleFrom(now(), live, hybrid, packIsNew = !reuseHybrid))
                    _state.update { it.copy(tripLive = trip?.snapshot(now(), store.fuelSettings().pricePerLiterIls)) }
                    if (logger.isLogging) {
                        logger.append(_state.value.profile.id, live, hybrid)
                    }
                    dtcTick++
                    if (dtcTick % 8 == 0) {
                        val read = diag.readDtcs(_state.value.profile)
                        _state.update {
                            it.copy(lastDtcs = read.knownCodes(it.lastDtcs), dtcsIncomplete = read.incomplete.isNotEmpty())
                        }
                    }
                    val dtcs = _state.value.lastDtcs
                    val events = alertEngine.evaluate(now(), live, hybrid, dtcs)
                    events.forEach { notifications.notifyAlert(it) }
                    if (events.isNotEmpty()) {
                        _state.update { it.copy(alerts = (events + it.alerts).take(50), status = events.first().title) }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (t: Throwable) {
                    hybridSchedule.reset()
                    slowSchedule.reset()
                    _state.update { it.withoutLiveReadings().copy(status = "Poll error: ${t.message}") }
                    // Count the gap as "no data" instead of filling it in from the next reading.
                    trip?.add(TripTracker.sampleFrom(now(), Mode01Decoder.LiveSample(), HybridSnapshot()))
                }
                val pause = if (_state.value.profile.hasCentralGateway) 400L else 250L
                when {
                    followsDrive() -> followDrive(drive, pause)
                    showsTach() -> followRpm(dash, pause)
                    else -> delay(pause)
                }
            }
        }
    }

    /** True while the simulated gears are playing and need quick speed and pedal readings. */
    private fun followsDrive(): Boolean {
        val state = _state.value
        return state.engineSound && state.engineGears && !state.engineSoundMutedMoving && engineForeground && !engineClosed
    }

    /** Spend the pause between poll cycles on speed and pedal. A gateway car gets one reading, not two. */
    private suspend fun followDrive(drive: DriveSampler, pauseMs: Long) {
        val readings = if (_state.value.profile.hasCentralGateway) 1 else 2
        repeat(readings) {
            delay(pauseMs / (readings + 1))
            val live = drive.poll(_state.value.live)
            _state.update { it.copy(live = live) }
        }
        delay(pauseMs / (readings + 1))
    }

    /** A battery test shows no tach, and needs its block voltages as often as possible. */
    private fun showsTach(): Boolean = engineForeground && !healthTestRuns()

    private fun healthTestRuns(): Boolean =
        healthSession.phase != HealthPhase.IDLE && healthSession.phase != HealthPhase.DONE

    /** One engine speed reading in the middle of the pause, so the tach keeps moving. */
    private suspend fun followRpm(dash: DashboardPoller, pauseMs: Long) {
        delay(pauseMs / 2)
        val live = dash.pollRpm(_state.value.live)
        _state.update { it.copy(live = live) }
        delay(pauseMs / 2)
    }

    fun sendTerminal(command: String) {
        scope.launchReporting(onError = { reportFailure("Terminal command failed", it) }) {
            val session = session ?: return@launchReporting
            session.sendTyped(command)
        }
    }

    private fun reportFailure(what: String, error: Throwable) =
        _state.update { it.copy(status = "$what: ${error.message}") }

    fun startLogging() {
        val file = logger.start(_state.value.profile.id)
        _state.update { it.copy(logging = true, lastLog = file, lastLogMime = "text/csv", status = "Logging to ${file.name}") }
    }

    fun stopLogging() {
        val file = logger.stop()
        _state.update { it.copy(logging = false, lastLog = file, lastLogMime = "text/csv", status = "Log saved") }
    }

    fun shareFile(file: File, mime: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareLogIntent(): Intent? = _state.value.lastLog?.let { shareFile(it, _state.value.lastLogMime) }

    fun setAutoStart(enabled: Boolean) {
        store.autoStart = enabled
        reconnectWanted = enabled && session != null && transport?.kind != TransportKind.MOCK
        if (!enabled) {
            reconnectJob?.cancel()
            reconnectJob = null
            ObdForegroundService.stop(context)
        } else if (reconnectWanted) {
            ObdForegroundService.start(context)
        }
        _state.update { it.copy(autoStart = enabled) }
    }

    fun setLfaCluster(enabled: Boolean) {
        store.lfaCluster = enabled
        _state.update { it.copy(lfaCluster = enabled) }
    }

    fun setLfaSport(enabled: Boolean) {
        store.lfaSport = enabled
        _state.update { it.copy(lfaSport = enabled) }
    }

    fun setEngineSound(enabled: Boolean) {
        store.engineSound = enabled
        _state.update { it.copy(engineSound = enabled) }
        syncEngineSound()
    }

    fun setEngineVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        store.engineVolume = clamped
        _state.update { it.copy(engineVolume = clamped) }
        syncEngineSound()
    }

    fun setEngineParkedOnly(enabled: Boolean) {
        store.engineParkedOnly = enabled
        store.engineAllowDriving = !enabled
        _state.update { it.copy(engineParkedOnly = enabled, engineAllowDriving = !enabled) }
        syncEngineSound()
    }

    fun setEngineAllowDriving(enabled: Boolean) {
        store.engineAllowDriving = enabled
        store.engineParkedOnly = !enabled
        _state.update { it.copy(engineAllowDriving = enabled, engineParkedOnly = !enabled) }
        syncEngineSound()
    }

    fun setEngineGears(enabled: Boolean) {
        store.engineGears = enabled
        _state.update { it.copy(engineGears = enabled) }
        syncEngineSound()
    }

    fun setEngineSyncAuto(enabled: Boolean) {
        store.engineSyncAuto = enabled
        _state.update { it.copy(engineSyncAuto = enabled) }
        syncEngineSound()
    }

    fun setEngineSyncMs(latencyMs: Float) {
        val clamped = latencyMs.coerceIn(0f, EngineSoundSync.MAX_LATENCY_MS)
        store.engineSyncMs = clamped
        store.engineSyncAuto = false
        _state.update { it.copy(engineSyncMs = clamped, engineSyncAuto = false) }
        syncEngineSound()
    }

    fun chooseEngineOutput(activityContext: Context) {
        EngineSoundPlayer.openOutputSwitcher(activityContext)
        refreshEngineRoute()
    }

    fun setEngineIndex(index: Int) {
        engineScope.launch {
            val names = NativeEngineSound.engineNames
            val wrapped = if (names.isEmpty()) 0 else ((index % names.size) + names.size) % names.size
            store.engineIndex = wrapped
            enginePlayer.setEngine(wrapped)
            _state.update { it.copy(engineIndex = wrapped, engineName = engineNameFor(wrapped)) }
            scope.launch { syncEngineSound() }
        }
    }

    private fun resolvedEngineIndex(): Int {
        val stored = store.engineIndex
        if (stored >= 0) return stored
        return NativeEngineSound.defaultEngine
    }

    private fun engineNameFor(index: Int): String {
        val names = NativeEngineSound.engineNames
        if (names.isEmpty()) return "Exotic V10"
        return names[index.coerceIn(0, names.lastIndex)]
    }

    /**
     * [speedKmh] decides whether the sound may play. [roadSpeedKmh] drives the
     * simulated gears and differs only in the offline demo, which counts as parked.
     */
    fun updateEngineDrive(rpm: Float, speedKmh: Float?, roadSpeedKmh: Float?, load: Float, powerKw: Float) {
        driveRpm = rpm
        driveSpeed = speedKmh
        driveLoad = load
        val pedal = _state.value.live.acceleratorPedalPct?.let { pedalScale.fraction(it.toFloat()) }
        engineDrive = roadSpeedKmh?.let { EngineDrive(it, pedal, powerKw) }
        syncEngineSound()
    }

    fun startEngineDemoRev() {
        engineDemoJob?.cancel()
        engineDemoJob = scope.launch {
            val started = System.nanoTime()
            while (isActive) {
                val t = (System.nanoTime() - started) / 1_000_000_000f
                val gears = _state.value.engineGears
                val rpm = if (gears) demoGearsRpm(t) else demoRevRpm(t)
                if (rpm == null) break
                engineDemoDrive = if (gears) EngineDrive(EngineDemoRun.speedKmh(t), EngineDemoRun.pedal(t), 0f) else null
                _state.update { it.copy(engineDemoRpm = rpm, engineDemoSpeedKmh = engineDemoDrive?.speedKmh) }
                syncEngineSound()
                // With gears the needle reads the gearbox itself on every frame.
                delay(if (gears) 48 else 16)
            }
            engineDemoDrive = null
            _state.update { it.copy(engineDemoRpm = null, engineDemoSpeedKmh = null) }
            syncEngineSound()
        }
        syncEngineSound()
    }

    /** Simulated revs as heard now. The needle reads this on every frame while the gears play. */
    fun simulatedRev() = enginePlayer.heardRev

    private fun demoGearsRpm(t: Float): Float? = when {
        t >= EngineDemoRun.SECONDS -> null
        else -> simulatedRev()?.rpm ?: 900f
    }

    private fun demoRevRpm(t: Float): Float? = when {
        t < 0.6f -> 900f
        t < 4.2f -> 900f + (t - 0.6f) / 3.6f * 5_500f
        t < 5.4f -> 6_400f
        t < 8.0f -> 6_400f - (t - 5.4f) / 2.6f * 5_200f
        t < 8.8f -> 1_200f
        else -> null
    }

    private fun syncEngineSound() {
        val state = _state.value
        val demo = state.engineDemoRpm != null
        val speed = driveSpeed
        val play = EngineSoundPolicy.shouldPlay(
            enabled = state.engineSound,
            speedKmh = speed,
            parkedOnly = state.engineParkedOnly,
            allowDriving = state.engineAllowDriving,
            demoRev = demo,
        )
        val gears = if (!state.engineGears) null else if (demo) engineDemoDrive else engineDrive
        val rpm = state.engineDemoRpm ?: driveRpm.coerceAtLeast(0f)
        val load = if (demo) 0.35f + (rpm / 8_000f) * 0.6f else driveLoad
        val now = System.nanoTime()
        val latency = EngineSoundSync.effectiveLatencyMs(
            auto = state.engineSyncAuto,
            measuredMs = state.engineLatencyMs,
            bluetooth = state.engineOutputBluetooth,
            manualMs = state.engineSyncMs,
        )
        val ledRpm = if (rpm != lastSoundRpm || lastSoundRpmAtNs == 0L) {
            val dt = if (lastSoundRpmAtNs == 0L) 0f else (now - lastSoundRpmAtNs) / 1_000_000_000f
            EngineSoundSync.leadRpm(rpm, lastSoundRpm, dt, latency).also {
                lastSoundRpm = rpm
                lastSoundRpmAtNs = now
                lastLedRpm = it
            }
        } else {
            if (now - lastSoundRpmAtNs > 400_000_000L) lastLedRpm = rpm
            lastLedRpm
        }
        // With gears on and no road speed there is nothing to simulate, so stay silent.
        val audible = play && (gears != null || !state.engineGears)
        enginePlayer.update(ledRpm, load, state.engineVolume, audible, gears, latency / 1000f)
        val wantPlay = engineForeground && !engineClosed && (state.engineSound || demo)
        val gearsPlaying = wantPlay && audible && gears != null
        if (state.engineGearsPlaying != gearsPlaying) _state.update { it.copy(engineGearsPlaying = gearsPlaying) }
        if (wantPlay && gears == null && kotlin.math.abs(ledRpm - rpm) > 1f) {
            leadSettleJob?.cancel()
            leadSettleJob = engineScope.launch {
                delay(420L)
                syncEngineSound()
            }
        } else {
            leadSettleJob?.cancel()
            leadSettleJob = null
        }
        engineScope.launch {
            if (wantPlay) enginePlayer.start() else enginePlayer.stop()
        }
        val mutedMoving = state.engineSound && !demo &&
            EngineSoundPolicy.mutedWhileMoving(state.engineParkedOnly, state.engineAllowDriving) &&
            (speed ?: 0f) > 0.5f
        if (state.engineSoundMutedMoving != mutedMoving) {
            _state.update { it.copy(engineSoundMutedMoving = mutedMoving) }
        }
    }

    private fun refreshEngineRoute() {
        if (enginePlayer.route.latencyMs > 0f || _state.value.engineSound || _state.value.engineDemoRpm != null) {
            applyEngineRoute(enginePlayer.route)
        } else {
            applyEngineRoute(EngineSoundPlayer.snapshotOutput(context))
        }
    }

    private fun applyEngineRoute(route: EngineAudioRoute) {
        val state = _state.value
        val latencyChanged = kotlin.math.abs(state.engineLatencyMs - route.latencyMs) >= 5f
        if (state.engineOutputLabel == route.label &&
            state.engineOutputBluetooth == route.bluetooth &&
            state.engineAudioPaused == route.paused &&
            state.engineAudioDucked == route.ducked &&
            !latencyChanged
        ) {
            return
        }
        _state.update {
            it.copy(
                engineOutputLabel = route.label,
                engineOutputBluetooth = route.bluetooth,
                engineLatencyMs = route.latencyMs,
                engineAudioPaused = route.paused,
                engineAudioDucked = route.ducked,
            )
        }
        if (latencyChanged) syncEngineSound()
    }

    fun saveAlerts(settings: AlertSettings) {
        store.saveAlertSettings(settings)
        // Codes that are already on screen are not new just because a threshold changed.
        alertEngine = AlertEngine(settings).apply { seedDtcs(_state.value.lastDtcs.map { it.code }) }
        _state.update { it.copy(alertSettings = settings) }
    }

    fun saveFuelPrice(price: Double) {
        store.saveFuelPrice(price)
        _state.update { it.copy(fuelSettings = store.fuelSettings()) }
    }

    fun startHealthTest() {
        healthSession.start()
        _state.update {
            it.copy(healthPhase = healthSession.phase, healthInstruction = healthSession.instruction(), screen = AppScreen.HEALTH)
        }
    }

    fun advanceHealthTest() {
        if (healthSession.phase == HealthPhase.IDLE) return
        healthSession.advance()
        _state.update { it.copy(healthPhase = healthSession.phase, healthInstruction = healthSession.instruction()) }
        if (healthSession.phase == HealthPhase.DONE) saveHealthReport()
    }

    /** A test left open would mix this car's readings with those of the next connection. */
    private fun cancelHealthTest() {
        if (healthSession.phase == HealthPhase.IDLE) return
        healthSession.cancel()
        _state.update { it.copy(healthPhase = healthSession.phase, healthInstruction = healthSession.instruction()) }
    }

    /** Without the connection there is nothing left to measure, and a later one may be another car. */
    private fun stopUnfinishedHealthTest() {
        if (healthSession.phase == HealthPhase.IDLE || healthSession.phase == HealthPhase.DONE) return
        cancelHealthTest()
        _state.update { it.copy(healthInstruction = "The connection ended, so the test stopped. Connect and start again.") }
    }

    /** Demo readings are simulated, so they are shown but never saved with real ones. */
    private val isDemo: Boolean get() = transport?.kind == TransportKind.MOCK

    private fun saveHealthReport() {
        val report = healthSession.buildReport(
            id = "health_${now()}",
            nowMs = now(),
            profileId = _state.value.profile.id,
            demo = isDemo,
        )
        if (report.score == null) {
            _state.update {
                it.copy(
                    lastHealth = report,
                    healthInstruction = HealthScore.NOT_ENOUGH_DATA,
                    status = HealthScore.NOT_ENOUGH_DATA,
                )
            }
            return
        }
        if (!report.demo) store.saveHealth(report)
        _state.update {
            it.copy(
                healthReports = store.loadHealth(),
                lastHealth = report,
                status = if (report.demo) "Demo health score ${report.score}, not saved" else "Health score ${report.score}",
            )
        }
    }

    fun compareHealth(a: BatteryHealthReport, b: BatteryHealthReport): String = HealthReportCodec.compare(a, b)

    fun exportHealthCertificate(): File? {
        val report = _state.value.lastHealth ?: _state.value.healthReports.lastOrNull() ?: return null
        val text = HealthCertificate.text(report, VehicleProfiles.byId(report.profileId).displayName, reportTime(report.timestampMs))
        if (text == null) {
            _state.update { it.copy(status = HealthScore.NOT_ENOUGH_DATA) }
            return null
        }
        val textFile = store.writeExport("health_cert_${report.id}.txt", text)
        val pdfFile = File(textFile.parentFile, textFile.nameWithoutExtension + ".pdf")
        PdfReport.write(pdfFile, "Battery test certificate", text)
        _state.update { it.copy(lastLog = pdfFile, lastLogMime = "application/pdf", status = "Health certificate saved") }
        return pdfFile
    }

    fun runUsedCarCheck() {
        scope.launchReporting(onError = { reportFailure("Used-car check failed", it) }) {
            val session = session ?: return@launchReporting
            // The user can disconnect while the check runs, so remember now whether the car is simulated.
            val demo = isDemo
            _state.update { it.copy(status = "Running used-car check…") }
            val diag = DiagnosticPoller(session)
            val readiness = diag.readReadiness()
            val dtcs = diag.readDtcs(_state.value.profile)
            val distance = diag.readDistanceSinceClear()
            val hybrid = if (_state.value.profile.hybridSupported) {
                HybridPoller(session, _state.value.profile).poll(includePowertrain = true)
            } else {
                HybridSnapshot()
            }
            val report = UsedCarCheck.build(
                nowMs = now(),
                profile = _state.value.profile,
                readiness = readiness,
                stored = dtcs.stored,
                pending = dtcs.pending,
                permanent = dtcs.permanent,
                toyota = dtcs.toyota,
                distanceKm = distance,
                hybrid = hybrid,
                incompleteDtcs = dtcs.incomplete,
                demo = demo,
            )
            val text = report.toText(reportTime(report.timestampMs))
            val textFile = store.writeExport("used_car_${now()}.txt", text)
            val pdfFile = File(textFile.parentFile, textFile.nameWithoutExtension + ".pdf")
            PdfReport.write(pdfFile, "Used-car check", text)
            _state.update {
                it.copy(
                    usedCar = report,
                    usedCarFile = pdfFile,
                    lastLog = pdfFile,
                    lastLogMime = "application/pdf",
                    status = "Used-car check saved",
                    hybrid = hybrid,
                )
            }
        }
    }

    fun startExplorer(header: String, request: String, scanTo: String?) {
        explorerJob?.cancel()
        val decision = explorer.validate(request)
        if (!decision.allowed) {
            _state.update { it.copy(explorerMessage = decision.reason ?: "Blocked", status = decision.reason ?: "Blocked") }
            return
        }
        val target = explorer.target(header)
        if (target is ExplorerTarget.Rejected) {
            _state.update { it.copy(explorerMessage = target.reason, status = target.reason) }
            return
        }
        val compact = request.replace(" ", "").uppercase()
        val requests = if (!scanTo.isNullOrBlank() && compact.length >= 4 && compact.startsWith("21")) {
            val from = compact.substring(2, 4).toIntOrNull(16)
            val to = scanTo.trim().removePrefix("0x").removePrefix("0X").toIntOrNull(16)
            if (from == null || to == null) {
                val reason = "Scan range must be hex, for example 80 and 9F."
                _state.update { it.copy(explorerMessage = reason, status = reason) }
                return
            }
            dev.is300h.obd.explorer.mode21Range(from, to)
        } else {
            listOf(compact)
        }
        explorer.clear()
        explorerJob = scope.launchReporting(
            onError = { error ->
                reportFailure("Explorer stopped", error)
                _state.update { it.copy(explorerMessage = "Explorer stopped: ${error.message}") }
            },
        ) {
            val session = session ?: return@launchReporting
            _state.update { it.copy(explorerMessage = "Polling ${requests.size} request(s) on $header", explorerRunning = true) }
            try {
                while (isActive) {
                    for (req in requests) {
                        val gate = SafetyFilter.checkExplorer(req)
                        if (!gate.allowed) {
                            _state.update { it.copy(explorerMessage = gate.reason ?: "Blocked") }
                            return@launchReporting
                        }
                        // One request at a time so dashboard, hybrid, and alert polls can run between explorer reads.
                        val raw = session.withBus {
                            when (target) {
                                is ExplorerTarget.Ecu -> session.selectEcu(target.requestHeader, target.responseHeader)
                                else -> session.restoreFunctional()
                            }
                            val reply = session.send(req, timeoutMs = 4_000)
                            session.restoreFunctional()
                            reply
                        }
                        explorer.record(now(), header, req, raw)
                        _state.update {
                            it.copy(
                                explorerSamples = explorer.recorded.takeLast(80),
                                explorerChanges = explorer.changingBytes().map { c -> "byte ${c.index}: ${c.previous} → ${c.current}" },
                            )
                        }
                    }
                    delay(300)
                }
            } finally {
                // Stop cancels this job. The adapter must still go back to all ECUs.
                withContext(NonCancellable) {
                    runCatching { session.withBus { session.restoreFunctional() } }
                }
                // Another run may have started while this one was finishing.
                if (explorerJob == null || explorerJob === coroutineContext[Job]) {
                    _state.update { it.copy(explorerRunning = false) }
                }
            }
        }
    }

    fun stopExplorer() {
        explorerJob?.cancel()
        explorerJob = null
        _state.update { it.copy(explorerRunning = false, explorerMessage = "Explorer stopped") }
    }

    fun annotateExplorer(text: String) {
        explorer.annotateLast(text)
        _state.update { it.copy(explorerSamples = explorer.recorded.takeLast(80)) }
    }

    fun exportExplorer(): File {
        val file = store.writeExport("explorer_${now()}.csv", explorer.exportCsv())
        _state.update { it.copy(lastLog = file, lastLogMime = "text/csv") }
        return file
    }

    fun exportYearlyFuel(): File {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val trips = store.loadTrips().filter {
            val cal = Calendar.getInstance().apply { timeInMillis = it.startedMs }
            cal.get(Calendar.YEAR) == year
        }
        val csv = FuelCost.yearlyCsv(trips, year, store.fuelSettings())
        val file = store.writeExport("fuel_$year.csv", csv)
        _state.update { it.copy(lastLog = file, lastLogMime = "text/csv", trips = store.loadTrips()) }
        return file
    }

    fun weeklyTrendText(): String {
        val trend = TripCodec.weeklyTrend(_state.value.trips)
        if (trend.isEmpty()) return "No trips yet."
        return trend.joinToString("\n") { (week, ev) -> "Week $week: EV distance ${"%.1f".format(ev)}%" }
    }

    fun monthFuelText(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        // From memory: the trip screen calls this on every redraw.
        val trips = _state.value.trips.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.startedMs }
            c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
        }
        val price = store.fuelSettings().pricePerLiterIls
        val liters = trips.sumOf { it.fuelLiters }
        val cost = liters * price
        val placeholder = if (store.fuelSettings().priceIsPlaceholder) " (placeholder price)" else ""
        return "This month: ${"%.2f".format(liters)} L · ₪${"%.2f".format(cost)}$placeholder"
    }

    private fun finishTrip() {
        val tracker = trip ?: return
        val summary = tracker.snapshot(now(), store.fuelSettings().pricePerLiterIls)
        if (summary.durationMs > 5_000) {
            if (!isDemo) store.saveTrip(summary)
            _state.update { it.copy(trips = store.loadTrips(), lastTrip = summary) }
        }
        trip = null
    }

    fun noteAudioStatus(message: String) {
        _state.update { it.copy(audioStatus = message) }
    }

    fun setAudioTarget(kind: TargetCurveKind) {
        _state.update { it.copy(audioTarget = kind) }
    }

    fun saveAudioCalibration(text: String) {
        store.audioCalibration = text
        _state.update { it.copy(audioCalibration = text, audioStatus = "Calibration saved. Phone mics stay relative.") }
    }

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
        if (_state.value.audioDspMode) {
            _state.update { it.copy(audioDspText = dspText(measurement)) }
        }
    }

    fun measureAudio(balance: Boolean) {
        if (_state.value.audioBusy) return
        _state.update { it.copy(audioBusy = true, audioStatus = "Playing pink noise and recording the mic…") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val engine = CabinAudioEngine(context)
                val stereo = analyzeCapture(engine.measure(ChannelMode.BOTH))
                val balanceAdvice = if (balance) {
                    val left = HeadUnitAdvisor.levelDb(engine.measure(ChannelMode.LEFT), 48_000)
                    val right = HeadUnitAdvisor.levelDb(engine.measure(ChannelMode.RIGHT), 48_000)
                    HeadUnitAdvisor.balance(left, right, null, null)
                } else {
                    null
                }
                val target = _state.value.audioTarget
                AudioMeasurement(
                    label = "live",
                    timestampMs = now(),
                    profileId = _state.value.profile.id,
                    target = target,
                    bands = stereo,
                    tone = HeadUnitAdvisor.tone(stereo, TargetCurve.bands(target)),
                    balance = balanceAdvice,
                    demo = false,
                    calibrated = MicCalibration.parse(_state.value.audioCalibration).isNotEmpty(),
                )
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { measurement ->
                        current.copy(
                            audioBusy = false,
                            audioPrevious = current.audioCurrent,
                            audioCurrent = measurement,
                            audioStatus = measureStatus(measurement),
                            audioDspText = if (current.audioDspMode) dspText(measurement) else current.audioDspText,
                        )
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, audioStatus = "Audio measure failed: ${error.message}")
                    },
                )
            }
        }
    }

    fun saveAudioSession(label: String) {
        val current = _state.value.audioCurrent ?: return
        val named = current.withLabel(label)
        store.saveAudio(named)
        _state.update {
            it.copy(audioCurrent = named, audioSessions = store.loadAudio(), audioStatus = "Saved ${named.label}")
        }
    }

    fun exportAudioSession(sessionId: String? = null): File? {
        val measurement = measurementForExport(sessionId) ?: return null
        return store.writeExport("audio-${safeName(measurement)}.csv", RewExport.csv(measurement))
    }

    fun exportAudioRew(sessionId: String? = null): File? {
        val measurement = measurementForExport(sessionId) ?: return null
        return store.writeExport("audio-${safeName(measurement)}.txt", RewExport.text(measurement))
    }

    fun selectAudioCompare(slot: Int, sessionId: String) {
        _state.update {
            if (slot == 0) it.copy(audioCompareA = sessionId) else it.copy(audioCompareB = sessionId)
        }
    }

    fun setAudioDspMode(enabled: Boolean) {
        if (enabled && _state.value.audioStage != AudioStage.STAGE3_DSP) {
            _state.update {
                it.copy(
                    audioDspMode = false,
                    audioStatus = "Stage 1 and Stage 2 stay on Bass, Mid, Treble, Balance, Fader, and ASL. DSP mode is for Stage 3.",
                )
            }
            return
        }
        val current = _state.value.audioCurrent
        _state.update {
            it.copy(
                audioDspMode = enabled,
                audioDspText = if (enabled && current != null) dspText(current) else it.audioDspText,
                audioStatus = if (enabled) {
                    "DSP mode. Parametric filters replace the 3-band head-unit advice."
                } else {
                    "Head-unit mode. Bass, Mid, and Treble advice only."
                },
            )
        }
    }

    fun setAudioStage(stage: AudioStage) {
        store.audioStage = stage.name
        val preset = AudioSystemPresets.byStage(stage)
        _state.update {
            it.copy(
                audioStage = stage,
                audioTarget = preset.defaultTarget,
                audioDspMode = if (preset.hasDsp) it.audioDspMode else false,
                audioStatus = preset.summary,
            )
        }
    }

    fun setPolarityKind(kind: PolarityTestKind) {
        _state.update {
            it.copy(polarityKind = kind, polarityA = null, polarityB = null, polarityAdvice = PolarityCheck.instruction(kind, PolarityConfig.A))
        }
    }

    fun demoPolarity() {
        val kind = _state.value.polarityKind
        val a = PolarityCheck.demoCapture(kind, PolarityConfig.A)
        val b = PolarityCheck.demoCapture(kind, PolarityConfig.B)
        val advice = PolarityCheck.recommend(a, b).summary
        _state.update { it.copy(polarityA = a, polarityB = b, polarityAdvice = advice, audioStatus = advice) }
    }

    fun measurePolarity(config: PolarityConfig, demo: Boolean) {
        if (_state.value.audioBusy) return
        val kind = _state.value.polarityKind
        _state.update { it.copy(audioBusy = true, audioStatus = PolarityCheck.instruction(kind, config)) }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                if (demo) {
                    PolarityCheck.demoCapture(kind, config)
                } else {
                    val tones = PolarityCheck.tones(kind)
                    val pcm = CabinAudioEngine(context).playAndRecord(
                        SignalGen.toneSequence(tones, 48_000),
                        recordTailSeconds = 0.55,
                    )
                    PolarityCheck.levelsFromMono(pcm, 48_000, tones).let {
                        dev.is300h.obd.audio.PolarityCapture(kind, config, it)
                    }
                }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { capture ->
                        val a = if (config == PolarityConfig.A) capture else current.polarityA
                        val b = if (config == PolarityConfig.B) capture else current.polarityB
                        val advice = if (a != null && b != null) PolarityCheck.recommend(a, b).summary else PolarityCheck.instruction(kind, PolarityConfig.B)
                        current.copy(audioBusy = false, polarityA = a, polarityB = b, polarityAdvice = advice, audioStatus = advice)
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, audioStatus = "Polarity measure failed: ${error.message}")
                    },
                )
            }
        }
    }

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

    fun markRattleHeard() {
        rattleMarkRequested = true
    }

    fun runRattleSweep(demo: Boolean) {
        if (_state.value.audioBusy) return
        rattleMarkRequested = false
        _state.update { it.copy(audioBusy = true, rattleSummary = "", audioStatus = "Slow 20–200 Hz sweep. Tap Rattle heard if you hear a buzz.") }
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val markers = mutableListOf<RattleMarker>()
                val duration = 12.0
                val chunk = 0.5
                var elapsed = 0.0
                val engine = if (demo) null else CabinAudioEngine(context)
                val audio = engine?.open(48_000)
                try {
                    while (elapsed < duration) {
                        val hz = RattleFinder.sweepHz(elapsed + chunk / 2.0, duration)
                        _state.update { it.copy(rattleHz = hz) }
                        val samples = if (demo) {
                            val n = 4096
                            DoubleArray(n) { i ->
                                val tone = 0.25 * kotlin.math.sin(2.0 * Math.PI * hz * i / 48_000.0)
                                val buzz = if (hz in 75.0..90.0) 0.2 * kotlin.math.sin(2.0 * Math.PI * 113.0 * i / 48_000.0) else 0.0
                                tone + buzz
                            }
                        } else {
                            val frames = (chunk * 48_000).toInt()
                            ToneAnalysis.pcmToDouble(audio!!.playAndRecord(SignalGen.sine(frames, 48_000, hz, amplitude = 0.25)))
                        }
                        val heard = rattleMarkRequested
                        rattleMarkRequested = false
                        RattleFinder.analyzeWindow(samples, 48_000, hz, heard)?.let { markers += it }
                        elapsed += chunk
                    }
                    RattleFinder.report(markers)
                } finally {
                    audio?.close()
                }
            }
            _state.update { current ->
                result.fold(
                    onSuccess = { report ->
                        current.copy(audioBusy = false, rattleHz = null, rattleSummary = report.summary, audioStatus = report.summary)
                    },
                    onFailure = { error ->
                        current.copy(audioBusy = false, rattleHz = null, audioStatus = "Rattle sweep failed: ${error.message}")
                    },
                )
            }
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

    private fun dspText(measurement: AudioMeasurement): String {
        val filters = ParametricEq.propose(measurement.bands, TargetCurve.bands(measurement.target))
        return ParametricEq.exportText(filters)
    }

    private fun measureStatus(measurement: AudioMeasurement): String =
        if (_state.value.audioDspMode) {
            "Measured. DSP mode: use the parametric filter proposal."
        } else {
            "Measured. Set the head unit by hand: ${measurement.tone.summary()}"
        }

    private fun safeName(measurement: AudioMeasurement): String =
        measurement.label.replace(Regex("[^A-Za-z0-9._-]+"), "_") + "-" + measurement.timestampMs

    private fun publishAudio(measurement: AudioMeasurement, status: String) {
        _state.update {
            it.copy(audioPrevious = it.audioCurrent, audioCurrent = measurement, audioStatus = status)
        }
    }

    private fun analyzeCapture(pcm: ShortArray): List<dev.is300h.obd.audio.RtaBand> {
        val bands = OctaveRta.analyzeCapture(ToneAnalysis.pcmToDouble(pcm), 48_000)
        val raw = OctaveRta.smooth(OctaveRta.normalizeMidband(bands))
        return MicCalibration.apply(raw, MicCalibration.parse(_state.value.audioCalibration))
    }
}
