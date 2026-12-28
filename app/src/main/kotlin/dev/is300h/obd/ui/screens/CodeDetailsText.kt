package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.alerts.CodeDetails
import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.MenuLink
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver

/** The general description of a code: causes and signs first, the long text only on request. */
@Composable
internal fun CodeDetailsText(details: CodeDetails) {
    var open by rememberSaveable(details.title) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        details.causes.groupBy { it.likelihood }.forEach { (likelihood, causes) ->
            Text("Causes: ${likelihood.replaceFirstChar { it.lowercase() }}", color = Muted, fontSize = 12.sp)
            causes.forEach { Bullet(it.text) }
        }
        if (details.symptoms.isNotEmpty()) {
            Text("What you may notice", color = Muted, fontSize = 12.sp)
            details.symptoms.forEach { Bullet(it) }
        }
        MenuLink(if (open) "Show less" else "More about this code", { open = !open })
        if (open) {
            Hint("Standard name: ${details.title}")
            Text(details.description, color = Silver, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Hint(CodeLibrary.NOTE)
    }
}

@Composable
private fun Bullet(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("•", color = Ice, fontSize = 14.sp)
    Text(text, color = Silver, fontSize = 14.sp, lineHeight = 19.sp)
}
