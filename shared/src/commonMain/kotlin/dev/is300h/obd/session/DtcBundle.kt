package dev.is300h.obd.session

import dev.is300h.obd.pid.DtcDecoder

data class DtcBundle(
    val stored: List<DtcDecoder.Dtc>,
    val pending: List<DtcDecoder.Dtc>,
    val permanent: List<DtcDecoder.Dtc>,
    val toyota: List<DtcDecoder.Dtc>,
    /** Kinds whose reply was cut short. Their lists may be missing codes. */
    val incomplete: Set<DtcDecoder.Kind> = emptySet(),
    /** Kinds that got no answer, which a car without them may do. It proves neither codes nor their absence. */
    val silent: Set<DtcDecoder.Kind> = emptySet(),
) {
    val all: List<DtcDecoder.Dtc> get() = stored + pending + permanent + toyota

    /**
     * Codes known after this read. A cut or missing reply cannot prove that a code went away,
     * so earlier codes of that kind are kept instead of dropping and re-alerting.
     */
    fun knownCodes(previous: List<DtcDecoder.Dtc>): List<DtcDecoder.Dtc> =
        (all + previous.filter { it.kind in incomplete || it.kind in silent }).distinctBy { it.code + it.kind }
}
