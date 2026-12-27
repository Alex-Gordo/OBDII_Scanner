package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex

internal fun decodeTempWords(data: ByteArray, names: List<String>): List<NamedTemp> {
    val out = mutableListOf<NamedTemp>()
    var i = 0
    var n = 0
    while (i + 1 < data.size) {
        val raw = Hex.u16(data[i], data[i + 1])
        val c = raw * 255.9 / 65535.0 - 50.0
        if (c in -40.0..90.0) out += NamedTemp(names.getOrElse(n) { "T${n + 1}" }, c)
        i += 2
        n++
    }
    return out
}

internal fun snapshotFromBlocks(
    blocks: List<Double>,
    label: String,
    aux: Double?,
    pack: Double?,
    pid: String,
): HybridSnapshot {
    val min = blocks.minOrNull()
    val max = blocks.maxOrNull()
    val diff = VoltageDiff.evaluate(blocks)
    return HybridSnapshot(
        blockVolts = blocks,
        blockLabel = label,
        minBlockV = min,
        maxBlockV = max,
        deltaBlockV = diff.pairDeltaV,
        rawDeltaBlockV = diff.rawDeltaV,
        mixedBlockWidths = diff.mixedWidths,
        auxBatteryV = aux,
        packVoltageV = pack,
        pidStatus = mapOf(pid to if (blocks.isEmpty()) "no blocks parsed" else "ok (${blocks.size})"),
        notes = listOf("Parsed ${blocks.size} $label voltage(s) from $pid"),
    )
}
