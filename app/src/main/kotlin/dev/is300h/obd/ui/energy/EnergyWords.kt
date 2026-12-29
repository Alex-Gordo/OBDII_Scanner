package dev.is300h.obd.ui.energy

import androidx.compose.ui.graphics.Color
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Heat
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.PowerFlow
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

/** It says only what the car reported. A missing speed, engine speed or battery current is not taken for zero. */
internal fun energyWords(flow: PowerFlowState, live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot): EnergyWords {
    val moving = live.speedKmh?.let { it >= 3 }
    val engineOn = live.rpm?.let { it >= 400 }
    return when (flow.mode) {
        PowerFlowMode.EV ->
            if (engineOn == null) EnergyWords("ELECTRIC", EvGreen, "The electric motor drives. The car does not say if the engine runs.")
            else if (hybrid.packCurrentA == null && hybrid.mg2TorqueNm == null) EnergyWords("EV", EvGreen, "The car moves with the engine off.")
            else EnergyWords("EV", EvGreen, "Driving on the battery alone. The engine is off.")
        PowerFlowMode.ENGINE -> EnergyWords("ENGINE", Heat, engineText(flow, hybrid))
        PowerFlowMode.ASSIST -> EnergyWords("HYBRID", Heat, "The engine and the battery drive the car together.")
        PowerFlowMode.CHARGE -> EnergyWords("CHARGING", EvGreen, when (moving) {
            true -> "The engine drives the car and charges the battery."
            false -> "The engine charges the battery while you stand still."
            null -> "The engine charges the battery."
        })
        PowerFlowMode.REGEN -> EnergyWords("RECOVERING", EvGreen, "You slow down, and the wheels charge the battery.")
        PowerFlowMode.IDLE -> if (moving == null || engineOn == null) NOT_ENOUGH else EnergyWords("READY", Silver, when {
            moving -> "The car rolls almost without power."
            engineOn -> "The engine runs while the car stands still."
            else -> "The car stands still. The engine is off."
        })
        PowerFlowMode.UNKNOWN ->
            if (hybrid.packCurrentA != null || hybrid.mg2TorqueNm != null) NOT_ENOUGH
            else EnergyWords("—", Muted, "Waiting for the hybrid values of the car.")
    }
}

private val NOT_ENOUGH = EnergyWords("—", Muted, "The car has not reported enough to tell what drives it.")

private fun engineText(flow: PowerFlowState, hybrid: HybridSnapshot): String = when {
    flow.mg2ToWheels -> "The engine drives the car, partly through the electric motors."
    hybrid.packCurrentA == null -> "The engine drives the car."
    else -> "The engine drives the car. The battery rests."
}

/** Every sentence that can appear, so the page can keep room for the longest one. */
internal val EnergySentences: List<String> by lazy {
    val base = PowerFlow.compute(Mode01Decoder.LiveSample(), HybridSnapshot())
    val flows = PowerFlowMode.entries.flatMap { listOf(base.copy(mode = it), base.copy(mode = it, mg2ToWheels = true)) }
    val lives = listOf(null, 0, 50).flatMap { kmh -> listOf(null, 0.0, 1500.0).map { Mode01Decoder.LiveSample(rpm = it, speedKmh = kmh) } }
    val hybrids = listOf(HybridSnapshot(), HybridSnapshot(packCurrentA = 0.0))
    flows.flatMap { flow -> lives.flatMap { live -> hybrids.map { energyWords(flow, live, it).text } } }.distinct()
}
