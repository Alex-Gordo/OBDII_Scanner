package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.health.HealthScore
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What ends up in the saved trips and battery reports. */
@RunWith(RobolectricTestRunner::class)
class ObdRuntimeHistoryTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private fun runtime(car: MockObdTransport = MockObdTransport(VehicleProfiles.IS_300H_2019)) =
        ObdRuntime(app, FakeAdapters { FakeAdapter(car) }, ::simulatedNow)

    private fun ObdRuntime.runHealthTest() {
        startHealthTest()
        repeat(3) {
            runFor(8_000)
            advanceHealthTest()
        }
    }

    @Test
    fun demoTripsAndTestsAreShownButNotSaved() {
        val runtime = runtime()
        runtime.connectMock()
        runFor(10_000)
        runtime.runHealthTest()
        runtime.disconnect()
        runFor(1_000)
        val state = runtime.state.value
        assertNotNull(state.lastHealth!!.score)
        assertTrue(state.lastHealth.demo)
        assertNotNull(state.lastTrip)
        assertTrue(state.trips.isEmpty())
        assertTrue(runtime.store.loadTrips().isEmpty())
        assertTrue(runtime.store.loadHealth().isEmpty())
    }

    @Test
    fun realTripsAndTestsAreSaved() {
        val runtime = runtime()
        runtime.connectDevice(VEEPEAK)
        runFor(10_000)
        runtime.runHealthTest()
        runtime.disconnect()
        runFor(1_000)
        assertEquals(1, runtime.store.loadTrips().size)
        assertTrue(runtime.store.loadTrips().single().distanceKm > 0)
        assertNotNull(runtime.store.loadHealth().single().score)
    }

    @Test
    fun aTestWithoutBatteryReadingsIsNotSavedOrExported() {
        val runtime = runtime(MockObdTransport(VehicleProfiles.GENERIC))
        runtime.connectDevice(VEEPEAK)
        runFor(10_000)
        runtime.runHealthTest()
        val state = runtime.state.value
        assertEquals(HealthPhase.DONE, state.healthPhase)
        assertNull(state.lastHealth!!.score)
        assertEquals(HealthScore.NOT_ENOUGH_DATA, state.healthInstruction)
        assertTrue(runtime.store.loadHealth().isEmpty())
        assertNull(runtime.exportHealthCertificate())
    }

    @Test
    fun aDemoTestDoesNotContinueOnARealCar() {
        val runtime = runtime()
        runtime.connectMock()
        runFor(10_000)
        runtime.runHealthTest()
        runtime.startHealthTest()
        runFor(3_000)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertEquals(HealthPhase.IDLE, runtime.state.value.healthPhase)
        assertNull(runtime.state.value.lastHealth)
    }
}
