package dev.is300h.obd.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.DemoMeasurement
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.LfaCluster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Audio page of the dial shows the driver's own measurement. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class AudioPageTest {
    @get:Rule
    val compose = createComposeRule()

    private val car = ObdUiState(connectedName = "Veepeak")

    private fun measured(ms: Long, target: TargetCurveKind = TargetCurveKind.FLAT, profile: String = car.profile.id): AudioMeasurement =
        DemoMeasurement.measurement(profile, target, ms).copy(demo = false)

    @Test
    fun aMeasurementReachesTheConnectedDial() {
        val state = car.copy(audioCurrent = measured(1_000), audioStage = AudioStage.STAGE2_SUB)
        val audio = liveReading(state, "").audio
        assertEquals("Stage 2 · subwoofer", audio.stage)
        assertEquals("the target it was measured for", "Flat", audio.target)
        assertEquals(state.audioCurrent?.bands?.size, audio.sound?.rtaDb?.size)
        assertEquals(audio.sound?.rtaDb?.size, audio.sound?.targetDb?.size)
        assertTrue(audio.sound?.advice.orEmpty().startsWith("Bass -2"))
    }

    @Test
    fun afterARestartTheNewestSavedSessionOfThisCarIsShown() {
        val sessions = listOf(
            measured(1_000), measured(2_000, TargetCurveKind.CAR_HOUSE), measured(3_000, profile = "generic"),
            measured(4_000).copy(demo = true),
        )
        assertEquals("Car house", liveAudio(car.copy(audioSessions = sessions)).target)
        assertNull(liveAudio(car.copy(audioSessions = sessions.drop(2))).sound)
    }

    @Test
    fun aSimulatedMeasurementSaysSo() {
        val state = car.copy(audioCurrent = measured(1_000).copy(demo = true))
        assertEquals("Demo measurement, not your car", liveAudio(state).sound?.source)
    }

    @Test
    fun theDemoDialKeepsItsExampleUntilThereIsAMeasurement() {
        val demo = demoReading(0f)
        assertEquals("Example, not your car", demo.withOwnSound(ObdUiState()).audio.sound?.source)
        val own = demo.withOwnSound(ObdUiState(audioCurrent = measured(1_000)))
        assertTrue(own.audio.sound?.source.orEmpty().startsWith("Measured"))
    }

    @Test
    fun withoutAMeasurementThePageLeadsToOne() {
        var opened = 0
        compose.setContent {
            LfaCluster(liveReading(car, ""), ClusterPose(slide = 1f, menu = ClusterMenu.AUDIO), actions = ClusterActions(onAudio = { opened++ }))
        }
        compose.onNodeWithText("No sound measurement yet").assertExists()
        compose.onNodeWithText("Measure the sound").performScrollTo().performClick()
        assertEquals(1, opened)
    }
}
