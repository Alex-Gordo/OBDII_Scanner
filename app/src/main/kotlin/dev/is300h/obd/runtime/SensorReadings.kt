package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.SensorReader
import dev.is300h.obd.ui.AppScreen
import kotlinx.coroutines.flow.update

/** Reads the extra standard sensors, only while their page is open. */
internal class SensorReadings(private val core: RuntimeCore, session: Elm327Session) {
    private val reader = SensorReader(session)

    suspend fun read(screen: AppScreen) {
        val before = core.state.value.checks.sensors
        val after = if (screen == AppScreen.SENSORS) reader.read(before) else before.withoutValues()
        if (after != before) core.state.update { it.copy(checks = it.checks.copy(sensors = after)) }
    }
}
