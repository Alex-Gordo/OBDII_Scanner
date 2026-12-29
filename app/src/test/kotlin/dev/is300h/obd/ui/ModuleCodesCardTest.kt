package dev.is300h.obd.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import dev.is300h.obd.faults.CarModule
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.ModuleCodes
import dev.is300h.obd.ui.screens.ModuleCodesCard
import dev.is300h.obd.ui.theme.DialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A driver with weak brakes must not have to look for the advice. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ModuleCodesCardTest {
    @get:Rule
    val compose = createComposeRule()

    private fun colorOf(text: String): Color {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, substring = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single().layoutInput.style.color
    }

    @Test
    fun weakBrakesSayDoNotDriveInTheErrorColour() {
        var error = Color.Unspecified
        val brakes = ModuleCodes(CarModule.BRAKES, listOf("C0200", "C1256"))
        compose.setContent {
            DialTheme {
                error = MaterialTheme.colorScheme.error
                ModuleCodesCard(FaultReport(0L, "IS 300h", false, emptyList(), modules = listOf(brakes)))
            }
        }
        assertEquals(error, colorOf("Do not drive"))
        assertEquals(error, colorOf("C1256: "))
        assertNotEquals(error, colorOf("C0200: "))
    }
}
