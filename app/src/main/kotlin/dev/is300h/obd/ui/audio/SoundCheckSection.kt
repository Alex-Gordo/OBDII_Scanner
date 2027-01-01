package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.is300h.obd.audio.SoundNote
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Explained
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.Steps

/** One button that does the whole speaker check. */
@Composable
internal fun SoundCheckSection(state: ObdUiState, viewModel: ObdViewModel) {
    val withMic = rememberMicAction(viewModel::noMicrophoneForSoundCheck)
    val check = state.soundCheck
    SectionTitle("Speaker check")
    Steps(
        listOf(
            "Park, close the windows, and turn off the fan.",
            "Play the phone through the car's Bluetooth audio at a normal listening volume.",
            "Hold the phone where your head is when you drive. You will hear rising tones on the left, the right, and both.",
        ),
    )
    Text("Phone positions", color = Silver, fontSize = 15.sp)
    Choices(POSITIONS, check.positions) { if (!check.running) viewModel.setSoundCheckPositions(it) }
    Hint("More positions make the advice less dependent on one spot. Each takes about 10 seconds.")
    if (check.status.isNotEmpty()) {
        Text(check.status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = if (check.failed) Amber else Silver)
    }
    if (check.running) {
        DialButton("Stop", viewModel::stopSoundCheck, Modifier.fillMaxWidth(), main = true)
    } else {
        DialButton("Check my speakers", { withMic(viewModel::startSoundCheck) }, Modifier.fillMaxWidth(), main = true, enabled = !state.audioBusy)
        DialButton("Show a demo result", viewModel::runAudioDemo, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    }
}

/** What the last check found besides the tone. A tap explains each line. */
@Composable
internal fun SoundNotesSection(notes: List<SoundNote>) {
    if (notes.isEmpty()) return
    SectionTitle("What the check found")
    notes.forEach { note ->
        Explained(
            startOpen = note.warning,
            headline = {
                Hint(note.label)
                Text(note.value, color = if (note.warning) Amber else Silver, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            },
        ) { Hint(note.meaning) }
    }
}

private val POSITIONS = listOf(1 to "1", 3 to "3", 5 to "5")
