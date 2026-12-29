package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.runtime.FakeAdapter
import dev.is300h.obd.runtime.FakeAdapters
import dev.is300h.obd.runtime.VEEPEAK
import dev.is300h.obd.runtime.runFor
import dev.is300h.obd.runtime.startRuntime
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** At a traffic light nothing changes for a while. One missed answer must not silence the engine then. */
@RunWith(RobolectricTestRunner::class)
class SteadySpeedSoundTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val runtime = app.startRuntime(FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.GENERIC)) })
    private val playing get() = runtime.state.value.engineGearsPlaying
    private var speed by mutableStateOf<Int?>(0)

    @After
    fun stop() = runtime.setEngineForeground(false)

    private fun missOneAnswerAfterStandingStill(feed: @Composable (ObdUiState, ObdViewModel) -> Unit) {
        runtime.connectDevice(VEEPEAK)
        runFor(3_000)
        runtime.setEngineForeground(true)
        runtime.engineSettings.setEngineSound(true)
        val viewModel = ObdViewModel(app)
        compose.setContent {
            feed(ObdUiState(connectedName = "Veepeak", hadCar = true, live = Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = speed)), viewModel)
        }
        compose.waitForIdle()
        assertTrue(playing)
        runFor(4_000)
        speed = null
        compose.waitForIdle()
        assertTrue("one missed answer", playing)
    }

    @Test
    fun onTheDial() = missOneAnswerAfterStandingStill { state, viewModel ->
        EngineSoundFeed(ClusterReading(rpm = 0f, speedKmh = (state.live.speedKmh ?: 0).toFloat(), demo = false), state, viewModel)
    }

    @Test
    fun onAPage() = missOneAnswerAfterStandingStill { state, viewModel -> EngineDriveFeed(state, viewModel) }
}
