package dev.is300h.obd.service

import android.content.Context
import dev.is300h.obd.LexusObdApp

/**
 * Android closes the app when a foreground service is stopped between its start request and its first command.
 * A stop in that moment waits until the service is up. Used on the main thread only.
 */
internal class ServiceStartup {
    private var starting = false
    private var stopWanted = false

    fun begin() {
        starting = true
        stopWanted = false
    }

    /** The service is up, or was refused. True when it was told to stop meanwhile. */
    fun done(): Boolean {
        starting = false
        return stopWanted.also { stopWanted = false }
    }

    /** True when the stop has to wait. */
    fun putOffStop(): Boolean {
        stopWanted = starting
        return starting
    }
}

internal val Context.startup: ServiceStartup get() = (applicationContext as LexusObdApp).serviceStartup
