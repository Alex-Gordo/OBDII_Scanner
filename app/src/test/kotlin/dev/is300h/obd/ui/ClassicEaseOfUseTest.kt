package dev.is300h.obd.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The classic screens on a normal phone, on a small one with large text, and on its side. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ClassicEaseOfUseTest : AppUiTest() {
    private fun SemanticsNode.name() = config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ")

    private fun checkScreen(where: String) {
        val screenWidth = compose.activity.window.decorView.width
        val min = 24f * compose.density.density
        compose.controls().forEach { control ->
            assertTrue("a control in $where has no name", control.name().isNotBlank())
            assertTrue("${control.name()} in $where is only ${control.size.width} px wide", control.size.width >= min)
        }
        val texts = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
        compose.onAllNodes(texts, useUnmergedTree = true).fetchSemanticsNodes().forEach {
            assertTrue("${it.name()} in $where runs off the screen", it.positionInRoot.x + it.size.width <= screenWidth + 1)
        }
    }

    private fun checkEveryScreen() {
        for (screen in AppScreen.entries) {
            open(screen)
            checkScreen("$screen without a car")
        }
        open(AppScreen.CONNECT)
        connectDemo()
        runtime.cabinAdvice.runAudioDemo()
        waitFor { state.audioCurrent != null }
        for (screen in AppScreen.entries) {
            open(screen)
            checkScreen("$screen with the demo car")
        }
    }

    @Test
    fun aNormalPhone() = checkEveryScreen()

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun aSmallPhoneWithLargeText() = checkEveryScreen()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    fun aSmallPhoneOnItsSide() {
        checkEveryScreen()
        open(AppScreen.EXPLORER)
        runtime.explorer.start("7E2", "2181", null)
        waitFor { state.explorerSamples.isNotEmpty() }
        val sample = hasText("2181 ", substring = true)
        compose.onNode(hasScrollAction()).performScrollToNode(sample)
        compose.onAllNodes(sample)[0].assertIsDisplayed()
        runtime.explorer.stop()
        open(AppScreen.LOG)
        compose.onNodeWithText("Export yearly fuel CSV").assertExists()
    }
}
