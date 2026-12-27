package dev.is300h.obd.lfa

import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertGuide
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.health.HealthBand
import dev.is300h.obd.health.ScoreLoss

/** One line in the alert list, with its explanation. */
data class ClusterAlert(
    val severity: String,
    val title: String,
    val detail: String,
    val meaning: String = "",
    val action: String = "",
    /** When it was last seen, and how often. */
    val seen: String = "",
)

/** The last battery test: its score, why it is not 100, and when it ran. */
data class ClusterHealth(val score: Int, val band: HealthBand, val losses: List<ScoreLoss>, val tested: String)

internal val DemoHealth = ClusterHealth(
    86,
    HealthBand.GOOD,
    listOf(ScoreLoss("Blocks differ while standing still", 5), ScoreLoss("Blocks differ while accelerating", 9)),
    "demo",
)

internal val DemoAlerts = listOf(demoAlert("HIGH", AlertKind.HV_TEMP, "HV battery temperature high", "Reading 46 °C. Warns from 45 °C."))

internal fun demoAlert(severity: String, kind: AlertKind, title: String, detail: String, code: String? = null): ClusterAlert {
    val advice = AlertGuide.explain(AlertEvent(kind, title, detail, 0L, code))
    return ClusterAlert(severity, title, detail, advice.meaning, advice.action, "Demo alert")
}
