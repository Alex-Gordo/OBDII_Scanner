package dev.is300h.obd.runtime

import dev.is300h.obd.report.reportTime
import dev.is300h.obd.session.HybridTestReader
import dev.is300h.obd.ui.CarChecks
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update

/** The hybrid sensor test: runs it on request and shares the answer. */
internal class HybridTestControl(private val core: RuntimeCore) {
    private val _state = core.state
    private var job: Job? = null

    fun check() {
        val session = core.link.session ?: return
        val profile = _state.value.profile
        if (_state.value.checks.hybridTestProgress != null || !profile.hybridSupported) return
        show { it.copy(hybridTestProgress = "Asking the car…") }
        val check = core.scope.launchReporting(onError = { core.reportFailure("Hybrid sensor test failed", it) }) {
            val report = HybridTestReader(session).read(profile.displayName, core.now(), core.link.isDemo) { done, total ->
                show { it.copy(hybridTestProgress = "Asked $done of $total…") }
            }
            show { it.copy(hybridTest = report) }
        }
        job = check
        check.invokeOnCompletion { show { it.copy(hybridTestProgress = null) } }
    }

    /** The connection ends. */
    fun cancel() {
        job?.cancel()
        job = null
    }

    /** The last answer as plain text, so the bytes can be copied from it. */
    fun export(): File? {
        val report = _state.value.checks.hybridTest ?: return null
        return core.store.writeExport("hybrid_test_${report.timestampMs}.txt", report.toText(reportTime(report.timestampMs)))
    }

    private fun show(change: (CarChecks) -> CarChecks) = _state.update { it.copy(checks = change(it.checks)) }
}
