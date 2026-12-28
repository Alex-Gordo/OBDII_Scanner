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
    // The app opens on the dial. The classic screens are a visit: Back or "Dial" returns.
    var visitingClassic by rememberSaveable { mutableStateOf(false) }
    var returnOnConnect by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.connectedName) {
        if (state.connectedName != null && returnOnConnect) {
            returnOnConnect = false
            visitingClassic = false
        }
    }
    fun visit(screen: AppScreen?) {
        screen?.let(viewModel::setScreen)
        returnOnConnect = false
        visitingClassic = true
    }
    val onDial = state.lfaCluster && !visitingClassic
    SystemBars()
    if (onDial) {
        LfaHost(
            state,
            viewModel,
            onPage = ::visit,
            onConnect = {
                viewModel.setScreen(AppScreen.CONNECT)
                returnOnConnect = state.connectedName == null
                visitingClassic = true
            },
            onClassic = { visit(null) },
            onBatteryTest = { visit(AppScreen.HEALTH) },
            onFaultCheck = { visit(AppScreen.FAULTS) },
            onAudio = { visit(AppScreen.AUDIO) },
            onStats = { visit(AppScreen.STATS) },
            onSensors = { visit(AppScreen.SENSORS) },
            onCarTest = { visit(AppScreen.CARTEST) },
        )
        return
    }
    BackHandler(enabled = state.lfaCluster) { visitingClassic = false }
    EngineDriveFeed(state, viewModel)
    ClassicScreens(state, viewModel, onDial = { visitingClassic = false })
}
