package dev.is300h.obd.service

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.AdapterNames

/**
 * When auto-start is on and a likely OBD adapter connects, start the trip service.
 * Android may still block a background foreground-service start; open the app once
 * after reboot if auto-start does not fire.
 */
class AutoStartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != BluetoothDevice.ACTION_ACL_CONNECTED &&
            action != BluetoothDevice.ACTION_ACL_DISCONNECTED
        ) {
            return
        }
        val app = context.applicationContext as? LexusObdApp ?: return
        if (!app.runtime.store.autoStart) return
        val device = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val name = try {
            device?.name
        } catch (_: SecurityException) {
            null
        }
        val saved = app.runtime.store.lastAdapterAddress
        val match = device?.address == saved || AdapterNames.looksLikeObdAdapter(name)
        if (!match) return
        if (action == BluetoothDevice.ACTION_ACL_CONNECTED) {
            ObdForegroundService.start(context)
        } else if (!app.runtime.carTest.needsLink && !app.runtime.keepsTrip) {
            // A recording or a trip waits for the adapter to come back.
            ObdForegroundService.stop(context)
        }
    }
}
