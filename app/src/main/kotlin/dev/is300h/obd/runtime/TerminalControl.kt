package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Shows the adapter traffic and sends typed commands. */
internal class TerminalControl(private val core: RuntimeCore) {
    private val _state = core.state
    private var trafficJob: Job? = null

    fun follow(session: Elm327Session) {
        trafficJob = core.scope.launch {
            session.traffic.collect { line ->
                val prefix = when (line.direction) {
                    Elm327Session.Direction.TX -> "> "
                    Elm327Session.Direction.RX -> "< "
                    Elm327Session.Direction.INFO -> "# "
                }
                _state.update { s ->
                    s.copy(terminal = (s.terminal + (prefix + line.text)).takeLast(400))
                }
            }
        }
    }

    fun stop() {
        trafficJob?.cancel()
        trafficJob = null
    }

    fun send(command: String) {
        core.scope.launchReporting(onError = { core.reportFailure("Terminal command failed", it) }) {
            val session = core.link.session ?: return@launchReporting
            session.sendTyped(command)
        }
    }
}
