package dev.is300h.obd.explorer

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.elm.SafetyFilter

/**
 * Read-only CAN/PID explorer. Records raw responses, highlights changing bytes,
 * and refuses write/actuation/clear/security services with a clear message.
 */
data class ExplorerSample(
    val timestampMs: Long,
    val header: String,
    val request: String,
    val raw: String,
    val payloadHex: String,
    val annotation: String = "",
    /** False for NO DATA and other adapter text, which has no bytes to compare. */
    val hasPayload: Boolean = true,
)

data class ByteChange(
    val index: Int,
    val previous: Int?,
    val current: Int,
)

/** Where an explorer request goes, and which CAN ID answers. */
sealed interface ExplorerTarget {
    /** 7DF. Any ECU may answer, so replies are not filtered. */
    data object Everyone : ExplorerTarget

    data class Ecu(val requestHeader: String, val responseHeader: String) : ExplorerTarget

    data class Rejected(val reason: String) : ExplorerTarget
}

class PidExplorer(private val maxSamples: Int = MAX_SAMPLES) {
    private val samples = ArrayDeque<ExplorerSample>()
    val recorded: List<ExplorerSample> get() = samples.toList()

    fun validate(request: String): SafetyFilter.Decision = SafetyFilter.checkExplorer(request)

    /** An 11-bit ECU answers on its request ID + 8, so the last usable request ID is 7F7. */
    fun target(header: String): ExplorerTarget {
        val decision = SafetyFilter.checkHeader(header)
        if (!decision.allowed) return ExplorerTarget.Rejected(decision.reason ?: "CAN header rejected")
        val request = header.trim().replace(" ", "").uppercase()
        if (request == FUNCTIONAL_HEADER) return ExplorerTarget.Everyone
        val response = Fmt.hex(request.toInt(16) + 8, 3)
        val reply = SafetyFilter.checkHeader(response)
        if (!reply.allowed) {
            return ExplorerTarget.Rejected("CAN header $request cannot be used: its reply address is $response. ${reply.reason}")
        }
        return ExplorerTarget.Ecu(request, response)
    }

    fun record(
        timestampMs: Long,
        header: String,
        request: String,
        raw: String,
        annotation: String = "",
    ): ExplorerSample {
        val payload = IsoTpAssembler.assemble(raw).firstOrNull()?.payload
        val hex = payload?.let { Hex.toHex(it, spaced = true) } ?: raw.trim()
        val sample = ExplorerSample(timestampMs, header, request, raw.trim(), hex, annotation, hasPayload = payload != null)
        samples.addLast(sample)
        while (samples.size > maxSamples) samples.removeFirst()
        return sample
    }

    fun annotateLast(text: String) {
        if (samples.isEmpty()) return
        val last = samples.removeLast()
        samples.addLast(last.copy(annotation = text))
    }

    /**
     * Bytes that changed between replies to the latest request. Replies to other
     * PIDs differ anyway, so a range scan compares each PID only with itself.
     */
    fun changingBytes(): List<ByteChange> {
        val latest = samples.lastOrNull() ?: return emptyList()
        val same = samples.filter { it.header == latest.header && it.request == latest.request && it.hasPayload }
        if (same.size < 2) return emptyList()
        val parsed = same.map { Hex.parseBytes(it.payloadHex) }
        val width = parsed.maxOf { it.size }
        val changes = mutableListOf<ByteChange>()
        for (i in 0 until width) {
            val values = parsed.mapNotNull { it.getOrNull(i)?.let { b -> Hex.u8(b) } }.distinct()
            if (values.size > 1) {
                val prev = parsed.getOrNull(parsed.lastIndex - 1)?.getOrNull(i)?.let { Hex.u8(it) }
                val cur = parsed.last().getOrNull(i)?.let { Hex.u8(it) } ?: continue
                changes += ByteChange(i, prev, cur)
            }
        }
        return changes
    }

    fun exportCsv(): String {
        val header = "timestamp_ms,header,request,payload,annotation,raw"
        val rows = samples.map { s ->
            listOf(
                s.timestampMs,
                s.header,
                s.request,
                s.payloadHex.replace(',', ' '),
                s.annotation.replace(',', ';'),
                s.raw.replace('\n', ' ').replace(',', ';'),
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun clear() = samples.clear()

    companion object {
        /** The oldest samples are dropped beyond this, so a long session cannot fill the memory. */
        const val MAX_SAMPLES = 5_000
        private const val FUNCTIONAL_HEADER = "7DF"
    }
}

/** Inclusive hex range of Mode 21 PIDs, e.g. 21 80..21 9F. */
fun mode21Range(fromPid: Int, toPid: Int): List<String> {
    val start = fromPid.coerceIn(0, 255)
    val end = toPid.coerceIn(0, 255)
    val lo = minOf(start, end)
    val hi = maxOf(start, end)
    return (lo..hi).map { "21${Fmt.hexByte(it)}" }
}
