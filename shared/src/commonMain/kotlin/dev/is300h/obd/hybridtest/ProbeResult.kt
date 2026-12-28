package dev.is300h.obd.hybridtest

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
data class ProbeResult(val probe: HybridProbe, val outcome: ProbeOutcome, val detail: String = "") {
    companion object {
        /** Only a complete reply that repeats the request counts as an answer. */
        fun of(probe: HybridProbe, raw: String): ProbeResult {
            val reply = IsoTpAssembler.assemble(raw).firstOrNull { it.canId == probe.unit.replyId && it.payload.isNotEmpty() }
                ?: return withoutReply(probe, raw)
            val asked = Hex.parseBytes(probe.request)
            val bytes = reply.payload
            val whole = Hex.toHex(bytes)
            val service = Hex.u8(asked[0])
            if (Hex.u8(bytes[0]) == 0x7F && bytes.size >= 3 && bytes[1] == asked[0]) {
                return ProbeResult(probe, ProbeOutcome.REFUSED, whole)
            }
            val echo = 1 until asked.size
            val matches = Hex.u8(bytes[0]) == service + 0x40 && bytes.size > asked.size && echo.all { bytes[it] == asked[it] }
            if (!matches || !reply.complete) return ProbeResult(probe, ProbeOutcome.UNCLEAR, whole)
            return ProbeResult(probe, ProbeOutcome.ANSWERED, Hex.toHex(bytes.copyOfRange(asked.size, bytes.size)))
        }

        private fun withoutReply(probe: HybridProbe, raw: String): ProbeResult {
            if (ElmText.isNoData(raw) && !raw.contains('?')) return ProbeResult(probe, ProbeOutcome.SILENT)
            val words = raw.replace('>', ' ').split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }
            return ProbeResult(probe, ProbeOutcome.UNCLEAR, words.joinToString(" / ").take(MAX_WORDS))
        }

        private const val MAX_WORDS = 120
    }
}
