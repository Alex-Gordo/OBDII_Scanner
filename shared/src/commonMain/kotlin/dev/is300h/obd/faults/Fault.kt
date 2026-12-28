package dev.is300h.obd.faults

import dev.is300h.obd.pid.DtcDecoder

/** How sure the car is about a trouble code. The first one that applies counts. */
enum class FaultStatus(val title: String, val meaning: String) {
    CONFIRMED("Confirmed", "The fault came back, so the car stored it."),
    SUSPECTED("Suspected", "The car noticed it, but not often enough to be sure. It can go away by itself."),
    PERMANENT("Waiting for a retest", "The car keeps this code until its own test passes again."),
    HYBRID("From the hybrid system", "Read with an unofficial Toyota request, so check it with a workshop."),
}

/** One trouble code, however many of the car's lists it is on. */
data class Fault(val code: String, val status: FaultStatus)

/** The codes of all lists, each once, the surest first. */
internal fun faultsFrom(codes: List<DtcDecoder.Dtc>): List<Fault> =
    codes.groupBy { it.code }.map { (code, entries) -> Fault(code, entries.minOf { statusOf(it.kind) }) }.sortedBy { it.status }

private fun statusOf(kind: DtcDecoder.Kind): FaultStatus = when (kind) {
    DtcDecoder.Kind.STORED -> FaultStatus.CONFIRMED
    DtcDecoder.Kind.PENDING -> FaultStatus.SUSPECTED
    DtcDecoder.Kind.PERMANENT -> FaultStatus.PERMANENT
    DtcDecoder.Kind.TOYOTA_ENHANCED -> FaultStatus.HYBRID
}
