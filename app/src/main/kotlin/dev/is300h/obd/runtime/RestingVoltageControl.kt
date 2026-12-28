package dev.is300h.obd.runtime

import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.battery.RestBand
import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.session.AdapterVoltage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update

/** Measures the 12 V battery at every connection. Before the car is started, that is its resting voltage. */
internal class RestingVoltageControl(private val core: RuntimeCore, private val alerts: AlertControl) {
    private val _state = core.state

    /** Before the first reading, because talking to the car can wake it. A failure never stops the connection. */
    suspend fun measureOnConnect(session: Elm327Session, demo: Boolean) {
        val volts = try {
            AdapterVoltage.read(session)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
        val reading = volts?.let { RestingVoltage(core.now(), _state.value.profile.id, it, demo = demo) }
        // Right after a drive the voltage is too high to say anything about the battery.
        val lastUse = _state.value.trips.maxOfOrNull { it.endedMs }
        val rested = lastUse == null || core.now() - lastUse >= REST_MS
        _state.update { it.copy(checks = it.checks.copy(plugVoltage = reading, rested = rested)) }
        if (reading == null || reading.demo || reading.volts >= RestBand.CHARGING_V) return
        if (rested) {
            // A full disk loses this reading, not the connection.
            runCatching { core.store.saveResting(reading) }
            _state.update { it.copy(checks = it.checks.copy(resting = core.store.loadResting())) }
        }
        if (reading.band == RestBand.LOW) alerts.raise(weak(reading))
    }

    private fun weak(reading: RestingVoltage) = AlertEvent(
        AlertKind.TWELVE_VOLT_REST,
        "12 V battery weak",
        "It gave ${Fmt.fixed(reading.volts, 1)} V when the app connected. With the ignition on, even a good battery reads lower.",
        reading.timestampMs,
    )

    private companion object {
        const val REST_MS = 60 * 60_000L
    }
}
