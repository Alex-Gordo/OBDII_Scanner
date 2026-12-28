package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.selftest.MisfireCount
import dev.is300h.obd.selftest.MonitorState
import dev.is300h.obd.selftest.SelfTestReport
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.StatusTag
import kotlinx.coroutines.flow.first

/** Early engine warnings: misfires per cylinder, and how the car's own self-tests went. */
@Composable
internal fun SelfTestScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val checks = state.checks
    Page {
        Text("The car tests its own parts while you drive. This shows its latest results, which can change before the engine light comes on.")
        DialButton(if (checks.readingSelfTests) "Asking the car…" else if (checks.selfTests == null) "Check now" else "Check again", viewModel.selfTests::check, Modifier.fillMaxWidth(), main = checks.selfTests == null, enabled = state.connectedName != null && !checks.readingSelfTests)
        if (state.connectedName == null) Text("Connect to a car first.")
        checks.selfTests?.let { SelfTestAnswer(it) }
    }
}

@Composable
private fun SelfTestAnswer(report: SelfTestReport) {
    Text(report.headline, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    Hint((if (report.demo) "Demo car, simulated · " else "") + "Checked ${reportTime(report.timestampMs)}")
    if (report.misfires.isNotEmpty()) MisfireCard(report.misfires)
    if (report.tests.isNotEmpty()) SectionTitle("Self-tests")
    // One line for each part, with the numbers only where they need attention.
    report.tests.groupBy { it.name }.forEach { (name, results) ->
        val worst = results.first()
        TestLine(name, worst.state)
        if (worst.state <= MonitorState.CLOSE) Hint("Measured ${worst.measured}, allowed ${worst.allowed}")
    }
    if (report.unread.isNotEmpty()) Hint("Could not be read: ${report.unreadNames.joinToString("; ")}.")
    if (!report.answered) {
        Text("Some cars do not offer them. The engine light still warns as usual. Try once more with the ignition on.")
    } else {
        Hint(
            "A result outside its limits is worth a visit to the workshop, even without a light. " +
                "One bad result can be a fluke, so check again after a few drives. Clearing codes also erases these results.",
        )
    }
}

@Composable
private fun MisfireCard(misfires: List<MisfireCount>) = PanelCard {
    SectionTitle("Misfires")
    misfires.forEach {
        ValueRows(listOf(it.label to "${it.thisDrive ?: "—"} this drive · ${it.average ?: "—"} on average"))
        if (it.overLimit) Text("More than the car allows", color = MaterialTheme.colorScheme.error)
    }
    Hint(
        "A misfire is fuel that did not burn. A few now and then can be normal. If one cylinder keeps counting, " +
            "have its spark plug and ignition coil checked. The average covers the last ten drives.",
    )
}

/** One part of the car, with the verdict of its worst test. */
@Composable
private fun TestLine(name: String, state: MonitorState) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(name, Modifier.weight(1f))
    val tint = when (state) {
        MonitorState.FAILED -> Hot
        MonitorState.CLOSE -> Amber
        MonitorState.PASSED -> EvGreen
        MonitorState.NO_RESULT -> Muted
    }
    StatusTag(state.title, tint)
}
