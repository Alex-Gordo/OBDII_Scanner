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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DesignScreenHost(look: DesignLook, screen: DesignScreen) {
    MaterialTheme(colorScheme = look.colors, typography = look.typography, shapes = look.shapes) {
        Surface(Modifier.fillMaxSize(), color = look.colors.background) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text(look.direction.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = look.accent)
                Text(screen.title, style = MaterialTheme.typography.headlineMedium)
                Text("IS 300h · demo data", style = MaterialTheme.typography.bodyMedium, color = look.colors.secondary)
                Spacer(Modifier.height(12.dp))
                when (screen) {
                    DesignScreen.DASHBOARD -> Dashboard(look)
                    DesignScreen.OVERVIEW -> Overview(look)
                    DesignScreen.BATTERY -> Battery(look)
                    DesignScreen.AUDIO -> Audio(look)
                    DesignScreen.ALERTS -> Alerts(look)
                }
                Spacer(Modifier.weight(1f))
                Nav(look, screen)
            }
        }
    }
}

@Composable
internal fun Hero(look: DesignLook, label: String, value: String, modifier: Modifier, big: Boolean) {
    Column(
        modifier
            .background(look.colors.surface, MaterialTheme.shapes.large)
            .padding(14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = look.colors.secondary)
        Text(value, fontSize = if (big) 48.sp else 36.sp, color = look.accent, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
internal fun Metric(look: DesignLook, label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(look.colors.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = look.accent, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Nav(look: DesignLook, screen: DesignScreen) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("Dash", "Hyb", "HV", "Audio", "More").forEach { item ->
            val selected = when (screen) {
                DesignScreen.DASHBOARD -> item == "Dash"
                DesignScreen.OVERVIEW -> item == "Hyb"
                DesignScreen.BATTERY -> item == "HV"
                DesignScreen.AUDIO -> item == "Audio"
                DesignScreen.ALERTS -> item == "More"
            }
            Text(
                item,
                color = if (selected) look.accent else look.colors.secondary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
