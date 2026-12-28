package dev.is300h.obd.runtime

import android.os.Looper
import android.os.SystemClock
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportFactory
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.service.ObdForegroundService
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.io.IOException
import java.util.concurrent.TimeUnit

/** A "real" adapter for the runtime: the demo car behind a link that the test can break. */
internal class FakeAdapter(
    val car: MockObdTransport = MockObdTransport(VehicleProfiles.GENERIC),
    private val connectMs: Long = 1_000,
    private val refuse: Boolean = false,
    /** The link drops when this command is sent, and every write fails from then on. */
    private val dropsAt: String? = null,
    private val closeMs: Long = 0,
) : ObdTransport by car {
    override val kind = TransportKind.BLE
    override val displayName = "Fake Veepeak"
    private val drops = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val linkDrops: Flow<Unit> = drops
    var closed = false
        private set
    val sent = mutableListOf<String>()
    /** What each command takes on top of the time of the demo car. */
    var slowMs = 0L
    private var broken = false

    override suspend fun connect() {
        delay(connectMs)
        if (refuse) throw IOException("adapter is off")
        car.connect()
    }

    override suspend fun disconnect() {
        delay(closeMs)
        closed = true
        car.disconnect()
    }

    override suspend fun write(data: ByteArray) {
        sent += data.decodeToString().trim()
        if (dropsAt != null && dropsAt in sent) {
            if (sent.last() == dropsAt) dropLink()
            throw IOException("link lost")
        }
        if (broken) throw IOException("link lost")
        delay(slowMs)
        car.write(data)
    }

    /** Out of range: writes fail at once, and the link is reported lost. */
    fun breakLink() {
        broken = true
        dropLink()
    }

    fun dropLink() {
        drops.tryEmit(Unit)
    }
}

/** Hands out [next] adapters and remembers all of them. */
internal class FakeAdapters(private val next: (attempt: Int) -> FakeAdapter = { FakeAdapter() }) : TransportFactory {
    val created = mutableListOf<FakeAdapter>()

    override fun create(kind: TransportKind, address: String, name: String): ObdTransport =
        next(created.size).also { created += it }
}

/** Let the app run for [ms] of simulated time. */
internal fun runFor(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

/** Clock for the runtime that moves with [runFor]. */
internal fun simulatedNow(): Long = 1_800_000_000_000 + SystemClock.uptimeMillis()

internal val VEEPEAK = DiscoveredDevice("ble:1", "VEEPEAK", TransportKind.BLE, "00:11:22:33:44:55")

/** A runtime the foreground service also uses, with auto-start on. */
internal fun LexusObdApp.startRuntime(adapters: FakeAdapters): ObdRuntime =
    ObdRuntime(this, adapters).also {
        runtime = it
        it.setAutoStart(true)
    }

internal fun startService() {
    Robolectric.buildService(ObdForegroundService::class.java).create().startCommand(0, 1)
}
