package dev.is300h.obd.connection

import dev.is300h.obd.pid.ToyotaHybridDecoder

internal fun MockCar.mode21(cmd: String): String {
    if (!onHybridEcu) return NO_DATA
    val d = drive
    val data = when (cmd) {
        "2181" -> blockVoltages()
        "2187" -> words(listOf(28.0, 30.5, 31.0, 29.8).map(::tempWord))
        "2101" -> ByteArray(22).also { it[21] = (d.soc * 51.0 / 20.0).toInt().toByte() }
        "2198" -> currentAndLimits()
        "2161" -> motor(d.mg1Rpm, d.mg1TempC)
        "2162" -> motor(d.mg2Rpm, d.mg2TempC)
        "2167" -> torque(d.mg1TorqueNm)
        "2168" -> torque(d.mg2TorqueNm)
        "2170" -> inverterTemps(d.inv1C)
        "2171" -> inverterTemps(d.inv2C)
        "2175" -> byteArrayOf(0x10, 0x04, 0xB0.toByte(), (d.invCoolantC + 40).toInt().toByte())
        "2195" -> ByteArray(if (profile.id.startsWith("es")) 11 else 14) { i -> (18 + (i % 3)).toByte() }
        "219B" -> byteArrayOf(0x01, if (d.packA > 15) 3 else 1, 0x00, 0x20)
        else -> return NO_DATA
    }
    return frame("7EA", byteArrayOf(0x61, cmd.substring(2).toInt(16).toByte()) + data)
}

private fun MockCar.blockVoltages(): ByteArray {
    val blocks = blocks().map { (it / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt().coerceIn(0, 65535) }
    val aux = ((12.6 + 40.0) * 65535.0 / 79.9).toInt()
    val pack = (drive.packV * 10).toInt()
    return words(blocks + aux + pack)
}

private fun MockCar.currentAndLimits(): ByteArray {
    val charge = ((-18.0 + 64.0) * 2).toInt().coerceIn(0, 255)
    val discharge = ((22.0 + 64.0) * 2).toInt().coerceIn(0, 255)
    return words(((drive.packA + 327.68) * 100).toInt()) + byteArrayOf(
        charge.toByte(), discharge.toByte(), 10,
        (drive.soc * 2).toInt().toByte(),
        (80 * 2).toByte(),
        (40 * 2).toByte(),
    )
}

private fun motor(rpm: Double, tempC: Double): ByteArray =
    byteArrayOf((tempC + 40).toInt().toByte(), (tempC + 38).toInt().toByte(), (tempC + 42).toInt().toByte()) +
        words(rpmWord(rpm))

private fun torque(nm: Double): ByteArray = words(torqueWord(nm), torqueWord(nm)) + 0

private fun inverterTemps(c: Double): ByteArray =
    byteArrayOf((c + 40).toInt().toByte(), (c + 38).toInt().toByte(), (c + 45).toInt().toByte(), 0)

internal fun rpmWord(rpm: Double): Int = (rpm + 32768).toInt().coerceIn(0, 65535)

internal fun torqueWord(nm: Double): Int = ((nm + 4096.0) * 8.0).toInt().coerceIn(0, 65535)
