package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The Connect button and the foreground service share one connection. */
@RunWith(RobolectricTestRunner::class)
class ServiceConnectionTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    @Test
    fun connectsAndShowsLiveValues() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        val state = runtime.state.value
        assertEquals("Fake Veepeak", state.connectedName)
        assertFalse(state.connecting)
        assertNotNull(state.live.rpm)
        assertNotNull(state.live.speedKmh)
    }

    @Test
    fun theServiceDoesNotReplaceAConnectionInProgress() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        startService()
        runFor(300)
        startService()
        runFor(10_000)
        startService()
        runFor(1_000)
        assertEquals(1, adapters.created.size)
        assertFalse(adapters.created.single().closed)
        assertNotNull(runtime.state.value.connectedName)
    }

    @Test
    fun theServiceConnectsToTheSavedAdapterWhenIdle() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.store.lastAdapterAddress = VEEPEAK.address
        runtime.store.lastAdapterKind = VEEPEAK.kind.name
        startService()
        runFor(5_000)
        assertEquals("Fake Veepeak", runtime.state.value.connectedName)
    }

    @Test
    fun theServiceLeavesTheDemoAlone() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.store.lastAdapterAddress = VEEPEAK.address
        runtime.store.lastAdapterKind = VEEPEAK.kind.name
        runtime.connectMock()
        startService()
        runFor(5_000)
        assertTrue(adapters.created.isEmpty())
        assertTrue(runtime.state.value.connectedName!!.startsWith("Demo adapter"))
    }
}
