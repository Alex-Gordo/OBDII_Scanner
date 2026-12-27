package dev.is300h.obd.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Round2Host(look: Round2Look, screen: Round2Screen, landscape: Boolean = false) {
    Column(
        Modifier.fillMaxSize().background(look.background).padding(12.dp),
    ) {
        Text(look.direction.title.uppercase(), color = look.accent, fontFamily = look.font, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(if (landscape) "Dashboard · landscape" else screen.title, color = look.text, fontFamily = look.font, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("IS 300h · ${Round2Data.engineState} · demo", color = look.muted, fontFamily = look.font, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        if (landscape || screen == Round2Screen.DASHBOARD) {
            if (landscape) LandscapeDash(look) else Dashboard(look)
        } else {
            when (screen) {
                Round2Screen.OVERVIEW -> Overview(look)
                Round2Screen.BATTERY -> Battery(look)
                Round2Screen.AUDIO -> Audio(look)
                Round2Screen.ALERTS -> Alerts(look)
                Round2Screen.DASHBOARD -> Dashboard(look)
            }
        }
    }
}

@Composable
internal fun Metric(look: Round2Look, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).background(look.surface, RoundedCornerShape(look.radius)).padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = look.muted, fontFamily = look.font, fontSize = 13.sp)
        Text(value, color = look.text, fontFamily = look.font, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
