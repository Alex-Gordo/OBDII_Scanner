package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.session.HybridPoller
import dev.is300h.obd.session.HybridSchedule
import dev.is300h.obd.ui.AppScreen

/** Decides which hybrid queries this cycle needs and runs them. */
internal class HybridReadings(core: RuntimeCore, private val session: Elm327Session, private val parts: PollParts) {
    private val _state = core.state
    private val hybridSchedule = HybridSchedule()
    private val slowSchedule = HybridSchedule()

    class Reading(val hybrid: HybridSnapshot, val isNew: Boolean)

    fun reset() {
        hybridSchedule.reset()
        slowSchedule.reset()
    }

    suspend fun read(screen: AppScreen, followDrive: Boolean): Reading {
        val needHybrid = _state.value.profile.hybridSupported &&
            (screen == AppScreen.OVERVIEW || screen == AppScreen.HYBRID ||
                screen == AppScreen.HEALTH || screen == AppScreen.ALERTS || screen == AppScreen.SENSORS ||
                parts.log.isLogging || parts.trips.runs)
        if (!needHybrid) {
            reset()
            return Reading(HybridSnapshot(), isNew = true)
        }
        val includePowertrain = screen == AppScreen.OVERVIEW || screen == AppScreen.HYBRID || screen == AppScreen.SENSORS
        // The hybrid queries take the bus for a while. While the engine sound follows the
        // car they run less often, unless a test or a log needs every reading.
        val everyReading = parts.log.isLogging || parts.health.runs
        val everyCycle = !followDrive || everyReading
        if (!hybridSchedule.due(everyCycle, screen)) return Reading(_state.value.hybrid, isNew = false)
        val readAll = slowSchedule.due(everyReading || followDrive, screen to _state.value.profile.id)
        val slowFrom = _state.value.hybrid.takeUnless { readAll }
        return Reading(HybridPoller(session, _state.value.profile).poll(includePowertrain, slowFrom), isNew = true)
    }
}
