package dev.is300h.obd.elm

/** Tiny hex helpers used by every parser. No platform APIs. */
object Hex {
    private val HEX = "0123456789ABCDEF".toCharArray()

    /** Parse a hex string, ignoring whitespace and colons. Odd leftover nibbles are dropped. */
    fun parseBytes(text: String): ByteArray {
        val cleaned = buildString(text.length) {
            for (ch in text) {
                if (ch.isDigit() || ch in 'A'..'F' || ch in 'a'..'f') append(ch)
            }
        }
        val even = cleaned.length - (cleaned.length % 2)
        val out = ByteArray(even / 2)
        var i = 0
        while (i < even) {
            out[i / 2] = cleaned.substring(i, i + 2).toInt(16).toByte()
            i += 2
        }
        return out
    }

    fun toHex(bytes: ByteArray, spaced: Boolean = true): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(bytes.size * if (spaced) 3 else 2)
        bytes.forEachIndexed { index, b ->
            if (spaced && index > 0) sb.append(' ')
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4])
            sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    fun u8(b: Byte): Int = b.toInt() and 0xFF

    fun u16(hi: Byte, lo: Byte): Int = (u8(hi) shl 8) or u8(lo)

    /** Signed 16-bit big-endian, two's complement. */
    fun s16(hi: Byte, lo: Byte): Int {
        val raw = u16(hi, lo)
        return if (raw >= 0x8000) raw - 0x10000 else raw
    }
}
