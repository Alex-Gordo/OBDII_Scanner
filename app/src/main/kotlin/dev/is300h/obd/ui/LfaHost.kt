package dev.is300h.obd.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.is300h.obd.R
import dev.is300h.obd.cluster.LfaStartup
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.LocalClusterFont

private val ClusterFont = FontFamily(Font(R.font.saira_display, FontWeight.Bold))

/** The dial on a phone: feeds it live or demo values, moves it, and opens its menus. */
@Composable
fun LfaHost(
    state: ObdUiState,
    viewModel: ObdViewModel,
    onPage: (AppScreen) -> Unit,
    onConnect: () -> Unit,
    onSettings: () -> Unit,
    onBatteryTest: () -> Unit,
    onFaultCheck: () -> Unit,
    onAudio: () -> Unit,
    onStats: () -> Unit,
    onSensors: () -> Unit,
    onCarTest: () -> Unit,
) {
    var menu by rememberSaveable { mutableStateOf(ClusterMenu.DASHBOARD) }
    // After a lost link the dial must read "—", not a made-up drive.
    val demo = !state.hadCar
    val startup by rememberStartup(viewModel)
    val slide by rememberMenuSlide(menu)
    val clock by rememberClock()
    val seconds by rememberDemoSeconds(demo)

    val base = (if (demo) demoReading(seconds).withOwnSound(state) else liveReading(state, clock)).copy(clock = clock, date = deviceDate(clock))
    val reading = state.engineDemoRpm?.let { base.copy(rpm = it, rpmKnown = true) } ?: base
    val geared = state.engineGearsPlaying && startup >= 1f
    val needle = rememberNeedle(LfaStartup.needleRpm(startup, reading.rpm), if (geared) viewModel::simulatedRev else null)
    LaunchedEffect(menu, state.connectedName) {
        // A classic screen visited earlier may have stopped the motor speed readings. This restarts them.
        val wanted = menu == ClusterMenu.HYBRID && state.connectedName != null && state.profile.hybridSupported
        if (wanted) viewModel.setScreen(AppScreen.HYBRID)
    }
    EngineSoundFeed(reading, state, viewModel)
    if (state.dialNeedsScreen) KeepScreenOn()
    BackHandler(enabled = menu != ClusterMenu.DASHBOARD) { menu = ClusterMenu.DASHBOARD }

    CompositionLocalProvider(LocalClusterFont provides ClusterFont) {
        // The same tabs as on every page, at the same place, so the dial needs no menu button.
        WithTabs(onDial = { menu = ClusterMenu.DASHBOARD }, onPage = onPage) { LfaCluster(
            reading = withGear(reading, state, needle.gear),
            pose = ClusterPose(startup, slide, menu, state.lfaSport, soundStatus(state, reading), state.dialInfo),
            needle = needle,
            modifier = Modifier.fillMaxSize(),
            actions = ClusterActions(
                onMenu = { menu = it },
                onConnect = onConnect,
                onSettings = onSettings,
                onBatteryTest = onBatteryTest,
                onFaultCheck = onFaultCheck,
                onAudio = onAudio,
                onStats = onStats,
                onSensors = onSensors,
                onCarTest = onCarTest,
                onSport = viewModel::setLfaSport,
                onInfo = viewModel::setDialInfo,
                onSound = viewModel::setEngineSound,
                settingsExtra = {
                    EngineSoundPanel(state, viewModel)
                },
            ),
        ) }
    }
}
