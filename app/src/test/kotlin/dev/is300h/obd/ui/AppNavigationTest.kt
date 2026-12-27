package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app: which screen opens first, and the ways between the dial and the classic screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = LexusObdApp::class, qualifiers = "w411dp-h891dp")
class AppNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var viewModel: ObdViewModel

    @Before
    fun open() {
        // The demo drive animates forever, so the test steps the clock itself.
        compose.mainClock.autoAdvance = false
        viewModel = ObdViewModel(RuntimeEnvironment.getApplication())
        compose.setContent { ObdApp(viewModel) }
        settle(4_000)
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun settle(ms: Long = 1_600) {
        // Before: hand over state that was changed off the test clock. After: lay out the result.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        settle()
    }

    @Test
    fun opensOnTheDialRunningTheDemo() {
        compose.onNodeWithText("Demo").assertExists()
        compose.onNodeWithText("OBDII Scanner").assertDoesNotExist()
    }

    @Test
    fun oneTapReachesTheAdapterListAndBackReturnsToTheDial() {
        tap("Connect")
        compose.onNodeWithText("Scan").assertExists()
        assertEquals(AppScreen.CONNECT, viewModel.state.value.screen)
        back()
        compose.onNodeWithText("Scan").assertDoesNotExist()
    }

    @Test
    fun classicScreensHaveAWayBackToTheDial() {
        tap("Menu")
        tap("Settings")
        tap("Switch to classic UI")
        compose.onNodeWithText("OBDII Scanner").assertExists()
        tap("Dial")
        compose.onNodeWithText("OBDII Scanner").assertDoesNotExist()
        assertEquals("visiting the classic screens keeps the start screen", true, viewModel.state.value.lfaCluster)
    }

    @Test
    fun backClosesTheMenuFirst() {
        tap("Menu")
        compose.onNodeWithText("Dashboard").assertExists()
        back()
        compose.onNodeWithText("Dashboard").assertDoesNotExist()
        compose.onNodeWithText("Demo").assertExists()
    }

    @Test
    fun everyClassicScreenOpens() {
        tap("Menu")
        tap("Settings")
        tap("Switch to classic UI")
        for (screen in AppScreen.entries) {
            compose.runOnUiThread { viewModel.setScreen(screen) }
            settle(400)
            compose.onNodeWithText("OBDII Scanner").assertExists()
        }
    }
}
