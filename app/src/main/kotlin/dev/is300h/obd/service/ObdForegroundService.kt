package dev.is300h.obd.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.NotificationHelper

/**
 * Keeps the OBD session alive while a trip is logged.
 * Android 14 foreground service type: connectedDevice.
 */
class ObdForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val runtime = (application as LexusObdApp).runtime
        val helper = NotificationHelper(this)
        val notification = helper.tripNotification("Logging trip / watching adapter")
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.TRIP_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } else {
            startForeground(NotificationHelper.TRIP_NOTIFICATION_ID, notification)
        }
        if (runtime.store.autoStart && !runtime.isConnected()) {
            runtime.reconnectLastAdapter()
        }
        return START_STICKY
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, ObdForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ObdForegroundService::class.java))
        }
    }
}
