package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import dev.is300h.obd.cartest.CarTestStep
import dev.is300h.obd.cartest.CarTestText
import dev.is300h.obd.cartest.ProbeOutcome
import dev.is300h.obd.cartest.ProbeResult
import dev.is300h.obd.ui.CarTestState

/** What to do now, in words that can be read at a glance. */
@Composable
internal fun CarTestProgress(test: CarTestState, onStop: () -> Unit) {
    val (title, text) = advice(test)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The button stays next to the headline, so it is on screen without scrolling.
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Button(onClick = onStop) { Text("Stop and save") }
            }
            Text(text)
            Text(
                (if (test.demo) "Demo car, simulated · " else "") + "${test.carName} · ${test.elapsedMs / 60_000} min · ${test.recorded} answers saved",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (test.step == CarTestStep.ASKING) KeepScreenOn()
}

/** A dark screen would hide the moment when the drive can begin. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

private fun advice(test: CarTestState): Pair<String, String> = when {
    test.linkLost -> "Adapter out of reach" to "The app connects again by itself and goes on. You need to do nothing."
    test.step == CarTestStep.NO_CAR -> "No answer from the car" to "Is it in READY? The test goes on by itself as soon as the car answers."
    test.step == CarTestStep.ASKING -> "Stay parked" to
        if (test.left == 0) "Asking the car what it has…" else "Asking the car everything once. ${test.left} questions left."
    test.step == CarTestStep.CATCHING_UP -> "Recording" to
        "Asking some of the ${test.left} open questions while the car stands still. Drive on whenever you want."
    test.step == CarTestStep.MOVING -> "Recording" to
        "${test.left} questions are left. The app asks them by itself the next time the car stands still. Leave the phone alone."
    test.step == CarTestStep.NO_SPEED -> "You can drive now" to
        "The answers are recorded. The car does not report its speed, so the app cannot tell that it stands still. It leaves out ${test.left} questions."
    test.step == CarTestStep.TOO_SLOW -> "You can drive now" to
        "The adapter is too slow for ${test.left} questions about the hybrid system and the engine. The app tries them again when the car stands still. The rest is recorded while you drive. Leave the phone alone; its screen can be off."
    else -> "You can drive now" to "Everything is asked. The answers are recorded while you drive. Leave the phone alone; its screen can be off."
}

/** What the car answered: a count for each control unit, and every question once the test is over. */
@Composable
internal fun CarTestAnswers(test: CarTestState) {
    val small = MaterialTheme.typography.bodySmall
    Text(CarTestText.headline(test.results), style = MaterialTheme.typography.titleMedium)
    if (!test.running) {
        Text("An answer shows that the reading exists, not that its value is right. No answer is normal for many of them.", style = small)
        val why = if (test.tooSlow) "They are about the hybrid system and the engine, and the adapter was too slow for them." else "The app asks new questions only while the car stands still."
        if (test.left > 0) Text("Not asked: ${test.left}. $why")
    }
    test.results.groupBy { it.probe.unit }.forEach { (unit, results) ->
        val answered = results.count { it.outcome == ProbeOutcome.ANSWERED }
        ValueRows(listOf("${unit.title} (${unit.requestId})" to "$answered of ${results.size}"))
        if (!test.running) results.sortedBy { it.outcome }.forEach { ProbeLine(it) }
    }
    Text(CarTestText.CREDIT, style = small)
}

@Composable
private fun ProbeLine(result: ProbeResult) = Column(Modifier.padding(start = 12.dp)) {
    ValueRows(listOf(result.probe.name to result.outcome.title))
    if (result.outcome != ProbeOutcome.SILENT) {
        Text("${result.probe.request}: ${result.detail}", style = MaterialTheme.typography.bodySmall)
    }
}
