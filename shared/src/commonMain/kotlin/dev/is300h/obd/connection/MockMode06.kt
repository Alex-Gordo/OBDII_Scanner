package dev.is300h.obd.connection

private val MONITORS = listOf(0x01, 0x02, 0x21, 0x31, 0x35, 0x3C, 0x41, 0xA2, 0xA3, 0xA4, 0xA5)

/** Self-test results of a four-cylinder engine. The worn catalytic converter of the demo car is past its limit. */
internal fun MockCar.mode06(cmd: String): String {
    val monitor = cmd.drop(2).toIntOrNull(16) ?: return NO_DATA
    if (monitor % 0x20 == 0) return if (monitor <= 0xA0) monitorList(monitor) else NO_DATA
    fun result(test: Int, unit: Int, vararg numbers: Int) = byteArrayOf(monitor.toByte(), test.toByte(), unit.toByte()) + words(*numbers)
    val worn = 0x0420 in storedCodes
    val data = when (monitor) {
        0x01 -> result(0x91, 0x0B, 1210, 0, 1900) + result(0x92, 0x0B, 480, 300, 0xFFFF)
        0x02 -> result(0x07, 0x0B, 90, 0, 210) + result(0x08, 0x0B, 760, 590, 0xFFFF)
        0x21 -> result(0xA9, 0x20, if (worn) 118 else 420, 256, 0xFFFF)
        0x31 -> result(0xB1, 0x17, 152, 110, 0xFFFF)
        0x35 -> result(0x83, 0x1C, 470, 0, 500)
        0x3C -> result(0xC9, 0xFD, 0, 0, 0)
        0x41 -> result(0xA1, 0x14, 11, 6, 22)
        in 0xA2..0xA5 -> result(0x0B, 0x24, 0, 0, 0xFFFF) + result(0x0C, 0x24, if (worn && monitor == 0xA4) 3 else 0, 0, 0xFFFF)
        else -> return NO_DATA
    }
    return frame("7E8", byteArrayOf(0x46) + data)
}

/** One bit for each of the next 32 monitors. The last bit says that there is another list. */
private fun MockCar.monitorList(list: Int): String {
    val bits = ByteArray(4)
    val named = MONITORS + (0x20..0xA0 step 0x20)
    named.map { it - list - 1 }.filter { it in 0..31 }.forEach { bits[it / 8] = (bits[it / 8].toInt() or (0x80 shr it % 8)).toByte() }
    return frame("7E8", byteArrayOf(0x46, list.toByte()) + bits)
}
