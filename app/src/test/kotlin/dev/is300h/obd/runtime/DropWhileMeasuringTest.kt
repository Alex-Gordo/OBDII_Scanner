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

/** The 12 V measurement waits for the adapter before the first reading, so the link can drop there. */
@RunWith(RobolectricTestRunner::class)
class DropWhileMeasuringTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    @Test
    fun aLinkLostDuringTheFirstMeasurementReconnects() {
        val adapters = FakeAdapters { FakeAdapter(dropsAt = "ATRV".takeIf { _ -> it == 0 }) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(30_000)
        assertEquals(2, adapters.created.size)
        assertTrue(adapters.created[0].closed)
        assertNotNull(runtime.state.value.live.rpm)
        assertFalse(runtime.state.value.linkLost)
    }

    @Test
    fun aLinkLostAgainDuringAReconnectKeepsTrying() {
        val adapters = FakeAdapters { FakeAdapter(dropsAt = "ATRV".takeIf { _ -> it in 1..2 }) }
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        adapters.created[0].dropLink()
        runFor(30_000)
        assertEquals(4, adapters.created.size)
        assertNotNull(runtime.state.value.live.rpm)
        assertFalse(runtime.state.value.linkLost)
    }

    @Test
    fun aDropAfterCancellingTheFirstMeasurementChangesNothing() {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.connectDevice(VEEPEAK)
        while ("ATRV" !in adapters.created.firstOrNull()?.sent.orEmpty()) runFor(5)
        assertTrue(runtime.state.value.connecting)
        runtime.disconnect()
        runFor(100)
        adapters.created[0].dropLink()
        runFor(60_000)
        assertEquals(1, adapters.created.size)
        assertTrue(adapters.created[0].closed)
        assertFalse(runtime.state.value.linkLost)
    }
}
