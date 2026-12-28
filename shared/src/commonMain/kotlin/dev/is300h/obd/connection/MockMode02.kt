package dev.is300h.obd.connection

/** Freeze frame 0: what the engine measured when it stored its first code. This car saves no fuel level. */
internal fun MockCar.mode02(cmd: String): String {
    val pid = cmd.drop(2).take(2).toIntOrNull(16) ?: return NO_DATA
    if (cmd.drop(4) != "00") return NO_DATA
    val data = if (pid == 0x02) words(storedCodes.firstOrNull() ?: 0) else savedData(pid)
    if (data == null || (pid != 0x02 && storedCodes.isEmpty())) return NO_DATA
    return frame("7E8", byteArrayOf(0x42, pid.toByte(), 0x00) + data)
}

private fun savedData(pid: Int): ByteArray? = when (pid) {
    0x04 -> byteArrayOf(163.toByte())
    0x05 -> byteArrayOf((91 + 40).toByte())
    0x0C -> words(2140 * 4)
    0x0D -> byteArrayOf(62)
    0x0F -> byteArrayOf((34 + 40).toByte())
    0x11 -> byteArrayOf(77)
    0x42 -> words(14050)
    0x5B -> byteArrayOf(133.toByte())
    else -> null
}
