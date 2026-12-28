package dev.is300h.obd.runtime

import android.content.Context
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import dev.is300h.obd.alerts.NotificationHelper
import dev.is300h.obd.service.ObdForegroundService

/** Keeps a recording going while the screen is off or another app is open. */
internal class StayAwake(private val core: RuntimeCore) {
    private var lock: PowerManager.WakeLock? = null

    fun start(longestMs: Long) {
        val power = core.context.getSystemService(Context.POWER_SERVICE) as PowerManager
        lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "obdii:car-test").apply { acquire(longestMs) }
        ObdForegroundService.start(core.context)
    }

    fun stop() {
        val held = lock ?: return
        lock = null
        if (held.isHeld) held.release()
        // Auto-start keeps the service for the trip log, so only its words change.
        if (core.store.autoStart) renewNotification() else ObdForegroundService.stop(core.context)
    }

    private fun renewNotification() {
        val notification = NotificationHelper(core.context).tripNotification(recording = false)
        try {
            NotificationManagerCompat.from(core.context).notify(NotificationHelper.TRIP_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notifications are not allowed, so there is none to change.
        }
    }
}
