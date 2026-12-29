package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.Verdict
import dev.is300h.obd.ui.share

/** Why is the engine light on? The light, each code in plain words, and the moment it happened. */
@Composable
internal fun FaultScreen(state: ObdUiState, viewModel: ObdViewModel) = Page {
    val context = LocalContext.current
    val checks = state.checks
    checks.faults?.let { FaultVerdict(it) }
    Hint("Asks the car about its engine light, its trouble codes, and what was happening when a fault was stored. Nothing is cleared.")
    val report = checks.faults
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DialButton(
            if (checks.readingFaults) "Asking the car…" else if (report == null) "Check now" else "Check again",
            viewModel.faults::check,
            Modifier.weight(1f).fillMaxHeight(),
            enabled = state.connectedName != null && !checks.readingFaults,
            main = report == null,
        )
        if (report != null) {
            DialButton("Share for the workshop", {
                viewModel.faults.export()?.let { context.share(viewModel, it, "application/pdf", "Share fault report") }
            }, Modifier.weight(1f).fillMaxHeight())
        }
    }
    if (state.connectedName == null) Text("Connect to a car first.", color = Amber)
    report?.let { FaultAnswer(it) }
}

@Composable
private fun FaultVerdict(report: FaultReport) {
    val tint = if (report.lightOn == true) Amber else if (report.faults.isEmpty() && report.lightOn == false && !report.incomplete) EvGreen else Silver
    Verdict(LfaIcon.ENGINE, tint, report.headline, (if (report.demo) "Demo car, simulated · " else "") + "Checked ${reportTime(report.timestampMs)}")
}

@Composable
private fun FaultAnswer(report: FaultReport) {
    if (report.incomplete) Text(FaultReport.INCOMPLETE, color = Amber)
    report.faults.forEach { FaultCard(it, report.frames.filter { frame -> frame.code == it.code }) }
    // A frame can outlive its code, for example after the car dropped the code by itself.
    report.frames.filter { frame -> report.faults.none { it.code == frame.code } }.forEach { PanelCard { FrameValues(it) } }
    ModuleCodesCard(report)
    val history = report.history()
    if (history.isNotEmpty()) PanelCard { ValueRows(history) }
    report.unfinishedTests?.let { unfinished ->
        Hint(
            if (unfinished.isEmpty()) {
                "The car has finished all its self-tests since the codes were last cleared."
            } else {
                "Self-tests not finished: ${unfinished.joinToString()}. The car could still find a fault there. " +
                    "They finish during normal driving, and start over when codes are cleared."
            },
        )
    }
}
