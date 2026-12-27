package dev.is300h.obd.connection

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.pid.ToyotaHybridDecoder
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.math.sin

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
 * After a short warm-up the demo cycles EV → assist → charge → regen so the
 * overview and power-flow screens move without a real car.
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

    /** Mode 01 PIDs that answer NO DATA, to simulate a reading that drops out. */
    var silentPids: Set<Int> = emptySet()

    /** The adapter works but gets nothing from the car, for example with the ignition off. */
    var unreachableCar: Boolean = false

    private var echo = true
    private var headers = true
    private var spaces = true
    private var header = "7DF"
    private var autoFormat = true
    private var userFlowControl = false
    private var flowHeader: String? = null
    private var flowData: String? = null

    /** What the simulated engine ECU still holds. Empty after a clear request gets through. */
    var storedCodes: List<Int> = storedCodes
        private set
    private var tick = 0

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
        tick++
        val body = respond(command)
        val framed = buildString {
            if (echo) {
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
        if (cmd.startsWith("AT")) return at(cmd)
        if (unreachableCar) return "UNABLE TO CONNECT"
        return if (autoFormat) service(cmd) else rawFrame(cmd)
    }

    /** ATCAF0: the first byte is the ISO-TP length, the service follows it. */
    private fun rawFrame(cmd: String): String {
        val bytes = Hex.parseBytes(cmd)
        val length = bytes.firstOrNull()?.let { Hex.u8(it) } ?: return "?"
        if (length !in 1..7 || length > bytes.size - 1) return "NO DATA"
        return service(Hex.toHex(bytes.copyOfRange(1, 1 + length), spaced = false))
    }

    private fun service(cmd: String): String {
        return when {
            cmd.startsWith("01") && cmd.length >= 4 -> mode01(cmd.substring(2, 4).toInt(16))
            cmd == "03" -> storedCodesReply()
            cmd == "04" -> {
                storedCodes = emptyList()
                frame("7E8", byteArrayOf(0x44))
            }
            cmd == "07" -> frame("7E8", byteArrayOf(0x47, 0x00, 0x00))
            cmd == "0A" -> frame("7E8", byteArrayOf(0x4A, 0x00, 0x00))
            cmd == "13" -> toyotaMode13()
            cmd == "2181" -> hybrid2181()
            cmd == "2187" -> hybrid2187()
            cmd == "2101" -> hybrid2101()
            cmd == "2198" -> hybrid2198()
            cmd == "015B" -> hybrid015B()
            cmd == "019A" -> hybrid019A()
            cmd == "2161" -> mgMode21(0x61, drive().mg1Rpm, drive().mg1TempC)
            cmd == "2162" -> mgMode21(0x62, drive().mg2Rpm, drive().mg2TempC)
            cmd == "2167" -> torqueMode21(0x67, drive().mg1TorqueNm)
            cmd == "2168" -> torqueMode21(0x68, drive().mg2TorqueNm)
            cmd == "2170" -> tempMode21(0x70, drive().inv1C)
            cmd == "2171" -> tempMode21(0x71, drive().inv2C)
            cmd == "2175" -> inverterCoolant2175()
            cmd == "2195" -> resistances2195()
            cmd == "219B" -> fan219B()
            cmd == "221F5B" -> mode22("7DA", byteArrayOf(0x1F, 0x5B), byteArrayOf(socByte()))
            cmd == "221819" -> mode22Blocks1819()
            cmd == "22182E" -> mode22Cells()
            cmd == "221814" -> mode22Temps()
            cmd == "22181D" -> mode22Current()
            cmd == "2210A0" -> mode22Mg("7DA", 0xA0, drive().mg1Rpm, drive().mg1TorqueNm)
            cmd == "2210A1" -> mode22Mg("7DA", 0xA1, drive().mg2Rpm, drive().mg2TorqueNm)
            cmd == "2210A4" -> mode22Temp("7DA", 0xA4, drive().inv1C)
            cmd == "2210A5" -> mode22Temp("7DA", 0xA5, drive().inv2C)
            cmd == "2210B2" -> mode22Temp("7DA", 0xB2, drive().invCoolantC)
            cmd == "227A76" -> mode22("74F", byteArrayOf(0x7A, 0x76), byteArrayOf(((drive().soc * 51.0 / 20.0).toInt()).toByte()))
            cmd == "227A53" -> mode227A53()
            else -> "NO DATA"
        }
    }

    private fun at(cmd: String): String = when {
        cmd == "ATZ" || cmd == "ATWS" -> {
            echo = true
            headers = false
            spaces = true
            header = "7DF"
            autoFormat = true
            userFlowControl = false
            flowHeader = null
            flowData = null
            "ELM327 v2.2"
        }
        cmd == "ATE0" -> {
            echo = false
            "OK"
        }
        cmd == "ATE1" -> {
            echo = true
            "OK"
        }
        cmd == "ATH0" -> {
            headers = false
            "OK"
        }
        cmd == "ATH1" -> {
            headers = true
            "OK"
        }
        cmd == "ATS0" -> {
            spaces = false
            "OK"
        }
        cmd == "ATS1" -> {
            spaces = true
            "OK"
        }
        cmd.startsWith("ATSH") -> {
            header = cmd.removePrefix("ATSH")
            "OK"
        }
        cmd == "ATCAF0" || cmd == "ATCAF1" -> {
            autoFormat = cmd == "ATCAF1"
            "OK"
        }
        cmd.startsWith("ATFCSH") -> {
            flowHeader = cmd.removePrefix("ATFCSH")
            "OK"
        }
        cmd.startsWith("ATFCSD") -> {
            flowData = cmd.removePrefix("ATFCSD")
            "OK"
        }
        cmd == "ATFCSM0" -> {
            userFlowControl = false
            "OK"
        }
        cmd == "ATFCSM1" -> if (flowHeader == null || flowData == null) {
            "?"
        } else {
            userFlowControl = true
            "OK"
        }
        cmd == "ATI" -> "ELM327 v2.2"
        cmd == "ATRV" -> "14.2V"
        else -> "OK"
    }

    /** CAN Mode 03 reply: SID, number of codes, then two bytes per code. */
    private fun storedCodesReply(): String {
        val payload = byteArrayOf(0x43, storedCodes.size.toByte()) +
            storedCodes.flatMap { listOf((it shr 8).toByte(), it.toByte()) }
        return frame("7E8", payload)
    }

    private fun mode01(pid: Int): String {
        if (pid in silentPids) return "NO DATA"
        val d = drive()
        val wobble = sin(tick / 8.0)
        val payload = when (pid) {
            0x01 -> byteArrayOf(0x41, 0x01, 0x00, 0x07, 0xE5.toByte(), 0x00)
            0x0C -> {
                val raw = (d.iceRpm * 4).toInt().coerceAtLeast(0)
                byteArrayOf(0x41, 0x0C, (raw shr 8).toByte(), (raw and 0xFF).toByte())
            }
            0x0D -> byteArrayOf(0x41, 0x0D, d.speedKmh.coerceIn(0, 255).toByte())
            0x10 -> {
                val maf = if (d.iceRpm < 50) 200 else 1800 + (wobble * 200).toInt()
                byteArrayOf(0x41, 0x10, (maf shr 8).toByte(), (maf and 0xFF).toByte())
            }
            0x31 -> byteArrayOf(0x41, 0x31, 0x04, 0xD2.toByte())
            0x5E -> {
                val rate = if (d.iceRpm < 50) 0 else 40
                byteArrayOf(0x41, 0x5E, (rate shr 8).toByte(), (rate and 0xFF).toByte())
            }
            0x05 -> byteArrayOf(0x41, 0x05, (88 + 40).toByte())
            0x0F -> byteArrayOf(0x41, 0x0F, (32 + 40).toByte())
            0x04 -> byteArrayOf(0x41, 0x04, ((if (d.iceRpm < 50) 0.0 else 0.28) * 255).toInt().toByte())
            0x11 -> byteArrayOf(0x41, 0x11, ((if (d.phase == DemoPhase.ASSIST) 0.32 else 0.12) * 255).toInt().toByte())
            0x49 -> byteArrayOf(0x41, 0x49, (d.pedalPct * 255 / 100).toInt().toByte())
            0x42 -> {
                val mv = 14100 + (wobble * 80).toInt()
                byteArrayOf(0x41, 0x42, (mv shr 8).toByte(), (mv and 0xFF).toByte())
            }
            0x2F -> byteArrayOf(0x41, 0x2F, (0.62 * 255).toInt().toByte())
            0x5B -> byteArrayOf(0x41, 0x5B, socByte())
            0x9A -> return hybrid019A(canId = "7E8")
            else -> return "NO DATA"
        }
        return frame("7E8", payload)
    }

    private fun toyotaMode13(): String {
        if (!profile.hybridSupported) return "NO DATA"
        if (header != "7E2" && header != "7DF") return "NO DATA"
        return frame("7EA", byteArrayOf(0x53, 0x00, 0x00))
    }

    private fun hybrid2181(): String {
        if (!profile.hybridSupported) return "NO DATA"
        if (header != "7E2" && header != "7DF") return "NO DATA"
        val blocks = mockBlocks()
        val payload = ArrayList<Byte>()
        payload += 0x61.toByte()
        payload += 0x81.toByte()
        blocks.forEach { v ->
            val raw = (v / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt().coerceIn(0, 65535)
            payload += (raw shr 8).toByte()
            payload += (raw and 0xFF).toByte()
        }
        val auxRaw = ((12.6 + 40.0) * 65535.0 / 79.9).toInt()
        payload += (auxRaw shr 8).toByte()
        payload += (auxRaw and 0xFF).toByte()
        val pack = (drive().packV * 10).toInt()
        payload += (pack shr 8).toByte()
        payload += (pack and 0xFF).toByte()
        return frame("7EA", payload.toByteArray())
    }

    private fun hybrid2187(): String {
        if (!onHybrid21()) return "NO DATA"
        val temps = listOf(28.0, 30.5, 31.0, 29.8)
        val payload = ArrayList<Byte>()
        payload += 0x61.toByte()
        payload += 0x87.toByte()
        temps.forEach { c ->
            val raw = ((c + 50.0) * 65535.0 / 255.9).toInt()
            payload += (raw shr 8).toByte()
            payload += (raw and 0xFF).toByte()
        }
        return frame("7EA", payload.toByteArray())
    }

    private fun hybrid2101(): String {
        if (!onHybrid21()) return "NO DATA"
        val data = ByteArray(22) { 0 }
        data[21] = ((drive().soc * 51.0 / 20.0).toInt()).toByte()
        return frame("7EA", byteArrayOf(0x61, 0x01) + data)
    }

    private fun hybrid2198(): String {
        if (!onHybrid21()) return "NO DATA"
        val currentRaw = ((drive().packA + 327.68) * 100).toInt()
        val charge = ((-18.0 + 64.0) * 2).toInt().coerceIn(0, 255)
        val discharge = ((22.0 + 64.0) * 2).toInt().coerceIn(0, 255)
        val payload = byteArrayOf(
            0x61, 0x98.toByte(),
            (currentRaw shr 8).toByte(), (currentRaw and 0xFF).toByte(),
            charge.toByte(), discharge.toByte(), 10,
            (drive().soc * 2).toInt().toByte(),
            (80 * 2).toByte(),
            (40 * 2).toByte(),
        )
        return frame("7EA", payload)
    }

    private fun hybrid015B(): String {
        if (!profile.hybridSupported) return "NO DATA"
        if (header != "7E2" && header != "7DF") return "NO DATA"
        return frame("7EA", byteArrayOf(0x41, 0x5B, socByte()))
    }

    private fun hybrid019A(canId: String = "7EA"): String {
        if (!profile.hybridSupported) return "NO DATA"
        if (canId == "7EA" && header != "7E2" && header != "7DF") return "NO DATA"
        val d = drive()
        val vRaw = (d.packV * 64.0).toInt().coerceIn(0, 65535)
        val iRaw = (d.packA * 10.0).toInt()
        val iEnc = if (iRaw < 0) iRaw + 65536 else iRaw
        return frame(
            canId,
            byteArrayOf(
                0x41, 0x9A.toByte(),
                0xE0.toByte(), 0x00,
                (vRaw shr 8).toByte(), (vRaw and 0xFF).toByte(),
                (iEnc shr 8).toByte(), (iEnc and 0xFF).toByte(),
            ),
        )
    }

    private fun mgMode21(pid: Int, rpm: Double, tempC: Double): String {
        if (!onHybrid21()) return "NO DATA"
        val rawRpm = (rpm + 32768).toInt().coerceIn(0, 65535)
        val payload = byteArrayOf(
            0x61, pid.toByte(),
            (tempC + 40).toInt().toByte(),
            (tempC + 38).toInt().toByte(),
            (tempC + 42).toInt().toByte(),
            (rawRpm shr 8).toByte(),
            (rawRpm and 0xFF).toByte(),
        )
        return frame("7EA", payload)
    }

    private fun torqueMode21(pid: Int, nm: Double): String {
        if (!onHybrid21()) return "NO DATA"
        val raw = ((nm + 4096.0) * 8.0).toInt().coerceIn(0, 65535)
        return frame(
            "7EA",
            byteArrayOf(0x61, pid.toByte(), (raw shr 8).toByte(), (raw and 0xFF).toByte(), (raw shr 8).toByte(), (raw and 0xFF).toByte(), 0),
        )
    }

    private fun tempMode21(pid: Int, c: Double): String {
        if (!onHybrid21()) return "NO DATA"
        return frame("7EA", byteArrayOf(0x61, pid.toByte(), (c + 40).toInt().toByte(), (c + 38).toInt().toByte(), (c + 45).toInt().toByte(), 0))
    }

    private fun inverterCoolant2175(): String {
        if (!onHybrid21()) return "NO DATA"
        val d = drive()
        return frame(
            "7EA",
            byteArrayOf(0x61, 0x75, 0x10, 0x04, 0xB0.toByte(), (d.invCoolantC + 40).toInt().toByte()),
        )
    }

    private fun resistances2195(): String {
        if (!onHybrid21()) return "NO DATA"
        val n = if (profile.id.startsWith("es")) 11 else 14
        val payload = ArrayList<Byte>()
        payload += 0x61.toByte()
        payload += 0x95.toByte()
        repeat(n) { i -> payload += (18 + (i % 3)).toByte() }
        return frame("7EA", payload.toByteArray())
    }

    private fun fan219B(): String {
        if (!onHybrid21()) return "NO DATA"
        val mode = if (drive().packA > 15) 3 else 1
        return frame("7EA", byteArrayOf(0x61, 0x9B.toByte(), 0x01, mode.toByte(), 0x00, 0x20))
    }

    private fun mode22(canId: String, did: ByteArray, data: ByteArray): String {
        if (!profile.hybridSupported) return "NO DATA"
        if (profile.id != VehicleProfiles.ES_300H_2019.id && did[0] != 0x1F.toByte()) {
            // IS demo stays on 7E2 Mode 21; TNGA battery DIDs are ES-only.
            if (canId == "74F" || canId == "7DA") return "NO DATA"
        }
        return frame(canId, byteArrayOf(0x62) + did + data)
    }

    private fun mode22Blocks1819(): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val payload = ArrayList<Byte>()
        payload += 0x62.toByte()
        payload += 0x18.toByte()
        payload += 0x19.toByte()
        mockBlocks().forEach { v ->
            val raw = (v * 12800.0).toInt().coerceIn(0, 65535)
            payload += (raw shr 8).toByte()
            payload += (raw and 0xFF).toByte()
        }
        return frame("74F", payload.toByteArray())
    }

    private fun mode22Cells(): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val payload = ArrayList<Byte>()
        payload += 0x62.toByte()
        payload += 0x18.toByte()
        payload += 0x2E.toByte()
        repeat(16) { i ->
            val v = 3.70 + (i % 3) * 0.01
            val raw = (v * 65535.0 / 5.0).toInt()
            payload += (raw shr 8).toByte()
            payload += (raw and 0xFF).toByte()
        }
        return frame("74F", payload.toByteArray())
    }

    private fun mode22Temps(): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val payload = ArrayList<Byte>()
        payload += 0x62.toByte()
        payload += 0x18.toByte()
        payload += 0x14.toByte()
        listOf(29.0, 30.0, 31.2, 30.4).forEach { c ->
            val raw = ((c + 50.0) * 65535.0 / 255.9).toInt()
            payload += (raw shr 8).toByte()
            payload += (raw and 0xFF).toByte()
        }
        return frame("74F", payload.toByteArray())
    }

    private fun mode22Current(): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val raw = ((drive().packA + 327.68) * 100).toInt()
        return frame(
            "74F",
            byteArrayOf(0x62, 0x18, 0x1D, (raw shr 8).toByte(), (raw and 0xFF).toByte()),
        )
    }

    private fun mode22Mg(canId: String, didLo: Int, rpm: Double, nm: Double): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val rawRpm = (rpm + 32768).toInt().coerceIn(0, 65535)
        val rawTq = ((nm + 4096.0) * 8.0).toInt().coerceIn(0, 65535)
        val data = byteArrayOf(
            (rawRpm shr 8).toByte(), (rawRpm and 0xFF).toByte(),
            0, 0, 0, 0,
            (rawTq shr 8).toByte(), (rawTq and 0xFF).toByte(),
        )
        return frame(canId, byteArrayOf(0x62, 0x10, didLo.toByte()) + data)
    }

    private fun mode22Temp(canId: String, didLo: Int, c: Double): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        return frame(canId, byteArrayOf(0x62, 0x10, didLo.toByte(), (c + 40).toInt().toByte()))
    }

    private fun mode227A53(): String {
        if (profile.id != VehicleProfiles.ES_300H_2019.id) return "NO DATA"
        val c = (drive().packV / 4.0).toInt().coerceIn(0, 255)
        return frame("74F", byteArrayOf(0x62, 0x7A, 0x53, 0x00, 0x00, c.toByte()))
    }

    private fun mockBlocks(): List<Double> {
        val spread = drive().blockSpreadV
        return if (profile.id == VehicleProfiles.ES_300H_2019.id) {
            // 2020 ES NiMH Techstream: blocks 1,2,9,10,11 ~16 V; 3–8 ~32 V.
            val base = listOf(16.10, 16.04, 32.12, 32.06, 32.18, 32.02, 32.08, 32.14, 16.06, 16.12, 16.02)
            base.mapIndexed { i, v -> v + if (i == 0) 0.0 else spread * ((i % 3) - 1) / 2.0 }
        } else {
            List(16) { i -> 14.40 + if (i == 0) 0.0 else spread * ((i % 5) - 2) / 4.0 }
        }
    }

    private fun socByte(): Byte = (drive().soc * 255.0 / 100.0).toInt().toByte()

    private fun onHybrid21(): Boolean =
        profile.hybridSupported && (header == "7E2" || header == "7DF")

    private fun drive(): DriveSample {
        val phase = when {
            tick < 90 -> DemoPhase.ASSIST
            else -> when ((tick / 70) % 4) {
                0 -> DemoPhase.EV
                1 -> DemoPhase.ASSIST
                2 -> DemoPhase.CHARGE
                else -> DemoPhase.REGEN
            }
        }
        val wobble = sin(tick / 9.0)
        val packV = if (profile.id.startsWith("es")) 244.8 else 230.4
        return when (phase) {
            DemoPhase.EV -> DriveSample(
                phase, iceRpm = 0.0, speedKmh = 32, packA = 18.0 + wobble * 2, packV = packV - 1.2,
                soc = 57.5, mg1Rpm = 1200.0, mg2Rpm = 2100.0, mg1TorqueNm = -4.0, mg2TorqueNm = 48.0,
                mg1TempC = 42.0, mg2TempC = 46.0, inv1C = 38.0, inv2C = 41.0, invCoolantC = 36.0,
                blockSpreadV = 0.12,
            )
            DemoPhase.ASSIST -> DriveSample(
                phase, iceRpm = 1450.0 + wobble * 80, speedKmh = 48, packA = 22.0 + wobble * 3, packV = packV - 2.0,
                soc = 56.8, mg1Rpm = 3200.0, mg2Rpm = 3400.0, mg1TorqueNm = -18.0, mg2TorqueNm = 72.0,
                mg1TempC = 48.0, mg2TempC = 52.0, inv1C = 44.0, inv2C = 47.0, invCoolantC = 39.0,
                blockSpreadV = 0.22,
            )
            DemoPhase.CHARGE -> DriveSample(
                phase, iceRpm = 1300.0, speedKmh = 40, packA = -16.0 + wobble, packV = packV + 1.0,
                soc = 58.4, mg1Rpm = 4100.0, mg2Rpm = 2800.0, mg1TorqueNm = -28.0, mg2TorqueNm = 20.0,
                mg1TempC = 50.0, mg2TempC = 49.0, inv1C = 46.0, inv2C = 45.0, invCoolantC = 40.0,
                blockSpreadV = 0.14,
            )
            DemoPhase.REGEN -> DriveSample(
                phase, iceRpm = 0.0, speedKmh = 36, packA = -24.0 + wobble * 2, packV = packV + 2.0,
                soc = 59.1, mg1Rpm = 800.0, mg2Rpm = 2400.0, mg1TorqueNm = 2.0, mg2TorqueNm = -36.0,
                mg1TempC = 44.0, mg2TempC = 50.0, inv1C = 42.0, inv2C = 46.0, invCoolantC = 38.0,
                blockSpreadV = 0.16,
            )
        }
    }

    private fun frame(canId: String, payload: ByteArray): String {
        if (!headers) {
            return Hex.toHex(payload, spaced = spaces)
        }
        val all = IsoTpAssembler.encodeAth1(canId, payload)
        val encoded = if (continues(canId)) all else all.substringBefore('\r')
        return if (spaces) {
            encoded.split('\r').joinToString("\r") { line ->
                val id = line.take(3)
                val rest = line.drop(3)
                id + " " + rest.chunked(2).joinToString(" ")
            }
        } else {
            encoded
        }
    }

    /** True when the answering ECU gets a "continue" and sends the rest of a long reply. */
    private fun continues(canId: String): Boolean {
        if (!userFlowControl) return true
        val requestId = canId.toInt(16) - 8
        return flowHeader?.toIntOrNull(16) == requestId && flowData?.startsWith("30") == true
    }

    private enum class DemoPhase { EV, ASSIST, CHARGE, REGEN }

    private data class DriveSample(
        val phase: DemoPhase,
        val iceRpm: Double,
        val speedKmh: Int,
        val packA: Double,
        val packV: Double,
        val soc: Double,
        val mg1Rpm: Double,
        val mg2Rpm: Double,
        val mg1TorqueNm: Double,
        val mg2TorqueNm: Double,
        val mg1TempC: Double,
        val mg2TempC: Double,
        val inv1C: Double,
        val inv2C: Double,
        val invCoolantC: Double,
        val blockSpreadV: Double,
    ) {
        /** Raw pedal sensor: 16 % is a released pedal. */
        val pedalPct: Double
            get() = when (phase) {
                DemoPhase.EV -> 24.0
                DemoPhase.ASSIST -> 34.0
                DemoPhase.CHARGE -> 26.0
                DemoPhase.REGEN -> 16.0
            }
    }
}
