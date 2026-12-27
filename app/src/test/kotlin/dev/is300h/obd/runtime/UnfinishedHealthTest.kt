package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A battery test belongs to one connection and ends with it. */
@RunWith(RobolectricTestRunner::class)
class UnfinishedHealthTest {
    private val adapters = FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019)) }
    private val runtime =
        ObdRuntime(ApplicationProvider.getApplicationContext<LexusObdApp>(), adapters, ::simulatedNow)

    /** Everything recorded except the last press of "Next phase". */
    private fun runToTheLastPhase() {
        runFor(10_000)
        runtime.startHealthTest()
        repeat(2) {
            runFor(8_000)
            runtime.advanceHealthTest()
        }
        runFor(8_000)
        assertEquals(HealthPhase.REST_AFTER, runtime.state.value.healthPhase)
    }

    private fun assertStoppedAndNotSaved() {
        runFor(1_000)
        runtime.advanceHealthTest()
        val state = runtime.state.value
        assertEquals(HealthPhase.IDLE, state.healthPhase)
        assertTrue(state.healthInstruction.startsWith("The connection ended"))
        assertNull(state.lastHealth)
        assertTrue(runtime.store.loadHealth().isEmpty())
    }

    @Test
    fun disconnectingTheDemoStopsItsTest() {
        runtime.connectMock()
        runToTheLastPhase()
        runtime.disconnect()
        assertStoppedAndNotSaved()
    }

    @Test
    fun aLostLinkStopsARealTest() {
        runtime.connectDevice(VEEPEAK)
        runToTheLastPhase()
        adapters.created.single().dropLink()
        assertStoppedAndNotSaved()
    }

    @Test
    fun aDemoTestDoesNotContinueOnARealCar() {
        runtime.connectMock()
        runToTheLastPhase()
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertEquals(HealthPhase.IDLE, runtime.state.value.healthPhase)
        assertNull(runtime.state.value.lastHealth)
    }
}
