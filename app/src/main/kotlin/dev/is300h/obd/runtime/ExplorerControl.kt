package dev.is300h.obd.runtime

import dev.is300h.obd.elm.SafetyFilter
import dev.is300h.obd.explorer.ExplorerTarget
import dev.is300h.obd.explorer.PidExplorer
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The CAN / PID explorer: repeats read requests and shows which bytes change. */
internal class ExplorerControl(private val core: RuntimeCore) {
    private val scope = core.scope
    private val store = core.store
    private val _state = core.state
    private val explorer = PidExplorer()
    private var job: Job? = null

    fun cancel() {
        job?.cancel()
        job = null
    }

    fun start(header: String, request: String, scanTo: String?) {
        job?.cancel()
        val decision = explorer.validate(request)
        if (!decision.allowed) {
            return refuse(decision.reason ?: "Blocked")
        }
        val target = explorer.target(header)
        if (target is ExplorerTarget.Rejected) {
            return refuse(target.reason)
        }
        val requests = explorerRequests(request, scanTo)
        if (requests == null) {
            return refuse("Scan range must be hex, for example 80 and 9F.")
        }
        explorer.clear()
        job = scope.launchReporting(
            onError = { error ->
                core.reportFailure("Explorer stopped", error)
                _state.update { it.copy(explorerMessage = "Explorer stopped: ${error.message}") }
            },
        ) {
            val session = core.link.session ?: return@launchReporting
            _state.update { it.copy(explorerMessage = "Polling ${requests.size} request(s) on $header", explorerRunning = true) }
            try {
                while (isActive) {
                    for (req in requests) {
                        val gate = SafetyFilter.checkExplorer(req)
                        if (!gate.allowed) {
                            _state.update { it.copy(explorerMessage = gate.reason ?: "Blocked") }
                            return@launchReporting
                        }
                        val raw = readOnce(session, target, req)
                        explorer.record(core.now(), header, req, raw)
                        _state.update {
                            it.copy(
                                explorerSamples = explorer.recorded.takeLast(80),
                                explorerChanges = explorer.changingBytes().map { c -> "byte ${c.index}: ${c.previous} → ${c.current}" },
                            )
                        }
                    }
                    delay(300)
                }
            } finally {
                // Stop cancels this job. The adapter must still go back to all ECUs.
                withContext(NonCancellable) {
                    runCatching { session.withBus { session.restoreFunctional() } }
                }
                // Another run may have started while this one was finishing.
                if (job == null || job === coroutineContext[Job]) {
                    _state.update { it.copy(explorerRunning = false) }
                }
            }
        }
    }

    fun stop() {
        cancel()
        _state.update { it.copy(explorerRunning = false, explorerMessage = "Explorer stopped") }
    }

    private fun refuse(reason: String) = _state.update { it.copy(explorerMessage = reason, status = reason) }

    fun annotate(text: String) {
        explorer.annotateLast(text)
        _state.update { it.copy(explorerSamples = explorer.recorded.takeLast(80)) }
    }

    fun export(): File {
        val file = store.writeExport("explorer_${core.now()}.csv", explorer.exportCsv())
        _state.update { it.copy(lastLog = file, lastLogMime = "text/csv") }
        return file
    }
}
