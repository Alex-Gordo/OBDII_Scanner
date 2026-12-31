package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.runtime.TripKeeper
import dev.is300h.obd.runtime.FakeAdapter
import dev.is300h.obd.runtime.FakeAdapters
import dev.is300h.obd.runtime.VEEPEAK
import dev.is300h.obd.runtime.runFor
import dev.is300h.obd.runtime.startRuntime
import dev.is300h.obd.runtime.ObdRuntime
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A tap that fails must say why. */
@RunWith(RobolectricTestRunner::class)
class StatusTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(adapters: FakeAdapters): ObdRuntime {
        val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
        val runtime = app.startRuntime(adapters)
        runtime.setAutoStart(false)
        runtime.display.setLfaCluster(false)
        val viewModel = ObdViewModel(app)
        compose.setContent { ObdApp(viewModel) }
        return runtime
    }

    private fun pass(ms: Long) {
        runFor(ms)
        compose.waitForIdle()
    }

    @Test
    fun aFailedConnectionSaysWhy() {
        val runtime = show(FakeAdapters { FakeAdapter(refuse = true) })
        runtime.connectDevice(VEEPEAK)
        pass(5_000)
        assertTrue(runtime.state.value.status.startsWith("Connect failed"))
        compose.onNodeWithText(runtime.state.value.status).assertExists()
    }

    @Test
    fun aLostLinkIsNamedAndOnlyARetryIsCalledConnecting() {
        val adapters = FakeAdapters { FakeAdapter(refuse = it > 0) }
        val runtime = show(adapters)
        runtime.connectDevice(VEEPEAK)
        pass(5_000)
        runtime.setScreen(AppScreen.TRIP)
        pass(500)
        adapters.created[0].dropLink()
        pass(5_000)
        compose.onNodeWithText("Connecting…").assertExists()
        runFor(TripKeeper.PATIENCE_MS + 60_000)
        pass(500)
        compose.onNodeWithText("Connecting…").assertDoesNotExist()
        compose.onNodeWithText("Connect").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("The adapter did not come back", substring = true).assertExists()
    }
}
