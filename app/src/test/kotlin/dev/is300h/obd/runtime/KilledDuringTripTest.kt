package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Android can end the app during a drive. A new [ObdRuntime] on the same files is the next start. */
@RunWith(RobolectricTestRunner::class)
class KilledDuringTripTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private fun start() = ObdRuntime(
        app, FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019)) }, ::simulatedNow,
    )

    @Test
    fun theTripIsBackAfterTheNextStart() {
        val killed = start()
        killed.connectDevice(VEEPEAK)
        runFor(600_000)
        assertTrue(killed.store.loadTrips().isEmpty())
        val trip = start().state.value.trips.single()
        assertTrue("${trip.durationMs}", trip.durationMs > 480_000)
        assertTrue(trip.distanceKm > 1)
        assertEquals(1, start().state.value.trips.size)
    }

    @Test
    fun aFinishedTripIsNotSavedTwice() {
        val runtime = start()
        runtime.connectDevice(VEEPEAK)
        runFor(150_000)
        runtime.disconnect()
        runFor(1_000)
        assertEquals(1, start().state.value.trips.size)
    }

    @Test
    fun aDemoDriveIsNeverSaved() {
        start().connectMock()
        runFor(150_000)
        assertTrue(start().state.value.trips.isEmpty())
    }
}
