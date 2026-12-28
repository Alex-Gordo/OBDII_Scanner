package dev.is300h.obd.cartest

import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

enum class ProbeOutcome(val title: String) {
    ANSWERED("Answered"),
    REFUSED("The car said no"),
    UNCLEAR("Unclear"),
    SILENT("No answer"),
}

/** What the car did with one request. [detail] holds the bytes as they came, or the adapter's own words. */
data class ProbeResult(val probe: CarProbe, val outcome: ProbeOutcome, val detail: String = "") {
    companion object {
        /** Only a complete reply that repeats the request counts as an answer. */
        fun of(probe: CarProbe, raw: String): ProbeResult {
            val asked = Hex.parseBytes(probe.request)
            val replies = IsoTpAssembler.assemble(raw)
                .filter { (it.canId == probe.unit.replyId || probe.unit == CarUnit.STANDARD) && it.payload.isNotEmpty() }
            // Several units may answer a standard question. One of them with the value is enough.
            val reply = replies.firstOrNull { it.complete && answers(asked, it.payload) } ?: replies.firstOrNull()
                ?: return withoutReply(probe, raw)
            val bytes = reply.payload
            val whole = Hex.toHex(bytes)
            if (Hex.u8(bytes[0]) == 0x7F && bytes.size >= 3 && bytes[1] == asked[0]) {
                return ProbeResult(probe, ProbeOutcome.REFUSED, whole)
            }
            val matches = answers(asked, bytes)
            if (!matches || !reply.complete) return ProbeResult(probe, ProbeOutcome.UNCLEAR, whole)
            return ProbeResult(probe, ProbeOutcome.ANSWERED, Hex.toHex(bytes.copyOfRange(asked.size, bytes.size)))
        }

        /** The reply repeats the request, with 40 added to the service, and holds at least one byte more. */
        private fun answers(asked: ByteArray, bytes: ByteArray): Boolean =
            bytes.size > asked.size && Hex.u8(bytes[0]) == Hex.u8(asked[0]) + 0x40 && (1 until asked.size).all { bytes[it] == asked[it] }

        private fun withoutReply(probe: CarProbe, raw: String): ProbeResult {
            if (ElmText.isNoData(raw) && !raw.contains('?')) return ProbeResult(probe, ProbeOutcome.SILENT)
            val words = raw.replace('>', ' ').split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }
            return ProbeResult(probe, ProbeOutcome.UNCLEAR, words.joinToString(" / ").take(MAX_WORDS))
        }

        private const val MAX_WORDS = 120
    }
}
