package dev.is300h.obd.ui

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.NamedTemp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The banner follows the live readings, so it goes away by itself. */
class UrgentBannerTest {
    private fun state(batteryC: Double, coolantC: Int? = 90) = ObdUiState(
        connectedName = "Veepeak",
        live = Mode01Decoder.LiveSample(coolantC = coolantC),
        hybrid = HybridSnapshot(temperaturesC = listOf(NamedTemp("TB1", batteryC))),
    )

    @Test
    fun itShowsTheWorstProblemWhileItLasts() {
        assertNull(liveReading(state(46.0), "").urgent)
        assertEquals("Hybrid battery overheating", liveReading(state(51.0), "").urgent?.title)
        assertEquals("Engine coolant hot", liveReading(state(51.0, coolantC = 107), "").urgent?.title)
        assertNull(liveReading(state(48.0), "").urgent)
    }
}
