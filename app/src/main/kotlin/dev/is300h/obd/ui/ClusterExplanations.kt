package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertAdvice
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertGuide
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthStory
import dev.is300h.obd.lfa.ClusterAlert
import dev.is300h.obd.lfa.ClusterHealth
import dev.is300h.obd.lfa.UrgentNotice
import dev.is300h.obd.pid.Mode01Decoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Alerts for the dial. The engine repeats an alert while its cause lasts, so repeats become one
 * line. A lamp that is lit by the live value alone gets a line too, so it never lacks a reason.
 */
internal fun liveAlerts(state: ObdUiState): List<ClusterAlert> {
    val hotNow = state.live.coolantC?.takeIf { it >= AlertGuide.COOLANT_HOT_C }
    // While the engine is hot, its live line replaces the logged one.
    val past = state.alerts.filterNot { hotNow != null && it.kind == AlertKind.COOLANT }
    val logged = past.groupBy { it.kind to it.code }.values.map { repeats ->
        val latest = repeats.maxBy(AlertEvent::timestampMs)
        val times = if (repeats.size > 1) ", at least ${repeats.size} times on this connection" else ""
        line(latest, AlertGuide.explain(latest), "Last seen at ${time("HH:mm", latest.timestampMs)}$times")
    }
    val live = listOfNotNull(
        hotNow?.let {
            ClusterAlert(
                "HIGH", "Engine coolant hot", "Reading $it °C. The lamp lights from ${AlertGuide.COOLANT_HOT_C} °C.",
                AlertGuide.coolant.meaning, AlertGuide.coolant.action, "Happening now",
            )
        },
        // A code explains the light by itself.
        state.checks.lightOn?.takeIf { on -> on && state.alerts.none { it.kind == AlertKind.NEW_DTC } }?.let {
            val advice = AlertGuide.engineLight
            // The light is the last answer, so it outlives the connection. Live values do not.
            val answering = state.connectedName != null && state.live != Mode01Decoder.LiveSample()
            val seen = if (answering) "Happening now" else "On when the car last answered"
            ClusterAlert("HIGH", "Engine light on", "The car reports no code yet.", advice.meaning, advice.action, seen)
        },
        (state.live.controlModuleVoltage ?: state.hybrid.auxBatteryV)
            ?.takeIf { it < AlertGuide.TWELVE_VOLT_LAMP && state.alerts.none { alert -> alert.kind == AlertKind.TWELVE_VOLT } }
            ?.let {
                val detail = "Reading ${"%.2f".format(Locale.US, it)} V. The lamp lights below ${AlertGuide.TWELVE_VOLT_LAMP} V."
                val event = AlertEvent(AlertKind.TWELVE_VOLT, "12 V system low", detail, 0L)
                line(event, AlertGuide.explain(event), "Happening now")
            },
    )
    return live + logged
}

/** The most dangerous thing that is wrong right now, for the banner. */
internal fun liveUrgent(state: ObdUiState): UrgentNotice? =
    AlertRules.current(0L, state.live, state.hybrid, state.alertSettings).firstOrNull { it.urgent }
        ?.let { UrgentNotice(it.title, AlertGuide.glance(it.kind)) }

private fun line(event: AlertEvent, advice: AlertAdvice, seen: String): ClusterAlert {
    val high = event.urgent || event.kind == AlertKind.HV_TEMP || event.kind == AlertKind.NEW_DTC || event.kind == AlertKind.COOLANT
    val severity = if (high) "HIGH" else "WATCH"
    return ClusterAlert(severity, event.title, event.message, advice.meaning, advice.action, seen)
}

/** The latest test of this car model, also after the app restarts. */
internal fun liveHealth(state: ObdUiState): ClusterHealth? {
    fun fits(report: BatteryHealthReport) = report.score != null && report.profileId == state.profile.id
    val report = state.lastHealth?.takeIf(::fits)
        ?: state.healthReports.filter(::fits).maxByOrNull { it.timestampMs }
        ?: return null
    val band = HealthStory.band(report) ?: return null
    val tested = if (report.demo) "simulated by the demo adapter" else "tested ${time("d MMM yyyy", report.timestampMs)}"
    return ClusterHealth(report.score ?: return null, band, HealthStory.losses(report), tested)
}

internal fun time(pattern: String, ms: Long): String = SimpleDateFormat(pattern, Locale.US).format(Date(ms))
