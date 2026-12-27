package dev.is300h.obd.elm

/**
 * Reassembles ISO 15765-2 (ISO-TP) diagnostic payloads from ELM327 text.
 *
 * The ELM327 prints CAN traffic differently depending on ATH / CAF:
 *
 *  - ATH1 (headers on): every received byte is shown, including the PCI byte.
 *    Example single frame:  `7E8 04 41 0C 1A F8`
 *    Example first frame:   `7EA 10 22 61 81 2E 14 2E 10`
 *    Consecutive frames:    `7EA 21 2E 12 ...`
 *
 *    Datasheet note: turning headers on overrides CAF1 *display* formatting, so
 *    PCI bytes are visible even when CAF1 is set. Transmit still auto-adds PCI.
 *
 *  - ATH0 + CAF1: PCI is stripped. Multi-frame replies look like:
 *      014
 *      0: 49 02 01 31 44 34
 *      1: 47 50 30 30 52 35 35
 *
 * This assembler accepts either style, with or without spaces (ATS0 / ATS1).
 * When several ECUs answer a functional request, payloads are grouped by CAN ID
 * and the caller can pick 7E8 (engine), 7EA (hybrid), 7DA, or 74F.
 */
object IsoTpAssembler {

    data class AssembledMessage(
        val canId: String?,
        val payload: ByteArray,
        /** False when a consecutive frame is missing, out of order, or the payload is short. */
        val complete: Boolean = true,
        /** Length announced by the ECU. Larger than the payload when frames are missing. */
        val declaredSize: Int = payload.size,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is AssembledMessage) return false
            return canId == other.canId && complete == other.complete &&
                declaredSize == other.declaredSize && payload.contentEquals(other.payload)
        }

        override fun hashCode(): Int =
            31 * (31 * (31 * (canId?.hashCode() ?: 0) + payload.contentHashCode()) + complete.hashCode()) + declaredSize
    }

    fun assemble(raw: String, echoCommand: String? = null): List<AssembledMessage> {
        val cleaned = ElmText.clean(raw, echoCommand)
        if (cleaned.lines.isEmpty()) return emptyList()

        val parsed = cleaned.lines.mapNotNull { parseElmLine(it) }
        // "Response pending" only means "wait". The real reply follows in its own frames.
        val frames = parsed.filterNot { isPending(it) }
        if (frames.isEmpty()) {
            if (parsed.isNotEmpty()) return emptyList()
            val blob = Hex.parseBytes(cleaned.lines.joinToString(""))
            return if (blob.isNotEmpty()) listOf(AssembledMessage(null, blob)) else emptyList()
        }

        return frames.groupBy { it.canId }.mapNotNull { (canId, group) ->
            assembleFrames(canId, group)
        }
    }

    /** True when an ECU asked for more time (7F xx 78) and its real reply never came. */
    fun leftPending(raw: String): Boolean {
        val frames = ElmText.clean(raw).lines.mapNotNull { parseElmLine(it) }
        return frames.groupBy { it.canId }.values.any { isPending(it.last()) }
    }

    fun payloadFor(
        raw: String,
        positiveSid: Int,
        pidBytes: ByteArray,
        preferCanId: String? = null,
        echoCommand: String? = null,
    ): ByteArray? {
        val messages = assemble(raw, echoCommand)
        val ordered = if (preferCanId != null) {
            messages.sortedBy { if (it.canId.equals(preferCanId, ignoreCase = true)) 0 else 1 }
        } else {
            messages
        }
        return ordered.firstOrNull { msg ->
            if (!msg.complete) return@firstOrNull false
            if (msg.payload.size < 1 + pidBytes.size) return@firstOrNull false
            if (Hex.u8(msg.payload[0]) != positiveSid) return@firstOrNull false
            pidBytes.indices.all { i -> msg.payload[1 + i] == pidBytes[i] }
        }?.payload
    }

    fun payloadFor(
        raw: String,
        positiveSid: Int,
        pid: Int,
        preferCanId: String? = null,
        echoCommand: String? = null,
    ): ByteArray? = payloadFor(raw, positiveSid, byteArrayOf(pid.toByte()), preferCanId, echoCommand)
}
