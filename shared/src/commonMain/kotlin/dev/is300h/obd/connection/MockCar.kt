package dev.is300h.obd.connection

import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles

/** The demo car has a worn catalytic converter, so the fault screens have something to explain. */
val DEMO_CODES: List<Int> = listOf(0x0420)

internal const val NO_DATA = "NO DATA"

/** The simulated ECUs. Replies are in MockMode01, MockMode02, MockMode06, MockMode21, and MockMode22. */
internal class MockCar(
    val profile: VehicleProfile,
    /** What the engine ECU still holds. Empty after a clear request gets through. */
    var storedCodes: List<Int>,
    private val adapter: MockAdapter,
) {
    var silentPids: Set<Int> = emptySet()
    var suspectedCodes: List<Int> = emptyList()
    var tick = 0

    /** An older car that does not answer several Mode 01 readings in one request. */
    var singleRequestsOnly = false

    var standing = false // The demo car always drives, unless a test parks it.

    /** Codes of the brake control unit. Null when it does not know the question. */
    var brakeCodes: List<Int>? = emptyList()

    /** Codes with a failure type and a status, from a brake unit that knows UDS 19. */
    var udsBrakeCodes: List<Long>? = null
    var restingVoltage = "12.3V"
    private var awake = false

    /** The car rests until the first request wakes it. Then it charges its 12 V battery. */
    val plugVoltage: String get() = if (awake) "14.2V" else restingVoltage

    val drive: DriveSample get() = mockDrive(tick, profile)
    val isEs: Boolean get() = profile.id == VehicleProfiles.ES_300H_2019.id

    /** The hybrid ECU hears its own header and the functional one. */
    val onHybridEcu: Boolean
        get() = profile.hybridSupported && (adapter.header == "7E2" || adapter.header == "7DF")

    /** Standard readings come from the unit that was asked, or from the engine when everybody was. */
    val standardId: String get() = if (adapter.header == "7E2") "7EA" else "7E8"

    /** The engine unit hears its UDS address only when it is asked for directly. */
    val onEngineUds: Boolean get() = adapter.header == "700"

    fun frame(canId: String, payload: ByteArray): String = adapter.frame(canId, payload)

    fun blocks(): List<Double> = mockBlocks(profile, drive.blockSpreadV)

    fun socByte(): Byte = (drive.soc * 255.0 / 100.0).toInt().toByte()

    fun reply(cmd: String): String {
        awake = true
        return answer(cmd)
    }

    private fun answer(cmd: String): String = when {
        cmd.startsWith("01") && cmd.length > 4 -> if (singleRequestsOnly) NO_DATA else mode01Group(cmd.drop(2).chunked(2).map { it.toInt(16) })
        cmd.startsWith("01") && cmd.length == 4 -> mode01(cmd.substring(2, 4).toInt(16))
        cmd.startsWith("02") -> mode02(cmd)
        cmd.startsWith("06") -> mode06(cmd)
        cmd == "03" -> codesReply(0x43, storedCodes)
        cmd == "04" -> {
            storedCodes = emptyList()
            frame("7E8", byteArrayOf(0x44))
        }
        cmd == "07" -> codesReply(0x47, suspectedCodes)
        cmd == "0A" -> frame("7E8", byteArrayOf(0x4A, 0x00, 0x00))
        cmd == "13" && adapter.header == "7B0" -> brakeReply()
        cmd == "13" -> if (onHybridEcu) frame("7EA", byteArrayOf(0x53, 0x00, 0x00)) else NO_DATA
        cmd == "19020D" && adapter.header == "7B0" -> udsBrakeReply()
        cmd.startsWith("21") -> mode21(cmd)
        cmd.startsWith("22") -> mode22(cmd)
        else -> NO_DATA
    }

    private fun brakeReply(): String {
        val codes = brakeCodes ?: return frame("7B8", byteArrayOf(0x7F, 0x13, 0x11))
        return frame("7B8", byteArrayOf(0x53, codes.size.toByte()) + words(codes))
    }

    private fun udsBrakeReply(): String {
        val codes = udsBrakeCodes ?: return frame("7B8", byteArrayOf(0x7F, 0x19, 0x11))
        val words = codes.flatMap { listOf((it shr 16).toInt(), it.toInt() and 0xFFFF) }
        return frame("7B8", byteArrayOf(0x59, 0x02, 0x7F) + words(words))
    }

    /** CAN reply to Mode 03 or 07: SID, number of codes, then two bytes per code. */
    private fun codesReply(sid: Byte, codes: List<Int>): String =
        frame("7E8", byteArrayOf(sid, codes.size.toByte()) + words(codes))
}

/** Big-endian 16-bit words, the way Toyota and SAE replies pack them. */
internal fun words(values: List<Int>): ByteArray =
    values.flatMap { listOf((it shr 8).toByte(), it.toByte()) }.toByteArray()

internal fun words(vararg values: Int): ByteArray = words(values.toList())

internal fun tempWord(celsius: Double): Int = ((celsius + 50.0) * 65535.0 / 255.9).toInt()
