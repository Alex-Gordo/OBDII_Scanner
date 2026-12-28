package dev.is300h.obd.runtime

import dev.is300h.obd.report.PdfReport
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.session.FaultReader
import dev.is300h.obd.ui.CarChecks
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update

/** The "Why is the light on?" check: runs it on request and shares the answer. */
internal class FaultControl(private val core: RuntimeCore) {
    private val _state = core.state
    private var job: Job? = null

    fun check() {
        val session = core.link.session ?: return
        if (_state.value.checks.readingFaults) return
        show { it.copy(readingFaults = true) }
        val check = core.scope.launchReporting(onError = { core.reportFailure("Fault check failed", it) }) {
            val demo = core.link.isDemo
            val parked = demo || _state.value.live.speedKmh == 0
            val report = FaultReader(session).read(_state.value.profile, core.now(), demo, parked)
            show { it.copy(faults = report).withLight(report.lightOn) }
        }
        job = check
        check.invokeOnCompletion { show { it.copy(readingFaults = false) } }
    }

    /** The connection ends. Without this the check would wait for a timeout on every question. */
    fun cancel() {
        job?.cancel()
        job = null
    }

    /** The last answer as a PDF for the workshop. */
    fun export(): File? {
        val report = _state.value.checks.faults ?: return null
        val name = "faults_${report.timestampMs}"
        val text = report.toText(reportTime(report.timestampMs))
        return File(core.store.writeExport("$name.txt", text).parentFile, "$name.pdf").also {
            PdfReport.write(it, "Engine light check", text)
        }
    }

    private fun show(change: (CarChecks) -> CarChecks) = _state.update { it.copy(checks = change(it.checks)) }
}
