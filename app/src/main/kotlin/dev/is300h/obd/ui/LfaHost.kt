package dev.is300h.obd.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** Dial colours for the standard buttons and sliders inside the menu. */
private val DialColors = darkColorScheme(primary = Color(0xFF63C3F5), onPrimary = Color(0xFF06131B))

/** The dial on a phone: feeds it live or demo values, moves it, and opens its menus. */
@Composable
fun LfaHost(state: ObdUiState, viewModel: ObdViewModel, onConnect: () -> Unit, onClassic: () -> Unit) {
    var menu by rememberSaveable { mutableStateOf(ClusterMenu.DASHBOARD) }
    // The demo stops for good once an adapter has connected. After a lost link the dial
    // must read "—", not a made-up drive.
    var demoDrive by rememberSaveable { mutableStateOf(state.connectedName == null) }
    LaunchedEffect(state.connectedName) {
        if (state.connectedName != null) demoDrive = false
    }
    val demo = demoDrive && state.connectedName == null
    val startup by rememberStartup(viewModel)
    val slide by rememberMenuSlide(menu)
    val clock by rememberClock()
    val seconds by rememberDemoSeconds(demo)

    val base = if (demo) demoReading(seconds) else liveReading(state, clock)
    val reading = state.engineDemoRpm?.let { base.copy(rpm = it, rpmKnown = true) } ?: base
    val needle = rememberNeedle(LfaStartup.needleRpm(startup, reading.rpm))
    LaunchedEffect(menu, state.connectedName) {
        // Motor speeds are only read from the car while the hybrid screen asks for them.
        val wanted = menu == ClusterMenu.HYBRID && state.connectedName != null && state.profile.hybridSupported
        if (wanted) viewModel.setScreen(AppScreen.HYBRID)
    }
    EngineSoundFeed(reading, state, viewModel)
    BackHandler(enabled = menu != ClusterMenu.DASHBOARD) { menu = ClusterMenu.DASHBOARD }

    CompositionLocalProvider(LocalClusterFont provides ClusterFont) {
        LfaCluster(
            reading = reading,
            pose = ClusterPose(startup, slide, menu, state.lfaSport),
            needle = needle,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .swipeMenus(menu) { menu = it },
            actions = ClusterActions(
                onMenu = { menu = it },
                onConnect = onConnect,
                onClassic = onClassic,
                onSport = viewModel::setLfaSport,
                settingsExtra = {
                    MaterialTheme(DialColors) { EngineSoundPanel(state = state, viewModel = viewModel, dark = true) }
                },
            ),
        )
    }
}
