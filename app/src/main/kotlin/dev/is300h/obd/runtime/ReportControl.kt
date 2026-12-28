package dev.is300h.obd.runtime

import dev.is300h.obd.check.UsedCarCheck
import dev.is300h.obd.health.HealthCertificate
import dev.is300h.obd.health.HealthScore
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.report.PdfReport
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.session.DiagnosticPoller
import dev.is300h.obd.session.HybridPoller
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update

/** Reports the user can share: the battery certificate and the used-car check. */
internal class ReportControl(private val core: RuntimeCore) {
    private val scope = core.scope
    private val store = core.store
    private val now = core.now
    private val _state = core.state
    private var job: Job? = null

    fun exportHealthCertificate(): File? {
        val report = _state.value.lastHealth ?: _state.value.healthReports.lastOrNull() ?: return null
        val text = HealthCertificate.text(report, VehicleProfiles.byId(report.profileId).displayName, reportTime(report.timestampMs))
        if (text == null) {
            _state.update { it.copy(status = HealthScore.NOT_ENOUGH_DATA) }
            return null
        }
        val textFile = store.writeExport("health_cert_${report.id}.txt", text)
        val pdfFile = File(textFile.parentFile, textFile.nameWithoutExtension + ".pdf")
        PdfReport.write(pdfFile, "Battery test certificate", text)
        _state.update { it.copy(lastLog = pdfFile, lastLogMime = "application/pdf", status = "Health certificate saved") }
        return pdfFile
    }

    fun runUsedCarCheck() {
        if (core.link.session == null || _state.value.checks.runningUsedCar) return
        showRunning(true)
        val check = scope.launchReporting(onError = { core.reportFailure("Used-car check failed", it) }) {
            val session = core.link.session ?: return@launchReporting
            // The user can disconnect while the check runs, so remember now whether the car is simulated.
            val demo = core.link.isDemo
            _state.update { it.copy(status = "Running used-car check…") }
            val diag = DiagnosticPoller(session)
            val readiness = diag.readReadiness()
            val dtcs = diag.readDtcs(_state.value.profile)
            val distance = diag.readDistanceSinceClear()
            val hybrid = if (_state.value.profile.hybridSupported) {
                HybridPoller(session, _state.value.profile).poll(includePowertrain = true)
            } else {
                HybridSnapshot()
            }
            // The poller turns a failed write into a status. Here it means that the adapter is gone.
            check(hybrid.pidStatus.values.none { it.startsWith("error") }) { "the adapter stopped answering" }
            val report = UsedCarCheck.build(
                nowMs = now(),
                profile = _state.value.profile,
                readiness = readiness,
                stored = dtcs.stored,
                pending = dtcs.pending,
                permanent = dtcs.permanent,
                toyota = dtcs.toyota,
                distanceKm = distance,
                hybrid = hybrid,
                incompleteDtcs = dtcs.incomplete,
                demo = demo,
            )
            val text = report.toText(reportTime(report.timestampMs))
            val textFile = store.writeExport("used_car_${now()}.txt", text)
            val pdfFile = File(textFile.parentFile, textFile.nameWithoutExtension + ".pdf")
            PdfReport.write(pdfFile, "Used-car check", text)
            _state.update {
                it.copy(
                    usedCar = report,
                    usedCarFile = pdfFile,
                    lastLog = pdfFile,
                    lastLogMime = "application/pdf",
                    status = "Used-car check saved",
                    hybrid = hybrid,
                )
            }
        }
        job = check
        check.invokeOnCompletion { showRunning(false) }
    }

    /** The connection ends. A report from half a check would look like a finished one. */
    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun showRunning(running: Boolean) = _state.update { it.copy(checks = it.checks.copy(runningUsedCar = running)) }
}
