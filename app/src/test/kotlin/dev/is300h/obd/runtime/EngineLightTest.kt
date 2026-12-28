package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.ui.liveReading
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The car suspects a fault but keeps its light off. The lamp must believe the car, also without an answer. */
@RunWith(RobolectricTestRunner::class)
class EngineLightTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val car = MockObdTransport(VehicleProfiles.GENERIC).apply { suspectedCodes = listOf(0x0171) }
    private val adapter = FakeAdapter(car)
    private val runtime = ObdRuntime(app, FakeAdapters { adapter }, ::simulatedNow)

    private fun lamp() = liveReading(runtime.state.value, "").warnCheckEngine

    private fun connect() {
        runtime.connectDevice(VEEPEAK)
        runFor(30_000)
        assertEquals(false, runtime.state.value.checks.lightOn)
        assertTrue("the code is listed", runtime.state.value.alerts.isNotEmpty())
        assertFalse(lamp())
    }

    @Test
    fun aDroppedLinkDoesNotLightTheLamp() {
        connect()
        adapter.dropLink()
        runFor(500)
        assertEquals(null, runtime.state.value.connectedName)
        assertFalse(lamp())
    }

    @Test
    fun aMissedAnswerDoesNotLightTheLamp() {
        connect()
        val asked = adapter.sent.count { it == "0101" }
        car.silentPids = setOf(0x01)
        runFor(30_000)
        assertTrue(adapter.sent.count { it == "0101" } > asked)
        assertFalse(lamp())
    }
}
