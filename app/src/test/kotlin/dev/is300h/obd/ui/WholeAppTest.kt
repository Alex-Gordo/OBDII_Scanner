package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app as it starts: on the dial, with the demo drive running. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = LexusObdApp::class, qualifiers = "w411dp-h891dp")
abstract class WholeAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected lateinit var viewModel: ObdViewModel

    @Before
    fun open() {
        // The demo drive animates forever, so the test steps the clock itself.
        compose.mainClock.autoAdvance = false
        viewModel = ObdViewModel(RuntimeEnvironment.getApplication())
        compose.setContent { ObdApp(viewModel) }
        settle(4_000)
    }

    protected fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    protected fun settle(ms: Long = 1_600) {
        // Before: hand over state that was changed off the test clock. After: lay out the result.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    protected fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        settle()
    }

    /** The pages have a title, the dial has none. */
    protected fun assertPage(screen: AppScreen) {
        assertEquals(screen, viewModel.state.value.screen)
        compose.onNode(hasText(screen.title) and isHeading()).assertExists()
    }

    /** The tabs leave the dial after a moment. A touch beside the dial brings them back. */
    protected fun touch() {
        compose.onRoot().performTouchInput { click(percentOffset(0.5f, 0.02f)) }
        settle(500)
    }

    protected fun assertDial() = compose.onNode(isHeading()).assertDoesNotExist()
}
