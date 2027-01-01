package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.audio.EngineAudioRoute
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The dial may show simulated gears only while they can be heard. */
@RunWith(RobolectricTestRunner::class)
class GearsOnDialTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val runtime = ObdRuntime(app, FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.GENERIC)) }, ::simulatedNow)
    private val shown get() = runtime.state.value.engineGearsPlaying

    @Before
    fun driveWithSoundOn() {
        runtime.setEngineForeground(true)
        runtime.engineSettings.setEngineAllowDriving(true)
        runtime.engineSettings.setEngineSound(true)
        drive()
        assertTrue(shown)
    }

    @After
    fun stop() = runtime.setEngineForeground(false)

    private fun drive(speed: Float? = 40f) =
        runtime.engine.updateDrive(rpm = 0f, speedKmh = speed, roadSpeedKmh = speed, load = 0.3f, powerKw = 5f)

    private fun route(paused: Boolean) =
        runtime.engine.output.player.onRoute!!(EngineAudioRoute("Phone speaker", bluetooth = false, latencyMs = 0f, paused = paused))

    @Test
    fun aCallShowsTheRealEngineUntilItEnds() {
        route(paused = true)
        assertFalse(shown)
        drive(speed = 50f)
        assertFalse(shown)
        route(paused = false)
        assertTrue(shown)
    }

    @Test
    fun zeroVolumeShowsTheRealEngine() {
        runtime.engineSettings.setEngineVolume(0f)
        assertFalse(shown)
        runtime.engineSettings.setEngineVolume(0.5f)
        assertTrue(shown)
    }

    @Test
    fun aMutedOrUnknownSpeedShowsTheRealEngine() {
        runtime.engineSettings.setEngineAllowDriving(false)
        assertFalse(shown)
        runtime.engineSettings.setEngineAllowDriving(true)
        assertTrue(shown)
        drive(speed = null)
        assertFalse(shown)
    }

    @Test
    fun turningTheSoundOrTheGearsOffShowsTheRealEngine() {
        runtime.engineSettings.setEngineGears(false)
        assertFalse(shown)
        runtime.engineSettings.setEngineGears(true)
        assertTrue(shown)
        runtime.engineSettings.setEngineSound(false)
        assertFalse(shown)
    }
}
