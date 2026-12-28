package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp

/** Portrait: the page beside the dial, under its name. */
@Composable
internal fun QuickPage(reading: ClusterReading, menu: ClusterMenu, sport: Boolean, actions: ClusterActions, modifier: Modifier) {
    Column(modifier.drawBehind { drawPanel(landscape = false) }.padding(top = 14.dp)) {
        QuickHeader(menu, actions)
        // A new page starts at its top.
        key(menu) {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)) {
                MenuBody(reading, menu, sport, actions, portrait = true)
            }
        }
    }
}
