package dev.is300h.obd.alerts

import dev.is300h.obd.battery.RestBand

/** Plain words for an alert: what it means for the car, and what the driver can do about it. */
data class AlertAdvice(val meaning: String, val action: String)

object AlertGuide {
    /** Coolant at or above this lights the lamp on the dial and sends a notification. */
    const val COOLANT_HOT_C = 105

    /** The dial's 12 V lamp. Slightly above the default notification threshold. */
    const val TWELVE_VOLT_LAMP = 12.1

    val coolant = AlertAdvice(
        "The engine is hotter than normal. Most engines run at about 85 to 100 °C.",
        "Ease off and set the cabin heater to full. If it keeps rising, stop somewhere safe and switch off. " +
            "Never open the coolant cap while it is hot.",
    )

    val engineLight = AlertAdvice(
        "The car has switched its engine light on, but has not given this app a trouble code.",
        "Run the \"Why is the light on?\" check. If the light flashes or the car drives oddly, stop safely.",
    )

    /** The few words a driver can take in at a glance. */
    fun glance(kind: AlertKind): String = when (kind) {
        AlertKind.COOLANT, AlertKind.INVERTER -> "Ease off. Stop somewhere safe if it stays."
        AlertKind.HV_TEMP -> "Drive gently and cool the cabin."
        AlertKind.TWELVE_VOLT -> "Drive to a safe place. The car may not start again."
        AlertKind.NEW_DTC, AlertKind.BLOCK_DELTA, AlertKind.TWELVE_VOLT_REST -> "Drive gently and have it checked."
    }

    fun explain(event: AlertEvent): AlertAdvice = when (event.kind) {
        AlertKind.NEW_DTC -> DtcGuide.explain(event.code)
        AlertKind.COOLANT -> coolant
        AlertKind.INVERTER -> AlertAdvice(
            "The inverter, which feeds the electric motors, is much hotter than normal. The car may cut power to protect it.",
            "Ease off and stop somewhere safe to let it cool. If it happens again, have the inverter coolant and its pump checked.",
        )
        AlertKind.TWELVE_VOLT_REST -> AlertAdvice(RestBand.LOW.meaning, RestBand.LOW.action)
        AlertKind.HV_TEMP -> AlertAdvice(
            "The hybrid battery is warm. Heat ages it, and the car may limit electric power to protect it.",
            "Drive gently and cool the cabin, because the battery is cooled with cabin air. " +
                "Check that nothing covers its air intake. If it happens often, have the cooling fan checked.",
        )
        AlertKind.TWELVE_VOLT -> AlertAdvice(
            "The small 12 V battery is low. In READY the hybrid system should hold about 13.5 to 14.5 V.",
            "If the car is only in accessory mode, switch it off, or switch to READY in the open air. READY can start the engine, " +
                "so never do it in a closed garage. " +
                "If it stays low in READY, have the 12 V battery and its charging checked, or the car may not start.",
        )
        AlertKind.BLOCK_DELTA -> AlertAdvice(
            "The blocks of the hybrid battery no longer hold the same voltage. A growing gap can mean a weak block.",
            "One reading under hard acceleration can be normal. If it returns on several trips, run the battery test " +
                "and show the result to a hybrid workshop.",
        )
    }
}
