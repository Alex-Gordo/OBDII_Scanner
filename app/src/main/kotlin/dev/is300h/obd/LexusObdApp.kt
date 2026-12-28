package dev.is300h.obd

import android.app.Application
import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.service.ServiceStartup
import java.io.IOException

class LexusObdApp : Application() {
    lateinit var runtime: ObdRuntime
        internal set
    internal val serviceStartup = ServiceStartup()

    override fun onCreate() {
        super.onCreate()
        CodeLibrary.source = ::readCodes
        runtime = ObdRuntime(this)
    }

    /** One file of the code library. Codes from the car decide the name, so it may not exist. */
    private fun readCodes(name: String): String? = try {
        assets.open("codes/$name.txt").bufferedReader().use { it.readText() }
    } catch (_: IOException) {
        null
    }
}
