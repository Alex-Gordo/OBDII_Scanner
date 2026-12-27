package dev.is300h.obd.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRouting
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.media.MediaRouter2
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread

data class EngineAudioRoute(
    val label: String,
    val bluetooth: Boolean,
    val latencyMs: Float,
    val paused: Boolean = false,
    val ducked: Boolean = false,
)

/**
 * One reading for the simulated gearbox. Make a new one per reading, because the
 * player compares by identity. [pedal] is 0..1, or null when the car does not report it.
 */
class EngineDrive(val speedKmh: Float, val pedal: Float?, val powerKw: Float) {
    val timeSec: Double = System.nanoTime() / 1e9
}

/**
 * Cabin engine sound. The firing-order core plays through Oboe when the native
 * library loads. The Kotlin [V10Synth] is only the fallback.
 *
 * USAGE_MEDIA / CONTENT_TYPE_MUSIC lets Android route the stream to a connected
 * A2DP head unit. The player stays in MODE_NORMAL and never opens a SCO voice
 * link, so a BLE OBD GATT connection can stay up beside A2DP.
 */
class EngineSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val sampleRate = 48_000
    private val synth = V10Synth(sampleRate)
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())

    @Volatile private var running = false
    @Volatile private var rpm = 0f
    @Volatile private var load = 0.2f
    @Volatile private var volume = 0.55f
    @Volatile private var audible = false
    @Volatile private var drive: EngineDrive? = null
    @Volatile private var leadSec = 0f

    // The gearbox belongs to the worker thread.
    private var gearbox: VirtualGearbox? = null
    private var gearboxEngine = -1
    private var seenDrive: EngineDrive? = null
    private var steppedAt = 0.0

    /** RPM of the simulated gearbox, for the Demo rev needle. */
    @Volatile var gearboxRpm = 0f
        private set
    @Volatile private var engineIndex = NativeEngineSound.defaultEngine
    @Volatile private var nativeActive = false
    @Volatile private var duck = 1f
    @Volatile private var pausedByFocus = false
    @Volatile private var duckedByFocus = false
    @Volatile var route: EngineAudioRoute = snapshotOutput(appContext)
        private set
    var onRoute: ((EngineAudioRoute) -> Unit)? = null

    private var worker: Thread? = null
    private var focusRequest: AudioFocusRequest? = null
    private var writtenFrames = 0L
    private val timestamp = AudioTimestamp()
    @Volatile private var liveTrack: AudioTrack? = null

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = publishRoute(liveTrack)
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = publishRoute(liveTrack)
    }

    private val routingListener = AudioRouting.OnRoutingChangedListener { router ->
        publishRoute(router as? AudioTrack ?: liveTrack)
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                pausedByFocus = true
                duckedByFocus = false
                duck = 0f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                pausedByFocus = false
                duckedByFocus = true
                duck = 0.25f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                pausedByFocus = false
                duckedByFocus = false
                duck = 1f
            }
        }
        publishRoute(liveTrack)
    }

    /** Follow [rpm] directly, or simulated gears when [drive] is set. */
    fun update(rpm: Float, load: Float, volume: Float, audible: Boolean, drive: EngineDrive?, leadSec: Float) {
        this.rpm = rpm
        this.load = load
        this.volume = volume
        this.audible = audible
        this.leadSec = leadSec
        this.drive = drive
    }

    fun setEngine(index: Int) {
        engineIndex = index
        if (nativeActive) NativeEngineSound.setEngine(index)
    }

    fun start() {
        synchronized(lock) {
            if (running) return
            running = true
            gearbox = null
            requestFocus()
            audioManager.registerAudioDeviceCallback(deviceCallback, main)
            publishRoute(null)
            nativeActive = NativeEngineSound.start(engineIndex)
            if (nativeActive) {
                worker = thread(name = "engine-sound-drive", isDaemon = true) { driveNative() }
            } else {
                worker = thread(name = "v10-engine-sound", isDaemon = true) { loop() }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            if (!running && worker == null) return
            running = false
            if (nativeActive) NativeEngineSound.stop()
            nativeActive = false
            worker?.interrupt()
            runCatching { liveTrack?.pause() }
            runCatching { liveTrack?.flush() }
            worker?.join(400)
            worker = null
            liveTrack = null
            runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
            abandonFocus()
            pausedByFocus = false
            duckedByFocus = false
            duck = 1f
            publishRoute(null)
        }
    }

    /** Advance the gearbox to now. Null when the sound follows the real RPM. Worker thread only. */
    private fun stepGearbox(): VirtualGearbox.Output? {
        val current = drive
        if (current == null) {
            gearbox = null
            return null
        }
        val engine = if (nativeActive) engineIndex else FALLBACK_ENGINE
        val box = gearbox?.takeIf { gearboxEngine == engine } ?: run {
            val fresh = if (nativeActive) {
                VirtualGearbox(NativeEngineSound.redlineRpm(engine), NativeEngineSound.idleRpm(engine))
            } else {
                VirtualGearbox(EngineSoundPolicy.REDLINE, V10Synth.IDLE_RPM)
            }
            gearbox = fresh
            gearboxEngine = engine
            seenDrive = null
            steppedAt = System.nanoTime() / 1e9
            fresh
        }
        if (current !== seenDrive) {
            box.drive(current.timeSec, current.speedKmh, current.pedal, current.powerKw)
            seenDrive = current
        }
        val now = System.nanoTime() / 1e9
        val dt = (now - steppedAt).toFloat().coerceIn(0.001f, 0.1f)
        steppedAt = now
        return box.step(now, dt, leadSec).also { gearboxRpm = it.rpm }
    }

    private fun pushNative() {
        val gain = if (pausedByFocus) 0f else volume * duck
        val play = audible && !pausedByFocus
        val geared = stepGearbox()
        if (geared == null) {
            NativeEngineSound.setTarget(rpm, load, gain, play, sparkCut = false, slewMs = TACH_SLEW_MS)
            return
        }
        NativeEngineSound.setTarget(geared.rpm, geared.load, gain, play, geared.sparkCut, GEARBOX_SLEW_MS)
        if (geared.gearIn) NativeEngineSound.gearIn()
    }

    private fun driveNative() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        var ticks = 0
        while (running && nativeActive) {
            pushNative()
            if (ticks++ % ROUTE_EVERY_TICKS == 0) publishRoute(null)
            try {
                Thread.sleep(DRIVE_TICK_MS)
            } catch (_: InterruptedException) {
                return
            }
        }
    }

    private fun loop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(sampleRate / 50)
        val frames = (minBuf / 2).coerceIn(256, 1_024)
        val buf = ShortArray(frames)
        var stalls = 0
        var sinceRoute = 0
        writtenFrames = 0L
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(mediaAttributes())
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (_: Throwable) {
            return
        }
        liveTrack = track
        try {
            track.addOnRoutingChangedListener(routingListener, main)
            track.play()
            publishRoute(track)
            while (running) {
                val gain = if (pausedByFocus) 0f else volume * duck
                val geared = stepGearbox()
                synth.setTarget(geared?.rpm ?: rpm, geared?.load ?: load, gain, audible && !pausedByFocus)
                synth.renderInto(buf, frames)
                var offset = 0
                while (offset < frames && running) {
                    val wrote = track.write(buf, offset, frames - offset)
                    if (wrote <= 0) {
                        stalls++
                        if (stalls > 40) return
                        break
                    }
                    stalls = 0
                    offset += wrote
                    writtenFrames += wrote
                }
                sinceRoute += frames
                if (sinceRoute >= sampleRate / 4) {
                    sinceRoute = 0
                    publishRoute(track)
                }
            }
        } finally {
            runCatching { track.removeOnRoutingChangedListener(routingListener) }
            runCatching { track.pause() }
            runCatching { track.flush() }
            track.release()
            if (liveTrack === track) liveTrack = null
        }
    }

    private fun publishRoute(track: AudioTrack?) {
        val device = track?.routedDevice ?: preferredOutput(appContext)
        val bluetooth = isBluetoothOutput(device)
        val label = outputLabel(appContext, device, bluetooth)
        val latency = when {
            nativeActive -> NativeEngineSound.latencyMs()
            track != null && running -> measureLatency(track)
            else -> 0f
        }
        val next = EngineAudioRoute(
            label = label,
            bluetooth = bluetooth,
            latencyMs = latency,
            paused = pausedByFocus,
            ducked = duckedByFocus,
        )
        route = next
        main.post { onRoute?.invoke(next) }
    }

    private fun measureLatency(track: AudioTrack): Float {
        if (track.getTimestamp(timestamp) && timestamp.framePosition >= 0L) {
            val elapsedNs = (System.nanoTime() - timestamp.nanoTime).coerceAtLeast(0L)
            val elapsedFrames = elapsedNs * sampleRate / 1_000_000_000L
            val presented = timestamp.framePosition + elapsedFrames
            val measured = EngineSoundSync.latencyMs(writtenFrames, presented, sampleRate)
            if (measured > 0f) return measured
        }
        val head = track.playbackHeadPosition.toLong() and 0xFFFF_FFFFL
        return EngineSoundSync.latencyMs(writtenFrames, head, sampleRate)
    }

    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(mediaAttributes())
            .setOnAudioFocusChangeListener(focusListener, main)
            .setWillPauseWhenDucked(false)
            .setAcceptsDelayedFocusGain(true)
            .build()
        focusRequest = request
        val result = audioManager.requestAudioFocus(request)
        if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            pausedByFocus = true
            duck = 0f
        }
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    companion object {
        private const val FALLBACK_ENGINE = -2
        private const val DRIVE_TICK_MS = 10L
        private const val ROUTE_EVERY_TICKS = 25

        /** Tach readings arrive in steps, so they are smoothed more than the gearbox, which moves every tick. */
        private const val TACH_SLEW_MS = 40f
        private const val GEARBOX_SLEW_MS = 12f

        fun snapshotOutput(context: Context): EngineAudioRoute {
            val device = preferredOutput(context)
            val bluetooth = isBluetoothOutput(device)
            return EngineAudioRoute(outputLabel(context, device, bluetooth), bluetooth, 0f)
        }

        fun openOutputSwitcher(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= 34) {
                val shown = runCatching { MediaRouter2.getInstance(context).showSystemOutputSwitcher() }.getOrDefault(false)
                if (shown) return true
            }
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { context.startActivity(intent) }.isSuccess
        }

        private fun preferredOutput(context: Context): AudioDeviceInfo? {
            val audioManager = context.getSystemService(AudioManager::class.java)
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            return devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
                ?: devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                }
                ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        }

        private fun isBluetoothOutput(device: AudioDeviceInfo?): Boolean {
            val type = device?.type ?: return false
            return type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }

        private fun outputLabel(context: Context, device: AudioDeviceInfo?, bluetooth: Boolean): String {
            val name = productName(context, device)
            return when {
                bluetooth && name.isNotEmpty() -> name
                bluetooth -> "Bluetooth audio"
                else -> "Phone speaker"
            }
        }

        private fun productName(context: Context, device: AudioDeviceInfo?): String {
            if (device == null) return ""
            if (Build.VERSION.SDK_INT >= 31 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
                PackageManager.PERMISSION_GRANTED &&
                isBluetoothOutput(device)
            ) {
                return ""
            }
            return runCatching { device.productName?.toString()?.trim().orEmpty() }.getOrDefault("")
        }

        private fun mediaAttributes(): AudioAttributes =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
    }
}
