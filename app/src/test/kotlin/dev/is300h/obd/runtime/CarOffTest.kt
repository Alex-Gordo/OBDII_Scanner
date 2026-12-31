package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The car is switched off while the adapter stays plugged in and connected. */
@RunWith(RobolectricTestRunner::class)
class CarOffTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val adapters = FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019)) }
    private val runtime = ObdRuntime(app, adapters, ::simulatedNow).also { app.runtime = it }
    private val adapter get() = adapters.created.single()
    private val state get() = runtime.state.value

    private fun connect(carOn: Boolean = true) {
        runtime.connectDevice(VEEPEAK)
        adapter.car.unreachableCar = !carOn
    }

    private fun questions(ms: Long): Int {
        adapter.sent.clear()
        runFor(ms)
        return adapter.sent.count { !it.startsWith("AT") }
    }

    @Test
    fun theTripEndsAndTheCarIsLeftAlone() {
        connect()
        runFor(60_000)
        val lastAnswer = simulatedNow()
        adapter.car.unreachableCar = true
        runFor(20_000)
        assertTrue(state.carOff)
        assertNotNull("the adapter is still there", state.connectedName)
        assertNull(state.live.speedKmh)
        assertNull(state.hybrid.socPercent)
        val trip = state.trips.single()
        assertTrue("ended ${trip.endedMs - lastAnswer} ms after", trip.endedMs <= lastAnswer + 3_000)
        assertTrue(questions(60_000) <= 11)
        assertEquals("no second trip", 1, runtime.store.loadTrips().size)
    }

    @Test
    fun theReadingsAndANewTripStartWhenTheCarIsBack() {
        connect()
        runFor(30_000)
        adapter.car.unreachableCar = true
        runFor(30_000)
        adapter.car.unreachableCar = false
        runFor(15_000)
        assertFalse(state.carOff)
        assertNotNull(state.live.speedKmh)
        runtime.disconnect()
        runFor(1_000)
        assertEquals(2, state.trips.size)
    }

    @Test
    fun connectingToACarThatIsOffSavesNoTrip() {
        connect(carOn = false)
        runFor(120_000)
        assertTrue(state.carOff)
        runtime.disconnect()
        runFor(1_000)
        assertFalse(state.carOff)
        assertTrue(runtime.store.loadTrips().isEmpty())
        assertTrue("nothing to recover either", ObdRuntime(app).state.value.trips.isEmpty())
    }

    @Test
    fun aShortSilenceIsNotACarThatIsOff() {
        connect()
        runFor(10_000)
        adapter.car.unreachableCar = true
        runFor(1_000)
        adapter.car.unreachableCar = false
        runFor(10_000)
        assertFalse(state.carOff)
        assertTrue(state.trips.isEmpty())
        assertNotNull(state.live.speedKmh)
    }

    @Test
    fun aLinkThatIsLostWhileTheCarIsOffReconnects() {
        connect()
        runtime.setAutoStart(true)
        runFor(10_000)
        adapter.car.unreachableCar = true
        runFor(30_000)
        adapter.breakLink()
        runFor(10_000)
        assertEquals(2, adapters.created.size)
        assertFalse(state.carOff)
        assertNotNull(state.live.speedKmh)
    }

    @Test
    fun aMovingCarThatIsQuietForSecondsKeepsItsTrip() {
        connect()
        runFor(60_000)
        // The engine or the hybrid system still charges the 12 V battery.
        adapter.car.restingVoltage = "14.2V"
        for (quietMs in listOf(3_000L, 8_000L, 30_000L)) {
            adapter.car.unreachableCar = true
            runFor(quietMs)
            assertFalse("$quietMs ms", state.carOff)
            adapter.car.unreachableCar = false
            runFor(2_500)
            assertNotNull("back after $quietMs ms", state.live.speedKmh)
        }
        assertTrue(state.trips.isEmpty())
    }

    @Test
    fun aCarOnAChargerIsOffAfterAMinute() {
        connect()
        runFor(30_000)
        adapter.car.restingVoltage = "14.2V"
        adapter.car.unreachableCar = true
        runFor(70_000)
        assertTrue(state.carOff)
    }

    /** The adapter takes commands and never answers. */
    private fun stall(on: Boolean) = runBlocking { if (on) adapter.car.disconnect() else adapter.car.connect() }

    @Test
    fun aStuckAdapterIsNoAnswerFromTheCar() {
        connect()
        runFor(60_000)
        val lastAnswer = simulatedNow()
        stall(true)
        runFor(120_000)
        assertFalse("that says nothing about the car", state.carOff)
        adapter.car.unreachableCar = true
        stall(false)
        runFor(40_000)
        assertTrue(state.carOff)
        val ended = state.trips.single().endedMs - lastAnswer
        assertTrue("ended $ended ms after", ended <= 3_000)
    }

    @Test
    fun aStuckAdapterAtACarThatIsOffSavesNoTrip() {
        connect(carOn = false)
        runFor(2_000)
        stall(true)
        runFor(60_000)
        stall(false)
        runFor(60_000)
        assertTrue(state.carOff)
        assertTrue(runtime.store.loadTrips().isEmpty())
    }
}
