package dev.is300h.obd.elm

/** One printed line: a CAN frame, a "0:" data line, or an announced length. */
internal data class ElmFrame(
    val canId: String?,
    val data: ByteArray,
    val cafIndex: Int? = null,
    val declaredLength: Int? = null,
)

internal fun parseElmLine(line: String): ElmFrame? {
    val trimmed = line.trim()
    if (trimmed.isEmpty()) return null

    if (trimmed.length == 3 && trimmed.all { it.isHex() }) {
        val length = trimmed.toInt(16)
        if (length >= 8) return ElmFrame(canId = null, data = ByteArray(0), declaredLength = length)
    }
    if (trimmed.length >= 2 && trimmed[0].isHex() && trimmed[1] == ':') {
        return ElmFrame(canId = null, data = Hex.parseBytes(trimmed.substring(2)), cafIndex = trimmed[0].digitToInt(16))
    }

    val compact = trimmed.replace(" ", "")
    if (compact.any { !it.isHex() }) return null
    val (canId, rest) = splitCanId(compact) ?: (null to compact)
    val data = Hex.parseBytes(rest)
    return if (data.isEmpty()) null else ElmFrame(canId = canId, data = data)
}

private fun Char.isHex(): Boolean = this in '0'..'9' || this in 'A'..'F' || this in 'a'..'f'

/** Negative response code 78, with the length byte (headers on) or without it. */
internal fun isPending(frame: ElmFrame): Boolean {
    if (frame.cafIndex != null) return false
    val d = frame.data
    val at = if (d.size >= 4 && Hex.u8(d[0]) == 3) 1 else 0
    if (at == 0 && d.size != 3) return false
    return Hex.u8(d[at]) == 0x7F && Hex.u8(d[at + 2]) == 0x78
}

/** [compact] holds only hex digits. */
private fun splitCanId(compact: String): Pair<String, String>? {
    if (compact.length >= 5) {
        val id3 = compact.substring(0, 3)
        val rest3 = compact.substring(3)
        if (rest3.length % 2 == 0 && looksLikeCanId(id3)) {
            return id3.uppercase() to rest3
        }
    }
    if (compact.length >= 10) {
        val id8 = compact.substring(0, 8)
        val rest8 = compact.substring(8)
        if (rest8.length % 2 == 0) {
            return id8.uppercase() to rest8
        }
    }
    return null
}

private fun looksLikeCanId(id: String): Boolean {
    val v = id.toInt(16)
    return v in 0x700..0x7FF || v in 0x18DA0000..0x18DBFFFF
}
