package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.rememberLast
import dev.is300h.obd.sensors.SensorBoard
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.fadeEdge

/** Every value the app can read from this car, coloured where a limit is known. */
@Composable
internal fun SensorsScreen(state: ObdUiState, onFaults: () -> Unit) {
    val places = rememberLast(state.connectedName, state.hybrid.temperaturesC.map { it.name }.ifEmpty { null }).orEmpty()
    val board = remember(state.live, state.hybrid, state.checks, state.lastDtcs, state.dtcsIncomplete, state.alertSettings) {
        SensorBoard(
            state.live, state.hybrid, state.checks.sensors, state.checks.lightOn,
            state.lastDtcs.takeIf { state.checks.codesRead }, state.dtcsIncomplete, state.alertSettings, state.profile.hybridSupported,
            state.profile.engineReads, places,
        )
    }
    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().fadeEdge { list.canScrollForward }, list, contentPadding = PaddingValues(bottom = 16.dp)) {
        if (state.connectedName == null) {
            item { Text("Connect to a car first. The demo adapter on the Connect page works too.") }
            return@LazyColumn
        }
        item { SensorSummary(board) }
        if (state.checks.lightOn == true) {
            item { DialButton("Why is the light on?", onFaults, Modifier.fillMaxWidth().padding(top = 10.dp), icon = LfaIcon.ENGINE) }
        }
        board.sections.forEach { section ->
            item(key = section.title) {
                SectionTitle(section.title)
                section.note?.let { Hint(it) }
                Spacer(Modifier.height(8.dp))
            }
            itemsIndexed(section.rows, key = { _, row -> "${section.title}/${row.name}" }) { i, row ->
                SensorLine(row, first = i == 0, last = i == section.rows.lastIndex)
            }
        }
        item { SectionTitle("What your car offers") }
        item { OfferText(state.checks.sensors) }
        item {
            Hint(
                "The limits are general figures or come from owners, not from Lexus. The hybrid readings are community-sourced " +
                    "and not verified on these cars. A value without a colour has no limit that is known to be right.",
            )
        }
    }
}

@Composable
private fun OfferText(scan: SensorScan) {
    val text = when {
        !scan.asked -> "Asking the car which standard readings it has…"
        scan.supported.isEmpty() -> "The car did not say which standard readings it has, so the extra ones are not shown."
        else -> {
            val missing = StandardSensors.ALL.filter { it.pid !in scan.supported }.joinToString { it.name }
            val unknown = StandardSensors.undecoded(scan.supported).joinToString("\n") { pid ->
                "01${Fmt.hexByte(pid)}: " + when (val bytes = scan.raw[pid]) {
                    null -> "not read yet"
                    "" -> "no answer"
                    else -> bytes
                }
            }
            listOfNotNull(
                "Not offered by this car: $missing.".takeIf { missing.isNotEmpty() },
                "Offered, but this app cannot decode it yet (raw bytes, read once):\n$unknown".takeIf { unknown.isNotEmpty() },
            ).joinToString("\n\n").ifEmpty { "This app shows every standard reading that the car offers." }
        }
    }
    Hint(text)
}
