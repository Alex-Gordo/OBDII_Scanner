package dev.is300h.obd.runtime

import android.Manifest
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf

/** "Test my car" with an adapter. The simulated car drives all the time and is never parked. */
internal abstract class CarTestRig {
    protected val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    protected var refuse = false
    protected var asleep = false
    protected val adapters = FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019).also { it.unreachableCar = asleep }, refuse = refuse, closeMs = 100) }
    protected val runtime = ObdRuntime(app, adapters, ::simulatedNow).also {
        app.runtime = it
        // Android refuses the foreground service without it.
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
    }
    protected val test get() = runtime.state.value.checks.carTest

    protected fun record() {
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        runtime.carTest.start()
        runFor(20_000)
        assertTrue(test.running && test.recorded > 10)
    }

    protected fun file() = test.saved.first().file.readText()
}
