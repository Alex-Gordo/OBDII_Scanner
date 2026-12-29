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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.sensors.SensorStatus
import dev.is300h.obd.ui.energy.EnergySentences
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

    private class Line(val text: String, val at: Offset)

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
            .map { Line(it.config[SemanticsProperties.Text].joinToString(), it.positionInRoot) }
    }

    /** Labels and units must stay exactly where they are, and be there in every frame. */
    private fun moves(before: List<Line>, after: List<Line>): List<String> {
        val now = labels(after)
        return labels(before).flatMap { (text, places) ->
            val there = now[text] ?: return@flatMap listOf("'$text' goes away")
            // The engine speed has no unit while it says OFF.
            if (there.size != places.size) return@flatMap emptyList()
            places.zip(there).filter { (a, b) -> a != b }.map { (a, b) -> "'$text' ${if (a.y != b.y) "up or down" else "sideways"}" }
        }
    }

    /** Where every text without a number is. Values, verdicts and the sentences that name them are what may change. */
    private fun labels(lines: List<Line>) =
        lines.filter { it.text.isNotBlank() && (it.text.none(Char::isDigit) || name.matches(it.text)) && it.text !in changing }.groupBy({ it.text }, { it.at })
}

/** These have a number in their name. */
private val name = Regex("(MG|INVERTER |BATTERY )[0-9].*|Motor MG2")

private val changing = EnergySentences + SensorStatus.entries.map { it.label } + VoltageDiff.Band.entries.map(VoltageDiff::label) +
    listOf("—", "— kW", "OFF", "EV", "ELECTRIC", "ENGINE", "HYBRID", "CHARGING", "RECOVERING", "READY", "POWER", "GOING IN", "COMING OUT")
