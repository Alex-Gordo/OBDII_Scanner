package dev.is300h.obd.ui.energy

import androidx.compose.ui.graphics.Color
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Heat
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.pid.PowerFlowMode
import dev.is300h.obd.pid.PowerFlowState

/** What the hybrid system does right now: one word, its colour, and a sentence. */
internal class EnergyWords(val title: String, val tint: Color, val text: String)

internal fun energyWords(flow: PowerFlowState, moving: Boolean): EnergyWords = when (flow.mode) {
    PowerFlowMode.EV -> EnergyWords("EV", EvGreen, "Driving on the battery alone. The engine is off.")
    PowerFlowMode.ASSIST -> EnergyWords("HYBRID", Heat, "The engine and the battery drive the car together.")
    PowerFlowMode.CHARGE -> EnergyWords(
        "CHARGING", EvGreen,
        if (moving) "The engine drives the car and charges the battery." else "The engine charges the battery while you stand still.",
    )
    PowerFlowMode.REGEN -> EnergyWords("RECOVERING", EvGreen, "You slow down, and the wheels charge the battery.")
    PowerFlowMode.IDLE -> EnergyWords("READY", Silver, "Hardly any power is moving.")
    PowerFlowMode.UNKNOWN -> EnergyWords("—", Muted, "Waiting for the hybrid values of the car.")
}
