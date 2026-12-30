package dev.is300h.obd.design

import dev.is300h.obd.alerts.AlertGuide
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.lfa.ClusterAlert
import dev.is300h.obd.lfa.ClusterAudio
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.UrgentNotice
import dev.is300h.obd.lfa.demoAlert
import kotlin.math.sin

/** A connected car that answered nothing: every value must read "—", never a demo number. */
internal fun noReplyReading() = ClusterReading(
    rpmKnown = false, speedKnown = false, coolantC = null, volts = null, soc = null, packKw = null, fuelRate = null,
    evShare = null, mg1Rpm = null, mg2Rpm = null, mg2Torque = null, hvTempC = null, blockMin = null, blockMax = null,
    blockDelta = null, health = null, blocks = emptyList(), tripKm = null, tripMin = null, consumption = null,
    avgKmh = null, fuelNow = null, tripCost = null, evKm = null,
    odometerKm = null, fuelPct = null, inverterC = null, gear = "—", demo = false,
    audio = ClusterAudio("Stage 1 · head unit", "Rock / metal"), alerts = emptyList(),
)

internal fun warningReading() = ClusterReading(
    rpm = 3600f,
    speedKmh = 64f,
    gear = "D",
    packKw = 12f,
    coolantC = 108f,
    volts = 11.7f,
    warnBattery = true,
    warnCheckEngine = true,
    warnCoolant = true,
    alerts = listOf(
        AlertGuide.coolant.let { ClusterAlert("HIGH", "Engine coolant hot", "Reading 108 °C. The lamp lights from 105 °C.", it.meaning, it.action, "Happening now") },
        demoAlert("HIGH", AlertKind.NEW_DTC, "New DTC P0420", "A diagnostic code appeared.", "P0420"),
        demoAlert("WATCH", AlertKind.TWELVE_VOLT, "12 V system low", "Reading 11.70 V (threshold 12.0 V)."),
    ),
)

internal fun urgentReading() = midReading().copy(
    demo = false,
    hvTempC = 52f,
    urgent = UrgentNotice("Hybrid battery overheating", AlertGuide.glance(AlertKind.HV_TEMP)),
)

internal fun driveReading(t: Float): ClusterReading {
    val u = ((t - 6.0f) / 3.0f).coerceIn(0f, 1f)
    val rpm = 1100f + 4700f * sin(u * Math.PI).toFloat()
    val speed = 40f + 42f * u
    return ClusterReading(rpm = rpm, speedKmh = speed, packKw = 6f + 12f * u, gear = "D")
}

internal fun idleReading() = ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f)

internal fun midReading() = ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f)

internal fun redlineReading() = ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f)
