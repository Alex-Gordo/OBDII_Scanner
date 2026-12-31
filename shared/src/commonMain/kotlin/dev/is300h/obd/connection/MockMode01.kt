package dev.is300h.obd.connection

import dev.is300h.obd.pid.SupportList
import kotlin.math.sin

internal fun MockCar.mode01(pid: Int): String {
    if (pid in silentPids) return NO_DATA
    if (pid == 0x9A) return packReading019A()
    val data = (if (SupportList.isList(pid)) offered(pid) else mode01Data(pid) ?: mockSensor(pid)) ?: return NO_DATA
    return frame(standardId, byteArrayOf(0x41, pid.toByte()) + data)
}

/** One reply with every reading the car has. The others are left out, as SAE J1979 asks. */
internal fun MockCar.mode01Group(pids: List<Int>): String {
    val parts = pids.filter { it !in silentPids }.mapNotNull { pid -> (mode01Data(pid) ?: mockSensor(pid))?.let { byteArrayOf(pid.toByte()) + it } }
    if (parts.isEmpty()) return NO_DATA
    return frame(standardId, parts.fold(byteArrayOf(0x41)) { all, part -> all + part })
}

private fun MockCar.mode01Data(pid: Int): ByteArray? {
    val d = drive
    val wobble = sin(tick / 8.0)
    val engineOff = d.iceRpm < 50
    return when (pid) {
        0x01 -> byteArrayOf((if (storedCodes.isEmpty()) 0 else 0x80 or storedCodes.size).toByte(), 0x07, 0xE5.toByte(), 0x00)
        0x04 -> percent(if (engineOff) 0.0 else 0.28)
        0x05 -> byteArrayOf((88 + 40).toByte())
        0x0C -> words((d.iceRpm * 4).toInt().coerceAtLeast(0))
        0x0D -> byteArrayOf(if (standing) 0 else d.speedKmh.coerceIn(0, 255).toByte())
        0x0F -> byteArrayOf((32 + 40).toByte())
        0x10 -> words(if (engineOff) 200 else 1800 + (wobble * 200).toInt())
        0x11 -> percent(if (d.phase == DemoPhase.ASSIST) 0.32 else 0.12)
        0x21 -> words(if (storedCodes.isEmpty()) 0 else 37)
        0x2F -> percent(0.62)
        0x30 -> byteArrayOf(41)
        0x31 -> words(0x04D2)
        0x42 -> words(14100 + (wobble * 80).toInt())
        0x49 -> byteArrayOf((d.pedalPct * 255 / 100).toInt().toByte())
        0x5B -> byteArrayOf(socByte())
        0x5E -> words(if (engineOff) 0 else 40)
        else -> null
    }
}

/** The list of what this car answers, built from the answers themselves. The last bit says that another list follows. */
private fun MockCar.offered(list: Int): ByteArray? {
    fun has(pid: Int) = mode01Data(pid) != null || mockSensor(pid) != null || (pid == 0x9A && profile.hybridSupported)
    if (list != 0 && (list + 1..0xFF).none(::has)) return null
    val bits = (1..32).map { n -> if (n < 32) has(list + n) else (list + 33..0xFF).any(::has) }
    return ByteArray(4) { byte -> (0 until 8).sumOf { if (bits[byte * 8 + it]) 0x80 shr it else 0 }.toByte() }
}

private fun percent(share: Double): ByteArray = byteArrayOf((share * 255).toInt().toByte())

private fun MockCar.packReading019A(): String {
    if (!profile.hybridSupported) return NO_DATA
    val d = drive
    val volts = (d.packV * 64.0).toInt().coerceIn(0, 65535)
    val amps = (d.packA * 10.0).toInt()
    return frame(standardId, byteArrayOf(0x41, 0x9A.toByte(), 0xE0.toByte(), 0x00) + words(volts, amps))
}
