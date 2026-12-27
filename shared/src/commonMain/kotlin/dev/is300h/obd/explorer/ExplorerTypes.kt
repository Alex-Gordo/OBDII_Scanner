package dev.is300h.obd.explorer

import dev.is300h.obd.elm.Fmt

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

/** Inclusive hex range of Mode 21 PIDs, e.g. 21 80..21 9F. */
fun mode21Range(fromPid: Int, toPid: Int): List<String> {
    val start = fromPid.coerceIn(0, 255)
    val end = toPid.coerceIn(0, 255)
    val lo = minOf(start, end)
    val hi = maxOf(start, end)
    return (lo..hi).map { "21${Fmt.hexByte(it)}" }
}
