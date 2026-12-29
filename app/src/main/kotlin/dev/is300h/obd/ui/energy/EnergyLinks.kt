package dev.is300h.obd.ui.energy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Heat
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.pid.PowerFlowState

/** Places in the drawing, in hundredths of its width. The car looks to the right. */
internal val EngineAt = Offset(69f, 20.2f)
internal val Mg1At = Offset(57.5f, 20.2f)
internal val Mg2At = Offset(46f, 20.2f)
internal val BatteryAt = Offset(34.8f, 15.4f)
internal val RearWheel = at(1040, 335)
internal val FrontWheel = at(3840, 335)

/** Engine and motor reach the wheel side by side, so both can be seen at once. */
private const val LANE = 1.2f

/** Orange is engine power, blue is electric drive, green goes into the battery. */
internal val EnginePower = Heat
internal val ElectricPower = Ice
internal val Charging = EvGreen

/** A way that power can take. The first point is where it comes from. */
internal class EnergyLink(val points: List<Offset>, val color: Color, val on: Boolean)

/** The ways of this moment. A rear-drive car sends the power back, a front-drive car to the front. */
internal fun energyLinks(flow: PowerFlowState, rearDrive: Boolean): List<EnergyLink> {
    val hub = if (rearDrive) RearWheel else FrontWheel
    val engineShaft = listOf(EngineAt, Offset(EngineAt.x, hub.y + LANE), hub + Offset(0f, LANE))
    val motorShaft = listOf(Mg2At, Offset(Mg2At.x, hub.y - LANE), hub - Offset(0f, LANE))
    val cable = listOf(BatteryAt, Offset(37.5f, Mg2At.y), Mg2At)
    return listOf(
        EnergyLink(engineShaft, EnginePower, flow.engineToWheels),
        EnergyLink(listOf(EngineAt, Mg1At), EnginePower, flow.engineToMg1),
        EnergyLink(listOf(Mg1At, Offset(Mg1At.x, BatteryAt.y), BatteryAt), Charging, flow.mg1ToBattery),
        EnergyLink(cable, ElectricPower, flow.batteryToMg2),
        EnergyLink(cable.reversed(), Charging, flow.mg2ToBattery),
        EnergyLink(motorShaft, ElectricPower, flow.mg2ToWheels),
        EnergyLink(motorShaft.reversed(), Charging, flow.wheelsToMg2),
        // What MG1 makes and the battery does not take goes straight to MG2.
        EnergyLink(listOf(Mg1At, Mg2At), ElectricPower, flow.engineToMg1 && !flow.mg1ToBattery),
    )
}
