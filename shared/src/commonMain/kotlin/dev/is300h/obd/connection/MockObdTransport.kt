package dev.is300h.obd.connection

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * In-process ELM327 + car simulator so the UI can be demoed without hardware.
 *
 * Responses follow the selected [VehicleProfile]:
 *  - IS 300h: 16 blocks around 14.4 V on 7E2/2181 plus Gen 3 powertrain PIDs
 *  - ES 300h: 11 mixed 16/32 V blocks on 2181, plus Mode 22 fallbacks on 7D2/747
 *  - Generic: Mode 01 only
 *
 * It also models two adapter behaviours that decide what reaches the car:
 *  - ATCAF0: typed bytes are sent as a raw CAN frame, so the first byte is the
 *    length and "0104" clears the stored codes.
 *  - Custom flow control (ATFCSM1): a multi-frame reply stops after its first
 *    frame unless ATFCSH points at the ECU that is answering.
 *
 * After a short warm-up the demo cycles EV → assist → charge → regen, so the screens move.
 */
class MockObdTransport(
    private val profile: VehicleProfile = VehicleProfiles.IS_300H_2019,
    /** Stored trouble codes as raw two-byte values, for example 0x0A80 for P0A80. */
    storedCodes: List<Int> = emptyList(),
) : ObdTransport {
    override val id: String = "mock:${profile.id}"
    override val displayName: String = "Demo adapter (${profile.displayName})"
    override val kind: TransportKind = TransportKind.MOCK

    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    override val incoming: Flow<ByteArray> = _incoming

    override var isConnected: Boolean = false
        private set

    private val adapter = MockAdapter()
    internal val car = MockCar(profile, storedCodes, adapter)

    /** Mode 01 PIDs that answer NO DATA, to simulate a reading that drops out. */
    var silentPids: Set<Int> by car::silentPids

    /** An older car that does not answer several Mode 01 readings in one request. */
    var singleRequestsOnly: Boolean by car::singleRequestsOnly

    /** Codes the car only suspects (Mode 07). Its engine light stays off for these. */
    var suspectedCodes: List<Int> by car::suspectedCodes

    /** The adapter works but gets nothing from the car, for example with the ignition off. */
    var unreachableCar: Boolean = false

    /** What the adapter measures at the plug before the car wakes up. */
    var restingVoltage: String by car::restingVoltage

    /** What the simulated engine ECU still holds. Empty after a clear request gets through. */
    val storedCodes: List<Int> get() = car.storedCodes

    override suspend fun connect() {
        isConnected = true
    }

    override suspend fun disconnect() {
        isConnected = false
    }

    override suspend fun write(data: ByteArray) {
        if (!isConnected) return
        val command = data.decodeToString().trim().trimEnd('\r', '\n')
        delay(25)
        car.tick++
        val body = respond(command)
        val framed = buildString {
            if (adapter.echo) {
                append(command)
                append('\r')
            }
            append(body)
            if (!body.endsWith('\r')) append('\r')
            append('>')
        }
        _incoming.emit(framed.encodeToByteArray())
    }

    private fun respond(command: String): String {
        val cmd = command.replace(" ", "").uppercase()
        if (cmd == "ATRV") return if (unreachableCar) car.restingVoltage else car.plugVoltage
        if (cmd.startsWith("AT")) return adapter.at(cmd)
        if (unreachableCar) return "UNABLE TO CONNECT"
        return if (adapter.autoFormat) car.reply(cmd) else rawFrame(cmd)
    }

    /** ATCAF0: the first byte is the ISO-TP length, the service follows it. */
    private fun rawFrame(cmd: String): String {
        val bytes = Hex.parseBytes(cmd)
        val length = bytes.firstOrNull()?.let { Hex.u8(it) } ?: return "?"
        if (length !in 1..7 || length > bytes.size - 1) return NO_DATA
        return car.reply(Hex.toHex(bytes.copyOfRange(1, 1 + length), spaced = false))
    }
}
