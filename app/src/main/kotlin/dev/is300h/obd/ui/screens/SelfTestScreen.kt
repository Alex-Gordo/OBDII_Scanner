package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.selftest.MisfireCount
import dev.is300h.obd.selftest.MonitorState
import dev.is300h.obd.selftest.SelfTestReport
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** Early engine warnings: misfires per cylinder, and how the car's own self-tests went. */
@Composable
internal fun SelfTestScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val checks = state.checks
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Early engine warnings", style = MaterialTheme.typography.titleMedium)
        Text("The car tests its own parts while you drive. This shows its latest results, which can change before the engine light comes on.")
        Button(onClick = viewModel.selfTests::check, enabled = state.connectedName != null && !checks.readingSelfTests) {
            Text(if (checks.readingSelfTests) "Asking the car…" else if (checks.selfTests == null) "Check now" else "Check again")
        }
        if (state.connectedName == null) Text("Connect to a car first.")
        checks.selfTests?.let { SelfTestAnswer(it) }
    }
}

@Composable
private fun SelfTestAnswer(report: SelfTestReport) {
    val small = MaterialTheme.typography.bodySmall
    Text(report.headline, style = MaterialTheme.typography.titleMedium)
    Text((if (report.demo) "Demo car, simulated · " else "") + "Checked ${reportTime(report.timestampMs)}", style = small)
    if (report.misfires.isNotEmpty()) MisfireCard(report.misfires)
    if (report.tests.isNotEmpty()) Text("Self-tests", style = MaterialTheme.typography.titleSmall)
    // One line for each part, with the numbers only where they need attention.
    report.tests.groupBy { it.name }.forEach { (name, results) ->
        val worst = results.first()
        ValueRows(listOf(name to worst.state.title))
        if (worst.state <= MonitorState.CLOSE) Text("Measured ${worst.measured}, allowed ${worst.allowed}", style = small)
    }
    if (report.unread.isNotEmpty()) Text("Could not be read: ${report.unreadNames.joinToString("; ")}.", style = small)
    if (!report.answered) {
        Text("Some cars do not offer them. The engine light still warns as usual. Try once more with the ignition on.")
    } else {
        Text(
            "A result outside its limits is worth a visit to the workshop, even without a light. " +
                "One bad result can be a fluke, so check again after a few drives. Clearing codes also erases these results.",
            style = small,
        )
    }
}

@Composable
private fun MisfireCard(misfires: List<MisfireCount>) = Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Misfires", style = MaterialTheme.typography.titleMedium)
        misfires.forEach {
            ValueRows(listOf(it.label to "${it.thisDrive ?: "—"} this drive · ${it.average ?: "—"} on average"))
            if (it.overLimit) Text("More than the car allows", color = MaterialTheme.colorScheme.error)
        }
        Text(
            "A misfire is fuel that did not burn. A few now and then can be normal. If one cylinder keeps counting, " +
                "have its spark plug and ignition coil checked. The average covers the last ten drives.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
