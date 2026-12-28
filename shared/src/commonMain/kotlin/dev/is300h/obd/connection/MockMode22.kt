package dev.is300h.obd.connection

/** Mode 22 fallbacks. The IS demo stays on 7E2 Mode 21; the TNGA battery DIDs are ES-only. */
internal fun MockCar.mode22(cmd: String): String {
    if (cmd == "221F5B") return if (profile.hybridSupported) reply22("7DA", cmd, byteArrayOf(socByte())) else NO_DATA
    if (!isEs) return NO_DATA
    val d = drive
    return when (cmd) {
        "221819" -> reply22("74F", cmd, words(blocks().map { (it * 12800.0).toInt().coerceIn(0, 65535) }))
        "22182E" -> reply22("74F", cmd, words(List(16) { i -> ((3.70 + (i % 3) * 0.01) * 65535.0 / 5.0).toInt() }))
        "221814" -> reply22("74F", cmd, words(listOf(29.0, 30.0, 31.2, 30.4).map(::tempWord)))
        "22181D" -> reply22("74F", cmd, words(((d.packA + 327.68) * 100).toInt()))
        "2210A0" -> reply22("7DA", cmd, motor(d.mg1Rpm, d.mg1TorqueNm))
        "2210A1" -> reply22("7DA", cmd, motor(d.mg2Rpm, d.mg2TorqueNm))
        "2210A4" -> reply22("7DA", cmd, temperature(d.inv1C))
        "2210A5" -> reply22("7DA", cmd, temperature(d.inv2C))
        "2210B2" -> reply22("7DA", cmd, temperature(d.invCoolantC))
        "227A76" -> reply22("74F", cmd, byteArrayOf((d.soc * 51.0 / 20.0).toInt().toByte()))
        "227A53" -> reply22("74F", cmd, byteArrayOf(0x00, 0x00, (d.packV / 4.0).toInt().coerceIn(0, 255).toByte()))
        else -> engineReply(cmd)
    }
}

internal fun MockCar.reply22(canId: String, cmd: String, data: ByteArray): String =
    frame(canId, byteArrayOf(0x62) + words(cmd.substring(2).toInt(16)) + data)

private fun motor(rpm: Double, nm: Double): ByteArray = words(rpmWord(rpm), 0, 0, torqueWord(nm))

private fun temperature(c: Double): ByteArray = byteArrayOf((c + 40).toInt().toByte())
