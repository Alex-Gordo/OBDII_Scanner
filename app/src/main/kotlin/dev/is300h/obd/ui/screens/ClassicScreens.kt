package dev.is300h.obd.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The classic screens: a title bar, the menu at the bottom, and the chosen screen between them. */
@Composable
internal fun ClassicScreens(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    // Back from a tool returns to the screen it was picked from. A tool opened from the dial goes back to the dial.
    var pickedTool by rememberSaveable { mutableStateOf<AppScreen?>(null) }
    var pickedFrom by rememberSaveable { mutableStateOf(AppScreen.MORE) }
    BackHandler(enabled = pickedTool == state.screen) { viewModel.setScreen(pickedFrom) }
    // The bars would take the little room that the keyboard leaves, on a phone on its side almost all of it.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val lowScreen = LocalConfiguration.current.screenHeightDp < 480
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { if (!typing || !lowScreen) ClassicTopBar(state, viewModel, onDial) },
        bottomBar = { if (!typing) ClassicMenu(state, viewModel) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Text(state.status, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            ChosenScreen(state, viewModel, onTool = {
                pickedFrom = state.screen
                pickedTool = it
                viewModel.setScreen(it)
            })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassicTopBar(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    TopAppBar(
        title = { Text("OBDII Scanner") },
        actions = {
            if (state.lfaCluster) {
                TextButton(onClick = onDial) { Text("Dial") }
            }
            if (state.connectedName != null) {
                TextButton(onClick = viewModel::disconnect) { Text("Disconnect") }
            } else if (state.connecting || (state.linkLost && (state.autoStart || state.checks.carTest.running))) {
                TextButton(onClick = viewModel::disconnect) { Text("Cancel") }
            }
        },
    )
}
