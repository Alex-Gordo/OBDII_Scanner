package dev.is300h.obd.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.NotificationHelper

/**
 * Keeps the OBD session alive while a trip is logged.
 * Android 14 foreground service type: connectedDevice.
 *
 * START_NOT_STICKY: a restart with no live adapter would show a trip
 * notification and poll nothing. ACL connect starts the service again when
 * auto-start is on.
 */
class ObdForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val runtime = (application as LexusObdApp).runtime
        val helper = NotificationHelper(this)
        val notification = helper.tripNotification("Logging trip / watching adapter")
        try {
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
        } catch (_: SecurityException) {
            stopSelf()
            return START_NOT_STICKY
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= 31 && e is ForegroundServiceStartNotAllowedException) {
                stopSelf()
                return START_NOT_STICKY
            }
            throw e
        }
        if (runtime.store.autoStart) runtime.connectIfIdle()
        return START_NOT_STICKY
    }

    companion object {
        fun start(context: Context): Boolean {
            // Without this permission startForeground() is refused, and Android
            // closes an app whose started service never reaches the foreground.
            if (Build.VERSION.SDK_INT >= 31 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val intent = Intent(context, ObdForegroundService::class.java)
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: SecurityException) {
                false
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= 31 && e is ForegroundServiceStartNotAllowedException) {
                    false
                } else {
                    throw e
                }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ObdForegroundService::class.java))
        }
    }
}
