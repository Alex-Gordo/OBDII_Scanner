package dev.is300h.obd.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.MainActivity
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.runtime.runFor
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Drives the real activity on the JVM, with the demo adapter as the car. */
@RunWith(RobolectricTestRunner::class)
abstract class AppUiTest(now: (() -> Long)? = null) {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    // A test about the length of something gives the simulated clock, or a slow computer can change its result.
    protected val runtime = ApplicationProvider.getApplicationContext<LexusObdApp>().let { app ->
        if (now != null) app.runtime = ObdRuntime(app, now = now)
        app.runtime
    }
    protected val state get() = runtime.state.value

    init {
        // These tests are about the pages. The app opens on the dial otherwise.
        runtime.display.setLfaCluster(false)
    }

    protected fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction()).performClick()

    protected fun open(screen: AppScreen) {
        runtime.setScreen(screen)
        compose.waitForIdle()
    }

    /** Runs simulated time forward until [done]. The adapter's timeouts and delays use that clock. */
    protected fun waitFor(done: () -> Boolean) {
        repeat(200) {
            if (done()) return
            runFor(100)
            compose.waitForIdle()
        }
        throw AssertionError("Still waiting after 20 simulated seconds. Status: ${state.status}")
    }

    protected fun connectDemo() {
        compose.onNodeWithText("Demo adapter").performScrollTo().performClick()
        waitFor { state.connectedName != null && state.live.rpm != null }
    }
}
