package dev.is300h.obd.connection

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

internal fun scanPermissions(): List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
} else {
    listOf(Manifest.permission.ACCESS_FINE_LOCATION)
}

/** @return what to show when the app may not scan yet, or null when it may. */
internal fun missingScanPermission(context: Context): String? {
    val missing = scanPermissions().any {
        ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
    }
    if (!missing) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        "To scan, allow \"Nearby devices\" for this app in the phone's settings."
    } else {
        "To scan, allow \"Location\" for this app in the phone's settings."
    }
}
