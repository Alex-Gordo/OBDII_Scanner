package dev.is300h.obd.runtime

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import dev.is300h.obd.service.ObdForegroundService

/**
 * Keeps a trip going while the screen is off or another app is open. The foreground service stops Android from
 * pausing the app, and the wake lock keeps the processor on. The lock ends by itself, so a forgotten one costs little.
 */
internal class TripKeeper(private val core: RuntimeCore) {
    private val lock: PowerManager.WakeLock by lazy {
        val power = core.context.getSystemService(Context.POWER_SERVICE) as PowerManager
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "obdii:trip").apply { setReferenceCounted(false) }
    }
    private var renewedMs: Long? = null
    private var lostMs: Long? = null

    /** The service is needed: an adapter is connected, or was a short while ago. */
    var active = false
        private set

    /** The link is lost, but only for so long that the drive may still be going on. */
    val waitsForLink: Boolean get() = lostMs?.let { SystemClock.elapsedRealtime() - it < PATIENCE_MS } == true

    /** A real adapter answers. The connection is not complete yet, so a lost link still counts as lost. */
    fun begin() {
        active = true
        ObdForegroundService.start(core.context)
        stayAwake(ROUND_MS)
    }

    fun linkBack() {
        lostMs = null
    }

    /** Call once per round of readings. */
    fun roundStarts() {
        val last = renewedMs
        if (active && (last == null || SystemClock.elapsedRealtime() - last >= RENEW_MS)) stayAwake(ROUND_MS)
    }

    /** The car went off. It may only be a stop for fuel, so its return is not missed for a while. */
    fun carWentOff() {
        if (active) stayAwake(PATIENCE_MS)
    }

    fun linkLost() {
        if (!active) return
        lostMs = SystemClock.elapsedRealtime()
        stayAwake(PATIENCE_MS)
    }

    /** Nothing is left to wait for. "Test my car" may still need the service, and ends it itself. */
    fun end(keepService: Boolean = false) {
        active = false
        lostMs = null
        renewedMs = null
        if (lock.isHeld) lock.release()
        if (!keepService) ObdForegroundService.stop(core.context)
    }

    private fun stayAwake(ms: Long) {
        renewedMs = SystemClock.elapsedRealtime()
        lock.acquire(ms)
    }

    companion object {
        /** How long a lost link or a car that is off can still belong to the same drive. */
        const val PATIENCE_MS = 15 * 60_000L

        /** Longer than any round, also with a slow adapter that times out a few times. */
        const val ROUND_MS = 2 * 60_000L
        private const val RENEW_MS = 30_000L
    }
}
