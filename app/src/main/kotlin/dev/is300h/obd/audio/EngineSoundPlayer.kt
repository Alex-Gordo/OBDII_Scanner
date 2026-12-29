package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlin.concurrent.thread

/**
 * Cabin engine sound: the native core through Oboe, or the Kotlin [V10Synth] without it. Stays in
 * MODE_NORMAL and never opens a SCO voice link, so a BLE OBD connection can stay up beside A2DP.
 */
class EngineSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())
    private val focus = EngineAudioFocus(audioManager, main) { publishRoute() }

    @Volatile private var running = false
    @Volatile private var target = EngineTarget()
    @Volatile private var engineIndex = NativeEngineSound.defaultEngine
    @Volatile private var nativeActive = false
    @Volatile private var fallback: FallbackTrack? = null
    @Volatile var route: EngineAudioRoute = snapshotOutput(appContext)
        private set
    var onRoute: ((EngineAudioRoute) -> Unit)? = null
    private var worker: Thread? = null
    private val voice = EngineVoice(focus, { target }, { running }, ::publishRoute)

    /** Simulated revs as heard now, or null when no gears are playing. */
    val heardRev: Rev? get() = voice.gearbox.heard()

    private val deviceCallback = OutputDevices(::publishRoute)

    /** Follow [rpm] directly, or simulated gears when [drive] is set. */
    fun update(rpm: Float, load: Float, volume: Float, audible: Boolean, drive: EngineDrive?, leadSec: Float) {
        target = EngineTarget(rpm, load, volume, audible, drive, leadSec)
    }

    fun setEngine(index: Int) {
        engineIndex = index
        if (nativeActive) NativeEngineSound.setEngine(index)
    }

    fun start(): Unit = synchronized(lock) {
        if (running) return
        running = true
        focus.request()
        audioManager.registerAudioDeviceCallback(deviceCallback, main)
        publishRoute()
        // The worker keeps its own copy: stop() clears nativeActive, maybe before the worker has started.
        val native = NativeEngineSound.start(engineIndex).also { nativeActive = it }
        worker = thread(name = "engine-sound", isDaemon = true) {
            if (native) voice.driveNative { engineIndex } else playFallback()
        }
    }

    fun stop(): Unit = synchronized(lock) {
        if (!running && worker == null) return
        running = false
        if (nativeActive) NativeEngineSound.stop()
        nativeActive = false
        worker?.interrupt()
        fallback?.silence()
        worker?.join(400)
        worker = null
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
        focus.abandon()
        publishRoute()
    }

    /** Take the sound back from another app that paused it. */
    fun resume(): Unit = synchronized(lock) {
        if (!running || !focus.paused) return
        focus.request()
        publishRoute()
    }

    private fun playFallback() = keepOpen({ running }, FallbackTrack::open) { out ->
        fallback = out
        out.playWhile(main, ::publishRoute) { voice.playFallback(out) }
        fallback = null
    }

    private fun publishRoute() {
        val out = fallback
        val latency = if (nativeActive) NativeEngineSound.latencyMs() else runCatching { out?.latencyMs() }.getOrNull()
        val next = AudioOutputs.route(appContext, out?.track?.routedDevice)
            .copy(latencyMs = latency ?: 0f, paused = focus.paused, ducked = focus.ducked)
        if (next == route) return
        route = next
        main.post { onRoute?.invoke(next) }
    }

    companion object {
        fun snapshotOutput(context: Context): EngineAudioRoute = AudioOutputs.route(context)
        fun openOutputSwitcher(context: Context): Boolean = AudioOutputs.openSwitcher(context)
    }
}
