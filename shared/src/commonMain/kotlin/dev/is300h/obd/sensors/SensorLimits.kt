package dev.is300h.obd.sensors

import dev.is300h.obd.alerts.AlertGuide
import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.alerts.DtcGuide
import dev.is300h.obd.battery.RestBand
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.sensors.SensorStatus.BAD
import dev.is300h.obd.sensors.SensorStatus.NO_LIMIT
import dev.is300h.obd.sensors.SensorStatus.OK
import dev.is300h.obd.sensors.SensorStatus.WATCH
import kotlin.math.abs

/** The verdicts of the "All sensors" page. It uses the limits of the alerts, so the two cannot disagree. */
object SensorLimits {
    /** From about 10 % a long-term fuel trim needs a look. A general rule, not a Lexus limit. See PIDS.md. */
    const val TRIM_WATCH_PCT = 10.0

    /** Above this, no usual charging voltage. */
    private const val CHARGING_MAX_V = 15.0

    fun coolant(celsius: Int) = Judgement(
        if (celsius >= AlertGuide.COOLANT_HOT_C) BAD else OK,
        "Too hot from ${AlertGuide.COOLANT_HOT_C} °C",
    )

    fun hybridBattery(celsius: Double, settings: AlertSettings): Judgement {
        val status = when {
            celsius >= AlertRules.HV_URGENT_C -> BAD
            celsius >= settings.hvTempC -> WATCH
            else -> OK
        }
        val watch = if (settings.hvTempC < AlertRules.HV_URGENT_C) "Warm from ${Fmt.fixed(settings.hvTempC, 0)} °C, too" else "Too"
        return Judgement(status, "$watch hot from ${Fmt.fixed(AlertRules.HV_URGENT_C, 0)} °C")
    }

    fun inverter(celsius: Double) = Judgement(
        if (celsius >= AlertRules.INVERTER_HOT_C) BAD else OK,
        "Too hot from ${Fmt.fixed(AlertRules.INVERTER_HOT_C, 0)} °C",
    )

    /** Between low and charging it depends on whether the car is in READY, which the app does not know. */
    fun twelveVolt(volts: Double, moving: Boolean, settings: AlertSettings): Judgement = when {
        volts < settings.twelveVoltLow ->
            Judgement(if (moving) BAD else WATCH, "Low below ${settings.twelveVoltLow} V")
        volts in RestBand.CHARGING_V..CHARGING_MAX_V -> Judgement(OK, "Being charged")
        volts > CHARGING_MAX_V -> Judgement(NO_LIMIT, "Higher than usual. About 13.5 to 14.5 V is normal in READY")
        else -> Judgement(NO_LIMIT, "Not being charged. In READY, about 13.5 to 14.5 V is normal")
    }

    /** The user can set the alert lower than the usual limits. A gap that sets it off is never OK. */
    fun blockGap(volts: Double, settings: AlertSettings): Judgement {
        val high = "High above ${Fmt.fixed(VoltageDiff.WATCH_MAX_V, 1)} V"
        val band = VoltageDiff.bandFor(volts)
        return when {
            band == VoltageDiff.Band.HIGH -> Judgement(BAD, "$high. A short peak under hard acceleration can be normal")
            band == VoltageDiff.Band.WATCH -> Judgement(WATCH, high)
            volts >= settings.blockDeltaV -> Judgement(WATCH, "Your alert starts at ${settings.blockDeltaV} V")
            else -> Judgement(OK, "Typical below ${Fmt.fixed(VoltageDiff.HEALTHY_MAX_V, 1)} V")
        }
    }

    fun longTrim(percent: Double) = Judgement(
        if (abs(percent) >= TRIM_WATCH_PCT) WATCH else OK,
        "Worth a check from ${Fmt.fixed(TRIM_WATCH_PCT, 0)} % up or down",
    )

    fun engineLight(on: Boolean) =
        if (on) Judgement(WATCH, "The car reports a fault. See \"Why is the light on?\"") else Judgement(OK, "The car reports no fault")

    fun codes(codes: List<DtcDecoder.Dtc>, incomplete: Boolean): Judgement = when {
        codes.any { DtcGuide.isUrgent(it.code) } -> Judgement(BAD, "At least one needs attention soon")
        codes.isNotEmpty() -> Judgement(WATCH, "See \"Why is the light on?\"")
        incomplete -> Judgement(NO_LIMIT, "The answer was incomplete, so codes may be missing")
        else -> Judgement(OK, "None in the engine and hybrid units. Brakes and airbags are not asked here")
    }
}
