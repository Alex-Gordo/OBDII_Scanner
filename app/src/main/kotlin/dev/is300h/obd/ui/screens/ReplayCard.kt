package dev.is300h.obd.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle

/** Plays a recorded drive back in the app, also one from another phone. */
@Composable
internal fun ReplayCard(state: ObdUiState, viewModel: ObdViewModel) {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel.replay::start) }
    SectionTitle("Replay a drive")
    if (state.replay) {
        Text("A recorded drive is playing. The dial and all pages show its values.")
        DialButton("Stop the replay", viewModel::disconnect, main = true)
        return
    }
    Text("Shows a recorded drive in the whole app, without a car. It starts shortly before the car moves, and it disconnects the adapter.")
    // Mail and chat apps save a text file under many types, so any file can be picked.
    DialButton("Open a recording", { pick.launch(arrayOf("*/*")) })
    Hint("A replay is never saved as a trip. A recording has no fault codes. Values change less often than on a real drive, and those that were only asked while parked are missing later.")
}
