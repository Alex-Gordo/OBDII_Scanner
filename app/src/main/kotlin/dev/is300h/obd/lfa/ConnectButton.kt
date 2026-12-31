package dev.is300h.obd.lfa

import androidx.compose.runtime.Composable

/** Says why the numbers are not the car's, and fixes it with one tap. Gone once a car answers. */
@Composable
internal fun ConnectButton(reading: ClusterReading, actions: ClusterActions) {
    if (reading.connected && (reading.replay || reading.carOff)) {
        DialKey(LfaIcon.LINK, "Connection", null, if (reading.replay) "Replay" else "Car is off", Amber, tapLabel = "Open the connection") { actions.onConnect?.invoke() }
        return
    }
    if (reading.connected && !reading.demo) return
    val (label, value) = if (reading.demo) "DEMO" to "Connect" else null to "Not connected"
    DialKey(LfaIcon.LINK, "Connection", label, value, if (reading.demo) Ice else Amber, tapLabel = "Connect a car") { actions.onConnect?.invoke() }
}
