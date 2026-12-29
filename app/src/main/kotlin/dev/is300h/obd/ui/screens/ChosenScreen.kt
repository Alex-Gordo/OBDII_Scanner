package dev.is300h.obd.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.is300h.obd.service.ObdForegroundService
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.audio.AudioScreen

@Composable
internal fun ChosenScreen(state: ObdUiState, viewModel: ObdViewModel, onTool: (AppScreen) -> Unit) {
    val context = LocalContext.current
    when (state.screen) {
        AppScreen.CONNECT -> ConnectScreen(state, viewModel) {
            if (state.autoStart) ObdForegroundService.start(context)
        }
        AppScreen.OVERVIEW -> OverviewScreen(state, onSensors = { onTool(AppScreen.SENSORS) })
        AppScreen.HYBRID -> HybridScreen(state)
        AppScreen.TRIP -> TripScreen(state, viewModel, onStats = { onTool(AppScreen.STATS) })
        AppScreen.MORE -> MoreScreen(onTool)
        AppScreen.TERMINAL -> TerminalScreen(state, viewModel)
        AppScreen.LOG -> LogScreen(state, viewModel)
        AppScreen.HEALTH -> HealthScreen(state, viewModel)
        AppScreen.USEDCAR -> UsedCarScreen(state, viewModel)
        AppScreen.EXPLORER -> ExplorerScreen(state, viewModel)
        AppScreen.ALERTS -> AlertsScreen(state, viewModel) { onTool(AppScreen.FAULTS) }
        AppScreen.FAULTS -> FaultScreen(state, viewModel)
        AppScreen.SELFTESTS -> SelfTestScreen(state, viewModel)
        AppScreen.BATTERY12V -> StarterBatteryScreen(state)
        AppScreen.SETTINGS -> SettingsScreen(state, viewModel)
        AppScreen.AUDIO -> AudioScreen(state, viewModel)
        AppScreen.STATS -> StatsScreen(state)
        AppScreen.SENSORS -> SensorsScreen(state) { onTool(AppScreen.FAULTS) }
        AppScreen.CARTEST -> CarTestScreen(state, viewModel)
    }
}
