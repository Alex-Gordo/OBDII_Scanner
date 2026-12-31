package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.ui.dialNeedsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Lost links, retries and attempts that are replaced or stopped. */
@RunWith(RobolectricTestRunner::class)
class ReconnectTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    @Test
    fun aSecondConnectCancelsTheFirstAndClosesIt() {
        val adapters = FakeAdapters { FakeAdapter(connectMs = if (it == 0) 10_000 else 500) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(1_000)
        runtime.connectDevice(VEEPEAK)
        runFor(4_000)
        assertTrue(adapters.created[0].closed)
        assertFalse(adapters.created[1].closed)
        assertNotNull(runtime.state.value.connectedName)
    }

    @Test
    fun aLostLinkClearsValuesAndReconnectsWhenTheAdapterReturns() {
        // Attempts 1 and 2 are made while the adapter has no power.
        val adapters = FakeAdapters { FakeAdapter(refuse = it in 1..2) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        adapters.created[0].dropLink()
        runFor(500)
        runtime.state.value.let {
            assertTrue(it.linkLost)
            assertNull(it.connectedName)
            assertNull(it.live.speedKmh)
        }
        runFor(30_000)
        assertEquals(4, adapters.created.size)
        assertNotNull(runtime.state.value.connectedName)
        assertFalse(runtime.state.value.linkLost)
    }

    @Test
    fun autoStartGoesOnTryingButLetsTheScreenGoDark() {
        val adapters = FakeAdapters { FakeAdapter(refuse = it > 0) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        adapters.created[0].dropLink()
        // Every second, because each attempt changes the state for a moment.
        fun darkSeconds(minutes: Int) = (1..minutes * 60).count { runFor(1_000); !runtime.state.value.dialNeedsScreen }
        assertEquals("the drive may go on", 0, darkSeconds(14))
        runFor(2 * 60_000)
        val attempts = adapters.created.size
        assertEquals("the drive is over", 5 * 60, darkSeconds(5))
        assertTrue("still trying", adapters.created.size > attempts)
    }

    @Test
    fun theServiceCanRetryDuringTheWaitWithoutEndingTheRetries() {
        val adapters = FakeAdapters { FakeAdapter(refuse = it in 1..3) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        adapters.created[0].dropLink()
        runFor(100)
        startService()
        runFor(60_000)
        assertNotNull(runtime.state.value.connectedName)
    }

    @Test
    fun disconnectStopsRetriesAndAnAttemptInProgress() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        adapters.created[0].dropLink()
        runFor(500)
        runtime.disconnect()
        runFor(60_000)
        assertEquals(1, adapters.created.size)
        assertFalse(runtime.state.value.linkLost)

        runtime.connectDevice(VEEPEAK)
        runFor(200)
        runtime.disconnect()
        runFor(10_000)
        assertTrue(adapters.created[1].closed)
        assertNull(runtime.state.value.connectedName)
        assertFalse(runtime.state.value.connecting)
    }
}
