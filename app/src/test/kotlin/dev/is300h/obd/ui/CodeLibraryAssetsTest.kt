package dev.is300h.obd.ui

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.alerts.DtcGuide
import dev.is300h.obd.faults.Fault
import dev.is300h.obd.faults.FaultStatus
import dev.is300h.obd.ui.screens.FaultCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The code library that ships with the app. */
@RunWith(RobolectricTestRunner::class)
@Config(application = LexusObdApp::class)
class CodeLibraryAssetsTest {
    @get:Rule
    val compose = createComposeRule()

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test
    fun everyShippedCodeCanBeRead() {
        val names = app.assets.list("codes")!!
        val codes = names.flatMap { name ->
            app.assets.open("codes/$name").bufferedReader().readLines().filter { it.startsWith("#") }.map { it.drop(1) }
        }
        assertEquals(8584, codes.toSet().size)
        assertEquals(emptyList<String>(), codes.filter { CodeLibrary.find(it)?.description.isNullOrBlank() })
        assertTrue("no chassis or body codes, see CodeLibrary", codes.all { it[0] in "PU" })
    }

    @Test
    fun aCodeWithoutOurOwnTextGetsItsStandardName() {
        assertEquals("Standard name: Generator Inverter Performance.", DtcGuide.explain("P0A7A").meaning)
        assertTrue("airbags or comfort" in DtcGuide.explain("B0116").meaning)
    }

    @Test
    fun theCardShowsCausesAndOpensTheLongText() {
        compose.setContent { MaterialTheme { FaultCard(Fault("P0420", FaultStatus.CONFIRMED), emptyList()) } }
        compose.onNodeWithText("The catalytic converter works below its limit.").assertExists()
        compose.onNodeWithText("oxygen storage", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Likely causes and signs").performClick()
        compose.onAllNodesWithText("Causes: ", substring = true).onFirst().assertExists()
        compose.onNodeWithText("What you may notice").assertExists()
        compose.onNodeWithText(CodeLibrary.NOTE).assertExists()
        compose.onNodeWithText("oxygen storage", substring = true).assertExists()
    }
}
