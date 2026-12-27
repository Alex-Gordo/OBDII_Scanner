package dev.is300h.obd

import android.app.Application
import dev.is300h.obd.runtime.ObdRuntime

class LexusObdApp : Application() {
    lateinit var runtime: ObdRuntime
        internal set

    override fun onCreate() {
        super.onCreate()
        runtime = ObdRuntime(this)
    }
}
