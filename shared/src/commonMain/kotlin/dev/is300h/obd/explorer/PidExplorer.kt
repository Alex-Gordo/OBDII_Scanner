package dev.is300h.obd.explorer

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
)

data class ByteChange(
    val index: Int,
    val previous: Int?,
    val current: Int,
)

class PidExplorer {
    private val samples = mutableListOf<ExplorerSample>()
    val recorded: List<ExplorerSample> get() = samples.toList()

    fun validate(request: String): SafetyFilter.Decision = SafetyFilter.checkExplorer(request)

    fun record(
        timestampMs: Long,
        header: String,
        request: String,
        raw: String,
        annotation: String = "",
    ): ExplorerSample {
        val payload = IsoTpAssembler.assemble(raw).firstOrNull()?.payload
        val hex = payload?.let { Hex.toHex(it, spaced = true) } ?: raw.trim()
        val sample = ExplorerSample(timestampMs, header, request, raw.trim(), hex, annotation)
        samples += sample
        return sample
    }

    fun annotateLast(text: String) {
        if (samples.isEmpty()) return
        val last = samples.removeAt(samples.lastIndex)
        samples += last.copy(annotation = text)
    }

    fun changingBytes(): List<ByteChange> {
        if (samples.size < 2) return emptyList()
        val parsed = samples.map { Hex.parseBytes(it.payloadHex) }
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
}

/** Inclusive hex range of Mode 21 PIDs, e.g. 21 80..21 9F. */
fun mode21Range(fromPid: Int, toPid: Int): List<String> {
    val start = fromPid.coerceIn(0, 255)
    val end = toPid.coerceIn(0, 255)
    val lo = minOf(start, end)
    val hi = maxOf(start, end)
    return (lo..hi).map { "21${dev.is300h.obd.elm.Fmt.hexByte(it)}" }
}
