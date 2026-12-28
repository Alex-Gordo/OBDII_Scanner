package dev.is300h.obd.runtime

import dev.is300h.obd.alerts.AlertEngine
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.alerts.NotificationHelper
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.flow.update

/** Checks each cycle against the alert settings and notifies the user. */
internal class AlertControl(private val core: RuntimeCore) {
    private val store = core.store
    private val now = core.now
    private val _state = core.state
    private val notifications = NotificationHelper(core.context)
    private var alertEngine = AlertEngine(store.alertSettings())

    /** A new connection may be another car, so everything counts as new again. */
    fun reset() {
        alertEngine = AlertEngine(store.alertSettings())
        notifications.reset()
    }

    fun save(settings: AlertSettings) {
        store.saveAlertSettings(settings)
        // Codes that are already on screen are not new just because a threshold changed.
        alertEngine = AlertEngine(settings).apply { seedDtcs(_state.value.lastDtcs.map { it.code }) }
        _state.update { it.copy(alertSettings = settings) }
    }

    /** An alert that comes from a check instead of the live readings. */
    fun raise(event: AlertEvent) = show(listOf(event))

    fun evaluate(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot) {
        show(alertEngine.evaluate(now(), live, hybrid, _state.value.lastDtcs))
    }

    private fun show(events: List<AlertEvent>) {
        events.forEach { notifications.notifyAlert(it, demo = core.link.isDemo) }
        if (events.isNotEmpty()) {
            _state.update { it.copy(alerts = (events + it.alerts).take(50), status = events.first().title) }
        }
    }
}
