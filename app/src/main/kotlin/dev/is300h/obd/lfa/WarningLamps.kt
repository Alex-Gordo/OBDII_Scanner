package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** 12 V, check engine, and coolant lamps. Dark until something is wrong. */
@Composable
internal fun WarningLamps(reading: ClusterReading, modifier: Modifier = Modifier) {
    val idle = Color(0xFF343B42)
    val lit = listOfNotNull(
        "12 volt battery".takeIf { reading.batteryLamp },
        "check engine".takeIf { reading.warnCheckEngine },
        "coolant".takeIf { reading.coolantLamp },
    )
    val spoken = if (lit.isEmpty()) "No warnings" else "Warning: ${lit.joinToString()}"
    Row(modifier.semantics { contentDescription = spoken }, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LfaGlyph(LfaIcon.CAR_BATTERY, if (reading.batteryLamp) Hot else idle, size = 24.dp)
        LfaGlyph(LfaIcon.ENGINE, if (reading.warnCheckEngine) Amber else idle, size = 24.dp)
        LfaGlyph(LfaIcon.COOLANT, if (reading.coolantLamp) Hot else idle, size = 24.dp)
    }
}
