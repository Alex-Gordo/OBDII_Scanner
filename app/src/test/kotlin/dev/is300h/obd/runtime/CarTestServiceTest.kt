package dev.is300h.obd.runtime

import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.service.ObdForegroundService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowPowerManager

/** The foreground service and the wake lock end with the test, and never too early. */
@RunWith(RobolectricTestRunner::class)
internal class CarTestServiceTest : CarTestRig() {
    private fun stops() = generateSequence { shadowOf(app).nextStoppedService }.count()

    @Test
    fun aStopRightAfterTheStartWaitsForTheService() {
        record()
        runtime.carTest.stop()
        assertEquals("Android would close the app", 0, stops())
        val service = Robolectric.buildService(ObdForegroundService::class.java).create().startCommand(0, 1).get()
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun withAutoStartTheServiceEndsWhenTheAdapterIsGone() {
        runtime.setAutoStart(true)
        record()
        startService()
        assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
        stops()
        refuse = true
        adapters.created[0].breakLink()
        runFor(CarTestControl.PATIENCE_MS + 1_000)
        assertEquals(CarTestEnd.LINK_LOST.text, test.ended)
        assertEquals(1, stops())
        assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test
    fun withAutoStartTheTripGoesOnAfterTheTest() {
        runtime.setAutoStart(true)
        record()
        startService()
        runtime.carTest.stop()
        assertEquals(0, stops())
    }

    @Test
    fun aDemoTestDoesNotKeepTheService() {
        runtime.setAutoStart(true)
        runtime.connectMock()
        runFor(5_000)
        runtime.carTest.start()
        startService()
        stops()
        runtime.setAutoStart(false)
        assertEquals(1, stops())
    }

    @Test
    fun aLongAbsenceOfTheAdapterIsNotTheSilenceOfTheCar() {
        record()
        refuse = true
        adapters.created[0].breakLink()
        runFor(CarTestControl.PATIENCE_MS - 40_000)
        refuse = false
        runFor(35_000)
        assertFalse(test.linkLost)
        adapters.created.last().car.unreachableCar = true
        runFor(120_000)
        assertTrue(test.running)
    }
}
