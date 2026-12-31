package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.session.HybridPoller
import dev.is300h.obd.session.HybridSchedule
import dev.is300h.obd.session.SilentQueries
import dev.is300h.obd.session.StandardReader
import dev.is300h.obd.ui.AppScreen

/** Decides which hybrid queries this cycle needs and runs them. */
internal class HybridReadings(core: RuntimeCore, private val session: Elm327Session, private val parts: PollParts, private val reader: StandardReader) {
    private val _state = core.state
    private val hybridSchedule = HybridSchedule()
    private val slowSchedule = HybridSchedule()
    private val silent = SilentQueries(core.now)

    class Reading(val hybrid: HybridSnapshot, val isNew: Boolean)

    fun reset() {
        hybridSchedule.reset()
        slowSchedule.reset()
    }

    /** With [showsTach] and a car that answers several readings at once, every other cycle has no hybrid queries, for a quicker needle. */
    suspend fun read(screen: AppScreen, followDrive: Boolean, showsTach: Boolean): Reading {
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
        val everyCycles = if (followDrive) 4 else if (showsTach && reader.faster) 2 else 1
        if (!hybridSchedule.due(everyReading || everyCycles == 1, screen, everyCycles)) return Reading(_state.value.hybrid, isNew = false)
        val readAll = slowSchedule.due(everyReading || (followDrive && !reader.faster), screen to _state.value.profile.id)
        val slowFrom = _state.value.hybrid.takeUnless { readAll }
        return Reading(HybridPoller(session, _state.value.profile, silent).poll(includePowertrain, slowFrom), isNew = true)
    }
}
