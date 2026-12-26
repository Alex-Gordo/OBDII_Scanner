package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.ToyotaHybridDecoder
import dev.is300h.obd.pid.ToyotaPowertrainDecoder
import dev.is300h.obd.vehicle.HybridDecoderKind
import dev.is300h.obd.vehicle.HybridQuery
import dev.is300h.obd.vehicle.VehicleProfile
import kotlinx.coroutines.CancellationException

/**
 * Runs a profile's hybrid queries and degrades per PID.
 *
 * A timeout, NO DATA, or unexpected header becomes a status string. The rest of
 * the snapshot is still returned so the UI never crashes on a silent ECU.
 */
class HybridPoller(
    private val session: Elm327Session,
    private val profile: VehicleProfile,
) {
    suspend fun poll(includePowertrain: Boolean = true): HybridSnapshot = session.withBus {
        pollLocked(includePowertrain)
    }

    private suspend fun pollLocked(includePowertrain: Boolean): HybridSnapshot {
        if (!profile.hybridSupported) {
            return HybridSnapshot(notes = listOf("This profile has no hybrid battery PIDs."))
        }
        var snap = HybridSnapshot(notes = profile.notes)
        var currentHeader: String? = null
        val queries = profile.hybridQueries + if (includePowertrain) profile.powertrainQueries else emptyList()
        try {
            for (query in queries) {
                if (currentHeader != query.requestHeader) {
                    session.selectEcu(query.requestHeader, query.responseHeader)
                    currentHeader = query.requestHeader
                }
                snap = snap.merge(runQuery(query))
            }
        } finally {
            try {
                session.restoreFunctional()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
            }
        }
        return snap
    }

    private suspend fun runQuery(query: HybridQuery): HybridSnapshot {
        val raw = try {
            session.send(query.request, timeoutMs = if (profile.hasCentralGateway) 6_000 else 4_000)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            return HybridSnapshot(
                pidStatus = mapOf(query.id to "error: ${t.message}"),
                raw = mapOf(query.id to t.message.orEmpty()),
            )
        }
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) {
            return HybridSnapshot(
                pidStatus = mapOf(query.id to "no response"),
                raw = mapOf(query.id to raw),
            )
        }
        return decode(query, raw).copy(raw = mapOf(query.id to raw))
    }

    private fun decode(query: HybridQuery, raw: String): HybridSnapshot {
        val requestBytes = Hex.parseBytes(query.request)
        val sid = requestBytes[0].toInt() and 0xFF
        val positive = sid + 0x40
        val pidBytes = requestBytes.copyOfRange(1, requestBytes.size)
        val payload = ToyotaHybridDecoder.payloadFromRaw(
            raw = raw,
            positiveSid = positive,
            pidBytes = pidBytes,
            preferCanId = query.responseHeader,
            request = query.request,
        )
        if (payload == null) {
            return HybridSnapshot(pidStatus = mapOf(query.id to "no response"))
        }
        return when (query.decoder) {
            HybridDecoderKind.MODE21_2181_BLOCKS ->
                ToyotaHybridDecoder.decode2181(payload, profile.blockStyle)
            HybridDecoderKind.MODE21_2187_TEMPS -> {
                val temps = ToyotaHybridDecoder.decode2187(payload)
                HybridSnapshot(
                    temperaturesC = temps,
                    pidStatus = mapOf(query.id to if (temps.isEmpty()) "no response" else "ok"),
                )
            }
            HybridDecoderKind.MODE21_2101_SOC -> socSnap(query.id, ToyotaHybridDecoder.decode2101Soc(payload), "2101")
            HybridDecoderKind.MODE21_2198_CURRENT_SOC -> {
                val pack = ToyotaHybridDecoder.decode2198Full(payload)
                HybridSnapshot(
                    packCurrentA = pack.currentA,
                    socMinPercent = pack.socMinPercent,
                    socMaxPercent = pack.socMaxPercent,
                    chargeLimitKw = pack.chargeLimitKw,
                    dischargeLimitKw = pack.dischargeLimitKw,
                    pidStatus = mapOf(query.id to if (pack.currentA == null) "no response" else "ok"),
                )
            }
            HybridDecoderKind.MODE01_015B_SOC -> socSnap(query.id, ToyotaHybridDecoder.decode015BSoc(payload), "015B")
            HybridDecoderKind.MODE01_019A_HEV -> {
                val (voltage, current) = ToyotaPowertrainDecoder.decode019A(payload)
                HybridSnapshot(
                    packVoltageV = voltage,
                    packCurrentA = current,
                    packPowerKw = HybridSnapshot.packPowerKw(voltage, current),
                    pidStatus = mapOf(query.id to if (voltage == null && current == null) "no response" else "ok"),
                )
            }
            HybridDecoderKind.MODE22_1F5B_SOC -> socSnap(query.id, ToyotaHybridDecoder.decode221F5B(payload), "221F5B")
            HybridDecoderKind.MODE22_1819_BLOCK_AVG -> ToyotaHybridDecoder.decode221819(payload)
            HybridDecoderKind.MODE22_182E_CELLS -> ToyotaHybridDecoder.decode22182E(payload)
            HybridDecoderKind.MODE22_1814_TEMPS -> {
                val temps = ToyotaHybridDecoder.decode221814(payload)
                HybridSnapshot(
                    temperaturesC = temps,
                    pidStatus = mapOf(query.id to if (temps.isEmpty()) "no response" else "ok"),
                )
            }
            HybridDecoderKind.MODE22_181D_CURRENT -> {
                val current = ToyotaHybridDecoder.decode22181D(payload)
                HybridSnapshot(
                    packCurrentA = current,
                    pidStatus = mapOf(query.id to if (current == null) "no response" else "ok"),
                )
            }
            HybridDecoderKind.MODE21_2161_MG1 -> mgSnap(query.id, ToyotaPowertrainDecoder.decodeMode21Mg(payload, 0x61), mg1 = true)
            HybridDecoderKind.MODE21_2162_MG2 -> mgSnap(query.id, ToyotaPowertrainDecoder.decodeMode21Mg(payload, 0x62), mg1 = false)
            HybridDecoderKind.MODE21_2167_MG1_TORQUE -> {
                val t = ToyotaPowertrainDecoder.decodeMode21Torque(payload, 0x67)
                HybridSnapshot(mg1TorqueNm = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE21_2168_MG2_TORQUE -> {
                val t = ToyotaPowertrainDecoder.decodeMode21Torque(payload, 0x68)
                HybridSnapshot(mg2TorqueNm = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE21_2170_INV1 -> {
                val t = ToyotaPowertrainDecoder.decodeMode21TempA(payload, 0x70)
                HybridSnapshot(inverterMg1TempC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE21_2171_INV2 -> {
                val t = ToyotaPowertrainDecoder.decodeMode21TempA(payload, 0x71)
                HybridSnapshot(inverterMg2TempC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE21_2175_INV_COOLANT -> {
                val t = ToyotaPowertrainDecoder.decode2175Coolant(payload)
                HybridSnapshot(inverterCoolantC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE21_2195_IR -> {
                val r = ToyotaPowertrainDecoder.decode2195Resistances(payload)
                HybridSnapshot(
                    blockResistancesOhm = r,
                    pidStatus = mapOf(query.id to if (r.isEmpty()) "no response" else "ok (${r.size})"),
                )
            }
            HybridDecoderKind.MODE21_219B_FAN -> {
                val mode = ToyotaPowertrainDecoder.decode219BFanMode(payload)
                HybridSnapshot(coolingFanMode = mode, pidStatus = status(query.id, mode != null))
            }
            HybridDecoderKind.MODE22_10A0_MG1 -> mode22Mg(query.id, payload, 0x10, 0xA0, mg1 = true)
            HybridDecoderKind.MODE22_10A1_MG2 -> mode22Mg(query.id, payload, 0x10, 0xA1, mg1 = false)
            HybridDecoderKind.MODE22_10A4_INV1 -> {
                val t = ToyotaPowertrainDecoder.decodeMode22Temp(payload, 0x10, 0xA4)
                HybridSnapshot(inverterMg1TempC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE22_10A5_INV2 -> {
                val t = ToyotaPowertrainDecoder.decodeMode22Temp(payload, 0x10, 0xA5)
                HybridSnapshot(inverterMg2TempC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE22_10B2_COOLANT -> {
                val t = ToyotaPowertrainDecoder.decodeMode22Temp(payload, 0x10, 0xB2)
                HybridSnapshot(inverterCoolantC = t, pidStatus = status(query.id, t != null))
            }
            HybridDecoderKind.MODE22_7A76_SOC -> socSnap(query.id, ToyotaPowertrainDecoder.decode227A76Soc(payload), "227A76")
            HybridDecoderKind.MODE22_7A53_VOLTAGE -> {
                val v = ToyotaPowertrainDecoder.decode227A53Voltage(payload)
                HybridSnapshot(packVoltageV = v, pidStatus = status(query.id, v != null))
            }
        }
    }

    private fun socSnap(id: String, soc: Double?, source: String) = HybridSnapshot(
        socPercent = soc,
        socSource = if (soc != null) source else null,
        pidStatus = status(id, soc != null),
    )

    private fun mgSnap(id: String, channel: ToyotaPowertrainDecoder.MgChannel?, mg1: Boolean): HybridSnapshot {
        if (channel == null) return HybridSnapshot(pidStatus = status(id, false))
        return if (mg1) {
            HybridSnapshot(mg1TempC = channel.tempC, mg1Rpm = channel.rpm, pidStatus = status(id, true))
        } else {
            HybridSnapshot(mg2TempC = channel.tempC, mg2Rpm = channel.rpm, pidStatus = status(id, true))
        }
    }

    private fun mode22Mg(id: String, payload: ByteArray, hi: Int, lo: Int, mg1: Boolean): HybridSnapshot {
        val (rpm, torque) = ToyotaPowertrainDecoder.decodeMode22Mg(payload, hi, lo)
        val ok = rpm != null || torque != null
        return if (mg1) {
            HybridSnapshot(mg1Rpm = rpm, mg1TorqueNm = torque, pidStatus = status(id, ok))
        } else {
            HybridSnapshot(mg2Rpm = rpm, mg2TorqueNm = torque, pidStatus = status(id, ok))
        }
    }

    private fun status(id: String, ok: Boolean) = mapOf(id to if (ok) "ok" else "no response")
}
