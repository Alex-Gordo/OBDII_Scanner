package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.store.SavedCarTest
import dev.is300h.obd.ui.CarTestState
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

/** "Test my car": one button, one drive, one file. */
@Composable
internal fun CarTestScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val test = state.checks.carTest
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Test my car", style = MaterialTheme.typography.titleMedium)
        if (test.running) {
            CarTestProgress(test, onStop = viewModel.carTest::stop)
        } else {
            if (test.ended == null) CarTestStart(state, onStart = viewModel.carTest::start)
            test.ended?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            SavedTests(test, viewModel)
            // Sharing the finished test is the main thing to do, so this comes after it.
            if (test.ended != null) {
                OutlinedButton(onClick = viewModel.carTest::start, enabled = state.connectedName != null) { Text("Start a new test") }
            }
        }
        if (test.results.isNotEmpty()) CarTestAnswers(test)
    }
}

@Composable
private fun CarTestStart(state: ObdUiState, onStart: () -> Unit) {
    val connected = state.connectedName != null
    Text("Asks the car for every reading this app knows, and records the answers while you drive. One drive shows which readings your car has, and the file helps to check whether they are right. It only reads.")
    if (!connected) Text("Connect to a car first.", color = MaterialTheme.colorScheme.error)
    Button(onClick = onStart, enabled = connected) { Text("Start") }
    if (connected && !state.profile.hybridSupported) Text("This car profile is not a hybrid, so only standard readings are asked.")
    listOf(
        "Park, select P, and switch the car to READY. Then tap Start.",
        "Stay parked until this page says that you can drive. That takes a few minutes.",
        "Drive as usual for about 20 minutes: some town, some faster road, some braking. The screen can be off.",
        "Park, tap Stop, and share the file. If you forget, the test ends by itself after the drive.",
    ).forEachIndexed { index, step -> Text("${index + 1}. $step") }
}

@Composable
private fun SavedTests(test: CarTestState, viewModel: ObdViewModel) {
    if (test.saved.isEmpty()) return
    val context = LocalContext.current
    Text("Saved tests", style = MaterialTheme.typography.titleSmall)
    test.saved.forEachIndexed { index, saved ->
        Text(savedLine(saved))
        val share = { context.share(viewModel, saved.file, "text/plain", "Share car test") }
        if (index == 0) Button(onClick = share) { Text("Share the file") } else TextButton(onClick = share) { Text("Share this one") }
    }
    Text(
        "A file holds times, speeds, the odometer if the car reports it, and the car's raw answers. It holds no location and no chassis number.",
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun savedLine(saved: SavedCarTest): String =
    (if (saved.demo) "Demo car, simulated · " else "") + "${saved.carName} · ${reportTime(saved.startedMs)} · ${saved.sizeKb} KB"
