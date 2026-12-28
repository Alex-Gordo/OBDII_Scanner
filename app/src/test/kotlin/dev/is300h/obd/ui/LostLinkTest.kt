package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.runtime.FakeAdapter
import dev.is300h.obd.runtime.FakeAdapters
import dev.is300h.obd.runtime.VEEPEAK
import dev.is300h.obd.runtime.runFor
import dev.is300h.obd.runtime.startRuntime
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The dial never replaces a real drive with the demo. */
@RunWith(RobolectricTestRunner::class)
class LostLinkTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // Only the first connection works, so the link stays lost.
    private val adapters = FakeAdapters { FakeAdapter(refuse = it > 0) }
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val runtime = app.startRuntime(adapters)

    private fun settle() {
        runFor(500)
        compose.mainClock.advanceTimeBy(1_600)
        compose.waitForIdle()
    }

    private fun connectOnTheDial() {
        compose.mainClock.autoAdvance = false
        val viewModel = ObdViewModel(app)
        compose.setContent { ObdApp(viewModel) }
        compose.mainClock.advanceTimeBy(4_000)
        compose.onNodeWithText("Demo").assertExists()
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        settle()
        compose.onNodeWithText("Connect").assertDoesNotExist()
    }

    private fun loseTheLink() {
        adapters.created[0].dropLink()
        settle()
        assertTrue(runtime.state.value.linkLost)
    }

    private fun assertNotConnected() {
        compose.onNodeWithText("Not connected").assertExists()
        compose.onNodeWithText("Demo").assertDoesNotExist()
    }

    @Test
    fun aLinkLostOnTheDialSaysNotConnected() {
        connectOnTheDial()
        loseTheLink()
        assertNotConnected()
    }

    @Test
    fun aLinkLostOnAPageSaysNotConnectedBackOnTheDial() {
        connectOnTheDial()
        // The first touch brings the tabs back.
        compose.onRoot().performTouchInput { click(percentOffset(0.5f, 0.02f)) }
        settle()
        compose.onNodeWithText("Tools").performClick()
        settle()
        loseTheLink()
        compose.onNodeWithText("Dial").performClick()
        settle()
        assertNotConnected()
    }
}
