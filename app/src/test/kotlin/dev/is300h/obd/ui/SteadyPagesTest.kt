package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.ui.screens.ChosenScreen
import dev.is300h.obd.ui.theme.DialTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** New readings may change the numbers, but nothing else on the page may move. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = LexusObdApp::class)
class SteadyPagesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "w411dp-h914dp")
    fun phone() = nothingMoves()

    @Test
    @Config(qualifiers = "w914dp-h411dp-land")
    fun onItsSide() = nothingMoves()

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 1.3f)
    fun smallPhoneWithLargeText() = nothingMoves()

    private fun nothingMoves() {
        val viewModel = ObdViewModel(RuntimeEnvironment.getApplication())
        var shown by mutableStateOf(DriveFrames.all.first())
        compose.setContent { DialTheme { Box(Modifier.padding(horizontal = 16.dp).wrapContentHeight(Alignment.Top, unbounded = true).height(5_000.dp)) { ChosenScreen(shown, viewModel) {} } } }
        val moved = mutableListOf<String>()
        for (page in listOf(AppScreen.OVERVIEW, AppScreen.HYBRID, AppScreen.TRIP, AppScreen.SENSORS, AppScreen.BATTERY12V)) {
            fun play() = DriveFrames.all.map {
                shown = it.copy(screen = page)
                lines()
            }
            // Something new may take its place once, when the car reports it for the first time.
            play()
            val frames = play()
            moved += frames.drop(1).flatMap { moves(frames.first(), it) }.distinct().map { "$page: $it" }
        }
        assertEquals("These moved:\n" + moved.joinToString("\n"), 0, moved.size)
    }

    private fun lines(): List<Line> {
        compose.waitForIdle()
        return compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
            .map { Line(it.config[SemanticsProperties.Text].joinToString(), it.positionInRoot, it.positionInRoot.x + it.size.width) }
    }
}
