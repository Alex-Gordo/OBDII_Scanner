package dev.is300h.obd.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.ModuleCodes
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle

/** Codes of the brakes and airbags, which do not switch the engine light on. */
@Composable
internal fun ModuleCodesCard(report: FaultReport) {
    if (report.notParked) Text(ModuleCodes.MOVING)
    if (report.modules.isEmpty()) return
    PanelCard {
        SectionTitle("Brakes and airbags")
        report.modules.forEach { module ->
            ValueRows(listOf(module.module.title to module.summary))
            module.notes().forEach { Text(it.text, color = if (it.urgent) Hot else Silver) }
        }
        Hint(ModuleCodes.NOTE)
    }
}
