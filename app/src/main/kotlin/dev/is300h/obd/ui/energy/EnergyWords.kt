package dev.is300h.obd.ui.energy

import androidx.compose.ui.graphics.Color
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Heat
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.PowerFlowMode
import dev.is300h.obd.pid.PowerFlowState

/** The first metres count as electric driving too, although the car is still slower than the 3 km/h that EV mode asks for. */
internal fun PowerFlowState.withPullingAway(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot): PowerFlowState {
    val rpm = live.rpm ?: return this
    val pulls = mode == PowerFlowMode.IDLE && rpm < 400 && (hybrid.mg2TorqueNm ?: 0.0) > 5 && (hybrid.packCurrentA ?: 0.0) > 2
    return if (pulls) copy(mode = PowerFlowMode.EV, batteryToMg2 = true) else this
}

/** What the hybrid system does right now: one word, its colour, and a sentence. */
internal class EnergyWords(val title: String, val tint: Color, val text: String)

internal fun energyWords(flow: PowerFlowState, moving: Boolean, engineOn: Boolean): EnergyWords = when (flow.mode) {
    PowerFlowMode.EV -> EnergyWords("EV", EvGreen, "Driving on the battery alone. The engine is off.")
    PowerFlowMode.ENGINE -> EnergyWords(
        "ENGINE", Heat,
        if (flow.mg2ToWheels) "The engine drives the car, partly through the electric motors." else "The engine drives the car. The battery rests.",
    )
    PowerFlowMode.ASSIST -> EnergyWords("HYBRID", Heat, "The engine and the battery drive the car together.")
    PowerFlowMode.CHARGE -> EnergyWords(
        "CHARGING", EvGreen,
        if (moving) "The engine drives the car and charges the battery." else "The engine charges the battery while you stand still.",
    )
    PowerFlowMode.REGEN -> EnergyWords("RECOVERING", EvGreen, "You slow down, and the wheels charge the battery.")
    PowerFlowMode.IDLE -> EnergyWords(
        "READY", Silver,
        if (moving) "The car rolls almost without power." else if (engineOn) "The engine runs while the car stands still." else "The car stands still. The engine is off.",
    )
    PowerFlowMode.UNKNOWN -> EnergyWords("—", Muted, "Waiting for the hybrid values of the car.")
}
