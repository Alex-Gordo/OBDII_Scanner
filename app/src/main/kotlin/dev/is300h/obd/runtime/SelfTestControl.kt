package dev.is300h.obd.runtime

import dev.is300h.obd.session.SelfTestReader
import dev.is300h.obd.ui.CarChecks
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update

/** The early engine warnings: asks for the car's self-test results on request. */
internal class SelfTestControl(private val core: RuntimeCore) {
    private val _state = core.state
    private var job: Job? = null

    fun check() {
        val session = core.link.session ?: return
        if (_state.value.checks.readingSelfTests) return
        show { it.copy(readingSelfTests = true) }
        val check = core.scope.launchReporting(onError = { core.reportFailure("Self-test check failed", it) }) {
            val report = SelfTestReader(session).read(_state.value.profile, core.now(), demo = core.link.isDemo)
            show { it.copy(selfTests = report) }
        }
        job = check
        check.invokeOnCompletion { show { it.copy(readingSelfTests = false) } }
    }

    /** The connection ends. */
    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun show(change: (CarChecks) -> CarChecks) = _state.update { it.copy(checks = change(it.checks)) }
}
