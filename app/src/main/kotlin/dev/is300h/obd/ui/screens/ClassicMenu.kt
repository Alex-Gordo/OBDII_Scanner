package dev.is300h.obd.ui.screens

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The menu at the bottom of the classic screens. */
@Composable
internal fun ClassicMenu(state: ObdUiState, viewModel: ObdViewModel) {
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
