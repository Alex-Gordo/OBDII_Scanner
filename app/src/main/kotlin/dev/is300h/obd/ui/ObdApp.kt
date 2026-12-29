package dev.is300h.obd.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.is300h.obd.ui.screens.ClassicScreens

@Composable
fun ObdApp(viewModel: ObdViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The app opens on the dial, or on a page if that is switched off. Back or "Dial" returns to the dial.
    var visitingClassic by rememberSaveable { mutableStateOf(!state.lfaCluster) }
    // Back leads to the dial if the app opens on it, or if the pages were reached from it.
    var fromDial by rememberSaveable { mutableStateOf(state.lfaCluster) }
    var returnOnConnect by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.connectedName) {
        if (state.connectedName != null && returnOnConnect) {
            returnOnConnect = false
            visitingClassic = false
        }
    }
    fun visit(screen: AppScreen) {
        viewModel.setScreen(screen)
        returnOnConnect = false
        visitingClassic = true
    }
    val onDial = !visitingClassic
    // The page behind the dial stays open for the runtime. All sensors reads many values, which would slow the dial.
    LaunchedEffect(onDial, state.screen) {
        if (onDial && state.screen == AppScreen.SENSORS) viewModel.setScreen(if (state.profile.hybridSupported) AppScreen.OVERVIEW else AppScreen.TRIP)
    }
    SystemBars()
    if (onDial) {
        fromDial = true
        LfaHost(
            state,
            viewModel,
            onPage = ::visit,
            onConnect = {
                viewModel.setScreen(AppScreen.CONNECT)
                returnOnConnect = state.connectedName == null
                visitingClassic = true
            },
            onSettings = { visit(AppScreen.SETTINGS) },
            onBatteryTest = { visit(AppScreen.HEALTH) },
            onFaultCheck = { visit(AppScreen.FAULTS) },
            onAudio = { visit(AppScreen.AUDIO) },
            onStats = { visit(AppScreen.STATS) },
            onSensors = { visit(AppScreen.SENSORS) },
            onCarTest = { visit(AppScreen.CARTEST) },
        )
        return
    }
    BackHandler(enabled = fromDial || state.lfaCluster) { visitingClassic = false }
    EngineDriveFeed(state, viewModel)
    ClassicScreens(state, viewModel, onDial = { visitingClassic = false })
}
