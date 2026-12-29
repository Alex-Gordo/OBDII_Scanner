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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import dev.is300h.obd.ui.StatusNote
import dev.is300h.obd.ui.arrive
import dev.is300h.obd.ui.swipeTabs

/** The pages behind the dial: a header, the chosen page on a panel like the dial's menu, and the tabs. */
@Composable
internal fun ClassicScreens(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit) {
    // Back goes through the pages that were picked from one another. The first may come from the dial or a tab.
    var path by rememberSaveable { mutableStateOf(listOf<AppScreen>()) }
    val picked = path.size > 1 && path.last() == state.screen
    fun pick(screen: AppScreen) {
        path = (if (picked) path else listOf(state.screen)) + screen
        viewModel.setScreen(screen)
    }
    fun stepBack() {
        // A second quick press can arrive before the page is drawn again.
        if (path.size < 2) return
        path = path.dropLast(1)
        viewModel.setScreen(path.last())
    }
    BackHandler(enabled = picked) { stepBack() }
    val back = { if (picked) stepBack() else onDial() }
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
                Box(Modifier.weight(1f)) {
                    AnimatedContent(state.screen, transitionSpec = { pageChange() }, label = "page") { screen ->
                        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) { ChosenScreen(state.copy(screen = screen), viewModel, ::pick) }
                    }
                    StatusNote(state, Modifier.align(Alignment.BottomCenter))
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
