package dev.is300h.obd.runtime

import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What a recording must not disturb, and what must not lose it. */
@RunWith(RobolectricTestRunner::class)
internal class CarTestOutlastsTest : CarTestRig() {
    @Test
    fun aRecordingSurvivesWhenAndroidEndsTheApp() {
        record()
        val next = ObdRuntime(app, adapters, ::simulatedNow).state.value.checks.carTest
        assertFalse(next.running)
        val saved = next.saved.single()
        assertFalse(saved.demo)
        assertEquals(VehicleProfiles.IS_300H_2019.displayName, saved.carName)
        assertTrue(saved.file.readLines().size > 20)
    }

    @Test
    fun liveReadingsGoOnMeanwhile() {
        record()
        runtime.setAutoStart(true)
        runtime.setAutoStart(false)
        assertTrue(test.running)
        val speeds = (1..20).map { runFor(1_000); runtime.state.value.live.speedKmh }
        assertTrue("$speeds", speeds.none { it == null } && speeds.toSet().size > 3)
        assertNull(test.ended)
    }
}
