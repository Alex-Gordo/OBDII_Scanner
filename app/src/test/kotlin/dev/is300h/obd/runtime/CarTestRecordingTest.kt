package dev.is300h.obd.runtime

import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.service.ObdForegroundService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** How a recording goes on and how it ends, without auto-start. */
@RunWith(RobolectricTestRunner::class)
internal class CarTestRecordingTest : CarTestRig() {
    @Test
    fun aLostLinkComesBackByItselfAndTheFileGoesOn() {
        record()
        val service = shadowOf(app)
        assertTrue(generateSequence { service.nextStartedService }.any { it.component?.className == ObdForegroundService::class.java.name })
        startService()
        val before = test.recorded
        adapters.created[0].breakLink()
        runFor(500)
        assertTrue(test.linkLost && test.running)
        runFor(20_000)
        assertEquals(2, adapters.created.size)
        assertFalse(test.linkLost)
        assertTrue(test.recorded > before)
        assertFalse("the setting is the user's", runtime.state.value.autoStart)
        runtime.carTest.stop()
        assertEquals(CarTestEnd.STOPPED.text, test.ended)
        val text = file()
        assertTrue("adapter lost" in text && text.trimEnd().lines().last().startsWith("#") && ",7DF,010D,7E803410D" in text)
        assertEquals("one header", 1, text.split("seconds,address").size - 1)
        assertFalse("the trip still needs it", generateSequence { service.nextStoppedService }.any())
        startService()
        runtime.disconnect()
        assertTrue(generateSequence { service.nextStoppedService }.any())
    }

    @Test
    fun anAdapterThatStaysAwayEndsTheTest() {
        record()
        refuse = true
        adapters.created[0].breakLink()
        runFor(CarTestControl.PATIENCE_MS + 40_000)
        assertEquals(CarTestEnd.LINK_LOST.text, test.ended)
        // The trip waits longer than the test.
        runFor(TripKeeper.PATIENCE_MS)
        val attempts = adapters.created.size
        runFor(120_000)
        assertEquals("no more attempts", attempts, adapters.created.size)
    }

    @Test
    fun aCarThatIsSwitchedOffEndsTheTest() {
        record()
        adapters.created[0].car.unreachableCar = true
        runFor(CarTestControl.PATIENCE_MS + 10_000)
        assertFalse(test.running)
        assertEquals(CarTestEnd.QUIET.text, test.ended)
        assertTrue(CarTestEnd.QUIET.text in file())
    }

    @Test
    fun disconnectingEndsTheTestAndDoesNotReconnect() {
        record()
        runtime.disconnect()
        runFor(60_000)
        assertEquals(CarTestEnd.DISCONNECTED.text, test.ended)
        assertEquals(1, adapters.created.size)
    }
}
