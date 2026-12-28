package dev.is300h.obd.ui.screens

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import dev.is300h.obd.ui.arrive
import dev.is300h.obd.ui.swipeTabs

/** The pages behind the dial: a header, the chosen page on a panel like the dial's menu, and the tabs. */
@Composable
internal fun ClassicScreens(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    // Back from a tool returns to the screen it was picked from. A tool opened from the dial goes back to the dial.
    var pickedTool by rememberSaveable { mutableStateOf<AppScreen?>(null) }
    var pickedFrom by rememberSaveable { mutableStateOf(AppScreen.MORE) }
    fun pick(screen: AppScreen) {
        pickedFrom = state.screen
        pickedTool = screen
        viewModel.setScreen(screen)
    }
    val picked = pickedTool == state.screen
    BackHandler(enabled = picked) { viewModel.setScreen(pickedFrom) }
    val back = { if (picked) viewModel.setScreen(pickedFrom) else onDial() }
    // The bars would take the little room that the keyboard leaves, on a phone on its side almost all of it.
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val low = LocalConfiguration.current.screenHeightDp < 480
    Row(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (low && !typing) ClassicRail(state.screen, onDial, viewModel::setScreen)
        Column(Modifier.weight(1f)) {
            Column(Modifier.weight(1f).fillMaxWidth().swipeTabs(state.screen, onDial, viewModel::setScreen).arrive(1).drawBehind { drawPanel(landscape = false) }) {
                if (!low || !typing) {
                    val leaves = state.screen.isTool || state.screen == AppScreen.CONNECT
                    PageHeader(state, back.takeIf { leaves }, { pick(AppScreen.CONNECT) }, Modifier.padding(top = 14.dp))
                }
                AnimatedContent(state.screen, Modifier.weight(1f), transitionSpec = { pageChange() }, label = "page") { screen ->
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) { ChosenScreen(state.copy(screen = screen), viewModel, ::pick) }
                }
            }
            if (!low && !typing) ClassicTabs(state.screen, onDial, viewModel::setScreen)
        }
    }
}

/** A page slides in from the side of its tab. */
private fun AnimatedContentTransitionScope<AppScreen>.pageChange(): ContentTransform {
    val side = if (targetState > initialState) 1 else -1
    return (slideInHorizontally(tween(320)) { it / 3 * side } + fadeIn(tween(320))) togetherWith
        (slideOutHorizontally(tween(320)) { -it / 3 * side } + fadeOut(tween(160)))
}
