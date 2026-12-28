package dev.is300h.obd.ui

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.stats.SampleTrips
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class StatsScreenTest : AppUiTest() {
    @Test
    fun withoutTripsItSaysWhyAndOffersAnExample() {
        open(AppScreen.TRIP)
        compose.onNodeWithText("Statistics").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.STATS, state.screen)
        compose.onNodeWithText("No trips yet.", substring = true).assertExists()
        compose.onNodeWithText("Show an example").performClick()
        compose.onNodeWithText("Example numbers, not your driving.").assertExists()
        compose.onNodeWithText("All").performClick()
        compose.onNodeWithText("Strongest acceleration").performScrollTo().assertExists()
        assertTrue("an example is never saved", runtime.store.loadTrips().isEmpty())
    }

    @Test
    fun periodsFollowThePhonesCalendar() {
        val newYear = 1_798_761_600_000 // 2027-01-01 00:00 UTC
        val trip = SampleTrips.before(newYear, "a").last()
        val trips = listOf(-1L, 0L, 40 * 86_400_000L).map { trip.copy(startedMs = newYear + it) }
        val now = newYear + 41 * 86_400_000L
        assertEquals(listOf(1, 2, 3), StatsPeriod.entries.map { it.of(trips, now, ZoneOffset.UTC).size })
    }
}
