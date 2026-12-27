package dev.is300h.obd.elm

/** Joins the frames of one ECU. */
internal fun assembleFrames(canId: String?, frames: List<ElmFrame>): IsoTpAssembler.AssembledMessage? {
    val declared = frames.firstNotNullOfOrNull { it.declaredLength }
    val dataFrames = frames.filter { it.data.isNotEmpty() }
    if (dataFrames.isEmpty()) return null

    if (dataFrames.any { it.cafIndex != null } || declared != null) return assembleCaf(canId, dataFrames, declared)

    val pciAware = dataFrames.any { frame ->
        val pciType = Hex.u8(frame.data[0]) ushr 4
        pciType in 0..3
    }
    if (!pciAware) {
        val joined = dataFrames.fold(ByteArray(0)) { acc, f -> acc + f.data }
        return IsoTpAssembler.AssembledMessage(canId, joined)
    }

    val first = dataFrames.first()
    val pci0 = Hex.u8(first.data[0])
    return when (pci0 ushr 4) {
        0x0 -> {
            val len = pci0 and 0x0F
            val available = (first.data.size - 1).coerceAtLeast(0)
            val body = first.data.drop(1).take(len).toByteArray()
            IsoTpAssembler.AssembledMessage(canId, body, complete = available >= len, declaredSize = len)
        }
        0x1 -> assembleMultiFrame(canId, dataFrames)
        // A consecutive frame with no first frame: the start of the reply was lost.
        0x2 -> IsoTpAssembler.AssembledMessage(canId, first.data, complete = false)
        else -> IsoTpAssembler.AssembledMessage(canId, first.data)
    }
}

/** Headers off: "0:", "1:" lines, with the total length on a line of its own. */
private fun assembleCaf(canId: String?, dataFrames: List<ElmFrame>, declared: Int?): IsoTpAssembler.AssembledMessage {
    val ordered = dataFrames.sortedBy { it.cafIndex ?: 0 }
    val joined = ordered.fold(ByteArray(0)) { acc, f -> acc + f.data }
    val cafFrames = ordered.filter { it.cafIndex != null }
    val sequenceOk = cafFrames.isEmpty() || cafFrames.mapIndexed { index, frame -> frame.cafIndex == index }.all { it }
    val short = declared != null && joined.size < declared
    val payload = if (declared != null && declared <= joined.size) joined.copyOf(declared) else joined
    return IsoTpAssembler.AssembledMessage(canId, payload, complete = sequenceOk && !short, declaredSize = declared ?: payload.size)
}

/** A first frame with the total length, then consecutive frames numbered 1 to F and round again. */
private fun assembleMultiFrame(canId: String?, dataFrames: List<ElmFrame>): IsoTpAssembler.AssembledMessage? {
    val first = dataFrames.first()
    val pci0 = Hex.u8(first.data[0])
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
    return IsoTpAssembler.AssembledMessage(canId, collected.take(total).toByteArray(), complete = complete, declaredSize = total)
}
