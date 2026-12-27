package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Explorer and terminal use the same adapter as the live screens. */
@RunWith(RobolectricTestRunner::class)
class AdapterToolsTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    @Test
    fun explorerReturnsTheAdapterToAllEcusWhenStopped() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        runtime.explorer.start("7E2", "2181", null)
        runFor(2_000)
        assertTrue(runtime.state.value.explorerRunning)
        assertTrue(runtime.state.value.explorerSamples.isNotEmpty())
        runtime.explorer.stop()
        runFor(2_000)
        assertFalse(runtime.state.value.explorerRunning)
        assertNotNull(runtime.state.value.live.rpm)

        runtime.explorer.start("7F8", "2181", null)
        assertTrue(runtime.state.value.explorerMessage.contains("7F8"))
        assertFalse(runtime.state.value.explorerRunning)
    }

    @Test
    fun theTerminalKeepsTheAdapterUsableAndReadOnly() {
        val runtime = app.startRuntime(FakeAdapters())
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        runtime.terminal.send("ATZ")
        runFor(3_000)
        assertNotNull(runtime.state.value.live.rpm)
        runtime.terminal.send("04")
        runFor(1_000)
        assertTrue(runtime.state.value.terminal.any { it.contains("Blocked service 0x04") })
    }
}
