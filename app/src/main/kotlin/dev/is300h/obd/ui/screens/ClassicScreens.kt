package dev.is300h.obd.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.drawPanel
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The pages behind the dial: a header, the chosen page on a panel like the dial's menu, and the tabs. */
@Composable
internal fun ClassicScreens(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    // Back from a tool returns to the screen it was picked from. A tool opened from the dial goes back to the dial.
    var pickedTool by rememberSaveable { mutableStateOf<AppScreen?>(null) }
    var pickedFrom by rememberSaveable { mutableStateOf(AppScreen.MORE) }
    BackHandler(enabled = pickedTool == state.screen) { viewModel.setScreen(pickedFrom) }
    val back = {
        if (pickedTool == state.screen) viewModel.setScreen(pickedFrom) else if (state.lfaCluster) onDial() else viewModel.setScreen(AppScreen.MORE)
    }
    // The bars would take the little room that the keyboard leaves, on a phone on its side almost all of it.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val low = LocalConfiguration.current.screenHeightDp < 480
    val title: @Composable (Modifier) -> Unit = { PageTitle(state.screen.title, state.status, back.takeIf { state.screen.isTool }, it) }
    Row(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (low && !typing) ClassicRail(state.screen, viewModel::setScreen)
        Column(Modifier.weight(1f)) {
            if (low && !typing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    title(Modifier.weight(1f))
                    ClassicHeader(state, viewModel, onDial, Modifier, wordmark = false)
                }
            } else if (!low) {
                ClassicHeader(state, viewModel, onDial, Modifier.fillMaxWidth())
            }
            Column(Modifier.weight(1f).fillMaxWidth().drawBehind { drawPanel(landscape = false) }) {
                if (!low) title(Modifier.padding(top = 18.dp, bottom = 6.dp))
                Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).padding(top = if (low) 18.dp else 4.dp)) {
                    ChosenScreen(state, viewModel, onTool = {
                        pickedFrom = state.screen
                        pickedTool = it
                        viewModel.setScreen(it)
                    })
                }
            }
            if (!low && !typing) ClassicTabs(state.screen, viewModel::setScreen)
        }
    }
}
