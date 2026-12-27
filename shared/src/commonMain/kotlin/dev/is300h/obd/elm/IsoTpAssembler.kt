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

        val parsed = cleaned.lines.mapNotNull { parseLine(it) }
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
        val frames = ElmText.clean(raw).lines.mapNotNull { parseLine(it) }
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

    /** First assembled payload whose first byte is [positiveSid] (Mode 03/07/0A). */
    fun payloadForSid(
        raw: String,
        positiveSid: Int,
        preferCanId: String? = null,
        echoCommand: String? = null,
    ): ByteArray? = payloadFor(raw, positiveSid, ByteArray(0), preferCanId, echoCommand)

    /** Encode a diagnostic payload as ATH1 ISO-TP frames (used by the mock adapter). */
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

    private data class Frame(
        val canId: String?,
        val data: ByteArray,
        val cafIndex: Int? = null,
        val declaredLength: Int? = null,
    )

    private fun parseLine(line: String): Frame? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.matches(Regex("^[0-9A-Fa-f]{3}$")) && !trimmed.contains(' ')) {
            val len = trimmed.toInt(16)
            if (len in 8..0xFFF) return Frame(canId = null, data = ByteArray(0), declaredLength = len)
        }

        val caf = Regex("^([0-9A-Fa-f]):\\s*(.*)$").matchEntire(trimmed)
        if (caf != null) {
            val idx = caf.groupValues[1].toInt(16)
            val data = Hex.parseBytes(caf.groupValues[2])
            return Frame(canId = null, data = data, cafIndex = idx)
        }

        val compact = trimmed.replace(" ", "")
        if (compact.isEmpty() || compact.any { !it.isHex() }) return null

        val (canId, rest) = splitCanId(compact) ?: (null to compact)
        val data = Hex.parseBytes(rest)
        if (data.isEmpty()) return null
        return Frame(canId = canId, data = data)
    }

    /** Negative response code 78, with the length byte (headers on) or without it. */
    private fun isPending(frame: Frame): Boolean {
        if (frame.cafIndex != null) return false
        val d = frame.data
        val at = if (d.size >= 4 && Hex.u8(d[0]) == 3) 1 else 0
        if (at == 0 && d.size != 3) return false
        return Hex.u8(d[at]) == 0x7F && Hex.u8(d[at + 2]) == 0x78
    }

    private fun splitCanId(compact: String): Pair<String, String>? {
        if (compact.length >= 5) {
            val id3 = compact.substring(0, 3)
            val rest3 = compact.substring(3)
            if (id3.matches(Regex("^[0-9A-Fa-f]{3}$")) && rest3.length % 2 == 0 && looksLikeCanId(id3)) {
                return id3.uppercase() to rest3
            }
        }
        if (compact.length >= 10) {
            val id8 = compact.substring(0, 8)
            val rest8 = compact.substring(8)
            if (id8.matches(Regex("^[0-9A-Fa-f]{8}$")) && rest8.length % 2 == 0) {
                return id8.uppercase() to rest8
            }
        }
        return null
    }

    private fun looksLikeCanId(id: String): Boolean {
        val v = id.toInt(16)
        return v in 0x700..0x7FF || v in 0x18DA0000..0x18DBFFFF
    }

    private fun assembleFrames(canId: String?, frames: List<Frame>): AssembledMessage? {
        val declared = frames.firstNotNullOfOrNull { it.declaredLength }
        val dataFrames = frames.filter { it.data.isNotEmpty() }
        if (dataFrames.isEmpty()) return null

        if (dataFrames.any { it.cafIndex != null } || declared != null) {
            val ordered = dataFrames.sortedBy { it.cafIndex ?: 0 }
            val joined = ordered.fold(ByteArray(0)) { acc, f -> acc + f.data }
            val cafFrames = ordered.filter { it.cafIndex != null }
            val sequenceOk = cafFrames.isEmpty() || cafFrames.mapIndexed { index, frame -> frame.cafIndex == index }.all { it }
            val short = declared != null && joined.size < declared
            val payload = if (declared != null && declared <= joined.size) joined.copyOf(declared) else joined
            return AssembledMessage(canId, payload, complete = sequenceOk && !short, declaredSize = declared ?: payload.size)
        }

        val pciAware = dataFrames.any { frame ->
            val pciType = Hex.u8(frame.data[0]) ushr 4
            pciType in 0..3
        }
        if (!pciAware) {
            val joined = dataFrames.fold(ByteArray(0)) { acc, f -> acc + f.data }
            return AssembledMessage(canId, joined)
        }

        val first = dataFrames.first()
        val pci0 = Hex.u8(first.data[0])
        return when (pci0 ushr 4) {
            0x0 -> {
                val len = pci0 and 0x0F
                val available = (first.data.size - 1).coerceAtLeast(0)
                val body = first.data.drop(1).take(len).toByteArray()
                AssembledMessage(canId, body, complete = available >= len, declaredSize = len)
            }
            0x1 -> {
                if (first.data.size < 2) return null
                val total = ((pci0 and 0x0F) shl 8) or Hex.u8(first.data[1])
                val collected = ArrayList<Byte>(total)
                collected.addAll(first.data.drop(2).map { it })
                var expected = 1
                var complete = true
                for (frame in dataFrames.drop(1)) {
                    val pci = Hex.u8(frame.data[0])
                    if (pci ushr 4 != 0x2) continue
                    val seq = pci and 0x0F
                    if (seq != expected) {
                        complete = false
                        break
                    }
                    expected = (expected + 1) and 0x0F
                    collected.addAll(frame.data.drop(1).map { it })
                    if (collected.size >= total) break
                }
                if (collected.size < total) complete = false
                AssembledMessage(canId, collected.take(total).toByteArray(), complete = complete, declaredSize = total)
            }
            // A consecutive frame with no first frame: the start of the reply was lost.
            0x2 -> AssembledMessage(canId, first.data, complete = false)
            else -> AssembledMessage(canId, first.data)
        }
    }

    private fun Char.isHex(): Boolean =
        this in '0'..'9' || this in 'A'..'F' || this in 'a'..'f'
}
