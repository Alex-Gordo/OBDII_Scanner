package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The 12 V battery is measured when an adapter connects, before the car wakes up. */
@RunWith(RobolectricTestRunner::class)
class RestingVoltageControlTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private fun connect(vararg volts: String): ObdRuntime {
        val runtime = ObdRuntime(app, FakeAdapters { attempt ->
            FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019).apply { restingVoltage = volts[attempt] })
        }, ::simulatedNow)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertNotNull(runtime.state.value.connectedName)
        return runtime
    }

    private fun ObdRuntime.weakAlerts() = state.value.alerts.count { it.kind == AlertKind.TWELVE_VOLT_REST }

    @Test
    fun aLowBatteryIsSavedAndReported() {
        val runtime = connect("11.9V")
        assertEquals(listOf(11.9), runtime.store.loadResting().map { it.volts })
        assertEquals(1, runtime.weakAlerts())
        assertEquals(runtime.store.loadResting(), ObdRuntime(app).state.value.checks.resting)
    }

    @Test
    fun aChargingCarIsNotARestingBattery() {
        val runtime = connect("14.3V")
        assertEquals(14.3, runtime.state.value.checks.plugVoltage!!.volts, 0.0)
        assertTrue(runtime.store.loadResting().isEmpty())
        assertEquals(0, runtime.weakAlerts())
    }

    @Test
    fun anAdapterThatCannotMeasureStillConnects() {
        val runtime = connect("?")
        assertNull(runtime.state.value.checks.plugVoltage)
        assertNotNull(runtime.state.value.live.rpm)
    }

    @Test
    fun onlyABatteryThatStoodForAnHourCounts() {
        val runtime = connect("12.6V", "12.9V", "12.5V")
        runFor(10_000)
        runtime.disconnect()
        runFor(60_000)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertFalse(runtime.state.value.checks.rested)
        assertEquals(1, runtime.store.loadResting().size)
        runtime.disconnect()
        runFor(61 * 60_000)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertTrue(runtime.state.value.checks.rested)
        assertEquals(listOf(12.6, 12.5), runtime.store.loadResting().map { it.volts })
    }
}
