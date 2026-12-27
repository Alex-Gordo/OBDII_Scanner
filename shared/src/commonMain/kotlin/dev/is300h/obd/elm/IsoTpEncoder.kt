package dev.is300h.obd.elm

/** Writes ISO-TP frames as ELM327 text. Only the demo adapter and the tests need this. */
object IsoTpEncoder {
    /** Encode a diagnostic payload as ATH1 ISO-TP frames. */
    fun encodeAth1(canId: String, payload: ByteArray): String {
        val id = canId.uppercase()
        if (payload.size <= 7) {
            val frame = ByteArray(1 + payload.size)
            frame[0] = payload.size.toByte()
            payload.copyInto(frame, 1)
            return id + Hex.toHex(frame, spaced = false)
        }
        val lines = mutableListOf<String>()
        val first = ByteArray(8)
        first[0] = (0x10 or ((payload.size shr 8) and 0x0F)).toByte()
        first[1] = (payload.size and 0xFF).toByte()
        val firstCopy = minOf(6, payload.size)
        payload.copyInto(first, 2, 0, firstCopy)
        lines += id + Hex.toHex(first, spaced = false)
        var offset = firstCopy
        var seq = 1
        while (offset < payload.size) {
            val chunk = minOf(7, payload.size - offset)
            val cf = ByteArray(1 + chunk)
            cf[0] = (0x20 or (seq and 0x0F)).toByte()
            payload.copyInto(cf, 1, offset, offset + chunk)
            lines += id + Hex.toHex(cf, spaced = false)
            offset += chunk
            seq++
        }
        return lines.joinToString("\r")
    }
}
