package dev.is300h.obd.runtime

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A drive recorded by "Test my car" and played back without the car. */
@RunWith(RobolectricTestRunner::class)
class ReplayTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val adapters = FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.ES_300H_2019)) }
    private val runtime = ObdRuntime(app, adapters, ::simulatedNow).also { app.runtime = it }
    private val state get() = runtime.state.value

    /** The file is read on another thread, so real time has to pass too. */
    private fun waitFor(done: () -> Boolean) {
        repeat(200) {
            if (done()) return
            Thread.sleep(10)
            runFor(100)
        }
        throw AssertionError("Still waiting: ${state.status}")
    }

    /** Records the simulated ES 300h, and leaves the app without a car and set to the IS 300h. */
    private fun recordDrive(ms: Long = 60_000): File {
        runtime.setProfile(VehicleProfiles.ES_300H_2019.id)
        runtime.connectMock()
        runFor(5_000)
        runtime.carTest.start()
        runFor(ms)
        runtime.carTest.stop()
        runtime.disconnect()
        runFor(1_000)
        runtime.setProfile(VehicleProfiles.IS_300H_2019.id)
        return state.checks.carTest.saved.first().file
    }

    @Test
    fun theDriveShowsTheRecordedCarAndSavesNothing() {
        val file = recordDrive()
        val trips = runtime.store.loadTrips().size
        runtime.replay.start(file)
        waitFor { state.replay && state.live.speedKmh != null }
        assertEquals("the car of the recording", VehicleProfiles.ES_300H_2019, state.profile)
        assertTrue("codes are unknown, not absent", state.lastDtcs.isEmpty())
        runFor(35_000)
        assertNotNull(state.live.rpm)
        assertNotNull(state.live.coolantC)
        assertNotNull(state.hybrid.socPercent)
        runtime.disconnect()
        runFor(1_000)
        assertFalse(state.replay)
        assertEquals("the user's own car is back", VehicleProfiles.IS_300H_2019, state.profile)
        assertEquals(VehicleProfiles.IS_300H_2019.id, runtime.store.profileId)
        assertEquals("no trip", trips, runtime.store.loadTrips().size)
        assertTrue("no adapter was opened", adapters.created.isEmpty())
    }

    @Test
    fun theEndOfTheRecordingEndsTheConnection() {
        runtime.replay.start(recordDrive(30_000))
        waitFor { state.replay }
        runFor(120_000)
        assertNull(state.connectedName)
        assertFalse(state.replay || state.linkLost)
        assertEquals("The replay is over", state.status)
        assertNull(state.live.speedKmh)
        assertTrue("no reconnecting", adapters.created.isEmpty())
    }

    @Test
    fun anotherChoiceWhileTheFileIsReadWins() {
        val file = recordDrive(20_000)
        fun settle() = repeat(20) { Thread.sleep(10); runFor(200) }
        runtime.replay.start(file)
        runtime.connectDevice(VEEPEAK)
        settle()
        assertEquals("Fake Veepeak", state.connectedName)
        runtime.replay.start(file)
        runtime.carTest.start()
        settle()
        assertTrue("a test of the real car goes on", state.checks.carTest.running)
        assertEquals("Fake Veepeak", state.connectedName)
        runtime.replay.start(file)
        runtime.disconnect()
        settle()
        assertNull(state.connectedName)
        runtime.replay.start(file)
        runtime.connectMock()
        settle()
        assertFalse(state.replay)
        assertNotNull(state.connectedName)
    }

    @Test
    fun anotherFileIsRefusedAndTheConnectionStays() {
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        val other = File(app.cacheDir, "notes.txt").apply { writeText("Buy milk") }
        runtime.replay.start(Uri.fromFile(other))
        waitFor { "not a recording" in state.status }
        assertNotNull(state.connectedName)
        runtime.replay.start(File(app.cacheDir, "gone.txt"))
        waitFor { "could not be opened" in state.status }
        assertFalse(state.replay)
    }
}
