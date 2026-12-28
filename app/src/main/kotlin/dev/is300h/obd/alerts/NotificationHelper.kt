package dev.is300h.obd.alerts

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.is300h.obd.MainActivity
import dev.is300h.obd.R

class NotificationHelper(private val context: Context) {
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, "OBD alerts", NotificationManager.IMPORTANCE_DEFAULT),
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_TRIP, "Trip logging", NotificationManager.IMPORTANCE_LOW),
            )
        }
    }

    fun tripNotification(text: String) =
        NotificationCompat.Builder(context, CHANNEL_TRIP)
            .setSmallIcon(R.drawable.ic_stat_dial)
            .setContentTitle("Lexus Hybrid OBD")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openApp())
            .build()

    /** A [demo] alert says so first, so nobody takes it for a fault in their own car. */
    fun notifyAlert(event: AlertEvent, demo: Boolean = false) {
        val title = if (demo) "DEMO: ${event.title}" else event.title
        val message = if (demo) "Simulated by the demo adapter, not your car. ${event.message}" else event.message
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_dial)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$message\n${AlertGuide.explain(event).action}"))
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .build()
        try {
            // The title is the tag, so two new codes show as two notifications.
            NotificationManagerCompat.from(context).notify(title, event.kind.ordinal + 100, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet.
        }
    }

    private fun openApp(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ALERTS = "obd_alerts"
        const val CHANNEL_TRIP = "obd_trip"
        const val TRIP_NOTIFICATION_ID = 42
    }
}
