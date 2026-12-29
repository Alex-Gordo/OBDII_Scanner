package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.runtime.FakeAdapter
import dev.is300h.obd.runtime.FakeAdapters
import dev.is300h.obd.runtime.ObdRuntime
import dev.is300h.obd.runtime.VEEPEAK
import dev.is300h.obd.runtime.runFor
import dev.is300h.obd.runtime.startRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Cancel on the Connect page ends a connection attempt and the automatic retries. */
@RunWith(RobolectricTestRunner::class)
class CancelConnectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(adapters: FakeAdapters): ObdRuntime {
        val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
        val runtime = app.startRuntime(adapters)
        runtime.display.setLfaCluster(false)
        val viewModel = ObdViewModel(app)
        compose.setContent { ObdApp(viewModel) }
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        return runtime
    }

    private fun pass(ms: Long) {
        runFor(ms)
        compose.waitForIdle()
    }

    private fun tapCancel(runtime: ObdRuntime, adapters: FakeAdapters) {
        val attempts = adapters.created.size
        compose.onNodeWithText("Cancel").performClick()
        pass(60_000)
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        assertEquals(attempts, adapters.created.size)
        assertTrue(adapters.created.all { it.closed })
        assertNull(runtime.state.value.connectedName)
    }

    @Test
    fun cancelStopsAnAttempt() {
        val adapters = FakeAdapters { FakeAdapter(connectMs = 10_000) }
        val runtime = show(adapters)
        runtime.connectDevice(VEEPEAK)
        pass(1_000)
        tapCancel(runtime, adapters)
    }

    @Test
    fun cancelStopsTheRetriesAfterALostLink() {
        val adapters = FakeAdapters { FakeAdapter(refuse = it > 0) }
        val runtime = show(adapters)
        runtime.connectDevice(VEEPEAK)
        pass(5_000)
        compose.onNodeWithText("Connected").assertExists()
        adapters.created[0].dropLink()
        pass(5_000)
        assertTrue("No retry yet", adapters.created.size > 1)
        // The connection at the top of every page leads to its Cancel button.
        compose.onNodeWithText("Connecting…").performClick()
        compose.waitForIdle()
        tapCancel(runtime, adapters)
    }
}
