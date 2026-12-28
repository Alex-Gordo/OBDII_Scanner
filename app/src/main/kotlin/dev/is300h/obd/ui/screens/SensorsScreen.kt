package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.sensors.SensorBoard
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.ui.ObdUiState

/** Every value the app can read from this car, coloured where a limit is known. */
@Composable
internal fun SensorsScreen(state: ObdUiState) {
    val small = MaterialTheme.typography.bodySmall
    val board = remember(state.live, state.hybrid, state.checks, state.lastDtcs, state.dtcsIncomplete, state.alertSettings) {
        SensorBoard(
            state.live, state.hybrid, state.checks.sensors, state.checks.lightOn,
            state.lastDtcs.takeIf { state.checks.codesRead }, state.dtcsIncomplete, state.alertSettings, state.profile.hybridSupported,
            state.profile.engineReads,
        )
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("All sensors", style = MaterialTheme.typography.titleMedium) }
        if (state.connectedName == null) {
            item { Text("Connect to a car first. The demo adapter on the Link screen works too.") }
            return@LazyColumn
        }
        item { SensorSummary(board) }
        board.sections.forEach { section ->
            item(key = section.title) {
                Text(section.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                section.note?.let { Text(it, style = small) }
            }
            items(section.rows, key = { "${section.title}/${it.name}" }) { SensorLine(it) }
        }
        item { Text("What your car offers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() }) }
        item { OfferText(state.checks.sensors) }
        item {
            Text(
                "The limits are general figures or come from owners, not from Lexus. The hybrid readings are community-sourced " +
                    "and not verified on these cars. A value without a colour has no limit that is known to be right.",
                style = small,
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
    Text(text, style = MaterialTheme.typography.bodySmall)
}
