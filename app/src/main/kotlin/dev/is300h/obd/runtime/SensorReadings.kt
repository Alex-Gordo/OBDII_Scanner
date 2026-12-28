package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.EngineReader
import dev.is300h.obd.session.SensorReader
import dev.is300h.obd.ui.AppScreen
import kotlinx.coroutines.flow.update

/** Reads the extra standard and engine sensors, only while their page is open. */
internal class SensorReadings(private val core: RuntimeCore, session: Elm327Session) {
    private val reader = SensorReader(session)
    private val engine = EngineReader(session)

    suspend fun read(screen: AppScreen) {
        val before = core.state.value.checks.sensors
        val after = if (screen == AppScreen.SENSORS) {
            val standard = reader.read(before)
            // A stuck adapter would cost one timeout for every command it takes to reach the engine unit.
            if (reader.stalled) standard else engine.read(core.state.value.profile.engineReads, standard)
        } else {
            before.withoutValues()
        }
        if (after != before) core.state.update { it.copy(checks = it.checks.copy(sensors = after)) }
    }
}
