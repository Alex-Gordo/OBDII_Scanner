package dev.is300h.obd.ui

import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Assert.assertEquals
import org.junit.Test

/** The tabs and the swipe that does the same. */
class TabNavigationTest : WholeAppTest() {
    @Test
    fun theTabsAreOnTheDialAndLeadBackToIt() {
        assertDial()
        settle(3_000)
        compose.onNodeWithText("Tools").assertDoesNotExist()
        touch()
        for ((screen, tab) in TabPages) {
            tap(tab)
            assertPage(screen)
        }
        tap("Dial")
        assertDial()
        assertEquals("a visit to the pages keeps the start screen", true, viewModel.state.value.lfaCluster)
    }

    @Test
    fun aSwipeIsTheSameAsTheNextTab() {
        fun swipe(move: TouchInjectionScope.() -> Unit) {
            compose.onRoot().performTouchInput(move)
            settle()
        }
        swipe { swipeRight() }
        assertDial()
        for ((screen, _) in TabPages) {
            swipe { swipeLeft() }
            assertPage(screen)
        }
        swipe { swipeLeft() }
        assertPage(AppScreen.MORE)
        for ((screen, _) in TabPages.reversed().drop(1)) {
            swipe { swipeRight() }
            assertPage(screen)
        }
        swipe { swipeRight() }
        assertDial()
    }

    @Test
    fun aToolIsNotLeftByASwipe() {
        touch()
        tap("Tools")
        tap("Settings")
        compose.onRoot().performTouchInput { swipeRight() }
        settle()
        assertPage(AppScreen.SETTINGS)
    }
}
