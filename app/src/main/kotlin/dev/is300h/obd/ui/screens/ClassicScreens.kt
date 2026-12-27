package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The classic screens: a title bar, the menu at the bottom, and the chosen screen between them. */
@Composable
internal fun ClassicScreens(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    Scaffold(
        topBar = { ClassicTopBar(state, viewModel, onDial) },
        bottomBar = { ClassicMenu(state, viewModel) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Text(state.status, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            ChosenScreen(state, viewModel)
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
            } else if (state.connecting || (state.linkLost && state.autoStart)) {
                TextButton(onClick = viewModel::disconnect) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun ClassicMenu(state: ObdUiState, viewModel: ObdViewModel) {
    NavigationBar {
        listOf(
            AppScreen.CONNECT to "Link",
            AppScreen.DASHBOARD to "Dash",
            AppScreen.OVERVIEW to "Hyb",
            AppScreen.HYBRID to "HV",
            AppScreen.TRIP to "Trip",
            AppScreen.MORE to "More",
        ).forEach { (screen, label) ->
            NavigationBarItem(
                selected = state.screen == screen || (screen == AppScreen.MORE && state.screen.ordinal >= AppScreen.TERMINAL.ordinal),
                onClick = { viewModel.setScreen(screen) },
                icon = { Text(label.take(1)) },
                label = { Text(label) },
            )
        }
    }
}
