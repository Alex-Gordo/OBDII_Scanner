package dev.is300h.obd.session

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.NamedTemp
import dev.is300h.obd.pid.ToyotaHybridDecoder
import dev.is300h.obd.pid.ToyotaInverterDecoder
import dev.is300h.obd.pid.ToyotaMode22Decoder
import dev.is300h.obd.pid.ToyotaPackDecoder
import dev.is300h.obd.pid.ToyotaPowertrainDecoder
import dev.is300h.obd.vehicle.BlockDecodeStyle
import dev.is300h.obd.vehicle.HybridDecoderKind.*
import dev.is300h.obd.vehicle.HybridQuery

/** Turns the reply to one [HybridQuery] into a partial [HybridSnapshot] with a status for that PID. */
internal object HybridQueryDecoder {
    fun decode(query: HybridQuery, payload: ByteArray, style: BlockDecodeStyle): HybridSnapshot {
        val id = query.id
        return when (query.decoder) {
            MODE21_2181_BLOCKS -> ToyotaHybridDecoder.decode2181(payload, style)
            MODE22_1819_BLOCK_AVG -> ToyotaMode22Decoder.decode221819(payload)
            MODE22_182E_CELLS -> ToyotaMode22Decoder.decode22182E(payload)
            MODE21_2187_TEMPS -> temps(id, ToyotaPackDecoder.decode2187(payload))
            MODE22_1814_TEMPS -> temps(id, ToyotaMode22Decoder.decode221814(payload))
            MODE21_2101_SOC -> soc(id, ToyotaPackDecoder.decode2101Soc(payload), "2101")
            MODE01_015B_SOC -> soc(id, ToyotaPackDecoder.decode015BSoc(payload), "015B")
            MODE22_1F5B_SOC -> soc(id, ToyotaMode22Decoder.decode221F5B(payload), "221F5B")
            MODE22_7A76_SOC -> soc(id, ToyotaMode22Decoder.decode227A76Soc(payload), "227A76")
            MODE21_2198_CURRENT_SOC -> pack2198(id, ToyotaPackDecoder.decode2198Full(payload))
            MODE01_019A_HEV -> pack019A(id, ToyotaPowertrainDecoder.decode019A(payload))
            MODE22_181D_CURRENT -> one(id, ToyotaMode22Decoder.decode22181D(payload)) { HybridSnapshot(packCurrentA = it) }
            MODE22_7A53_VOLTAGE -> one(id, ToyotaMode22Decoder.decode227A53Voltage(payload)) { HybridSnapshot(packVoltageV = it) }
            MODE21_2161_MG1 -> mg(id, ToyotaPowertrainDecoder.decodeMode21Mg(payload, 0x61), mg1 = true)
            MODE21_2162_MG2 -> mg(id, ToyotaPowertrainDecoder.decodeMode21Mg(payload, 0x62), mg1 = false)
            MODE21_2167_MG1_TORQUE ->
                one(id, ToyotaPowertrainDecoder.decodeMode21Torque(payload, 0x67)) { HybridSnapshot(mg1TorqueNm = it) }
            MODE21_2168_MG2_TORQUE ->
                one(id, ToyotaPowertrainDecoder.decodeMode21Torque(payload, 0x68)) { HybridSnapshot(mg2TorqueNm = it) }
            MODE22_10A0_MG1 -> mode22Mg(id, ToyotaPowertrainDecoder.decodeMode22Mg(payload, 0x10, 0xA0), mg1 = true)
            MODE22_10A1_MG2 -> mode22Mg(id, ToyotaPowertrainDecoder.decodeMode22Mg(payload, 0x10, 0xA1), mg1 = false)
            MODE21_2170_INV1 -> inverter1(id, ToyotaInverterDecoder.decodeMode21TempA(payload, 0x70))
            MODE21_2171_INV2 -> inverter2(id, ToyotaInverterDecoder.decodeMode21TempA(payload, 0x71))
            MODE21_2175_INV_COOLANT -> coolant(id, ToyotaInverterDecoder.decode2175Coolant(payload))
            MODE22_10A4_INV1 -> inverter1(id, ToyotaInverterDecoder.decodeMode22Temp(payload, 0x10, 0xA4))
            MODE22_10A5_INV2 -> inverter2(id, ToyotaInverterDecoder.decodeMode22Temp(payload, 0x10, 0xA5))
            MODE22_10B2_COOLANT -> coolant(id, ToyotaInverterDecoder.decodeMode22Temp(payload, 0x10, 0xB2))
            MODE21_2195_IR -> resistances(id, ToyotaPackDecoder.decode2195Resistances(payload))
            MODE21_219B_FAN -> one(id, ToyotaInverterDecoder.decode219BFanMode(payload)) { HybridSnapshot(coolingFanMode = it) }
        }
    }

    private fun status(id: String, ok: Boolean) = mapOf(id to if (ok) "ok" else "no response")

    private fun <T : Any> one(id: String, value: T?, build: (T) -> HybridSnapshot): HybridSnapshot =
        (value?.let(build) ?: HybridSnapshot()).copy(pidStatus = status(id, value != null))

    private fun inverter1(id: String, celsius: Double?) = one(id, celsius) { HybridSnapshot(inverterMg1TempC = it) }

    private fun inverter2(id: String, celsius: Double?) = one(id, celsius) { HybridSnapshot(inverterMg2TempC = it) }

    private fun coolant(id: String, celsius: Double?) = one(id, celsius) { HybridSnapshot(inverterCoolantC = it) }

    private fun soc(id: String, soc: Double?, source: String) =
        one(id, soc) { HybridSnapshot(socPercent = it, socSource = source) }

    private fun temps(id: String, temps: List<NamedTemp>) =
        HybridSnapshot(temperaturesC = temps, pidStatus = status(id, temps.isNotEmpty()))

    private fun resistances(id: String, ohms: List<Double>) = HybridSnapshot(
        blockResistancesOhm = ohms,
        pidStatus = mapOf(id to if (ohms.isEmpty()) "no response" else "ok (${ohms.size})"),
    )

    private fun pack2198(id: String, pack: ToyotaPackDecoder.Pack2198) = HybridSnapshot(
        packCurrentA = pack.currentA,
        socMinPercent = pack.socMinPercent,
        socMaxPercent = pack.socMaxPercent,
        chargeLimitKw = pack.chargeLimitKw,
        dischargeLimitKw = pack.dischargeLimitKw,
        pidStatus = status(id, pack.currentA != null),
    )

    private fun pack019A(id: String, pack: Pair<Double?, Double?>) = HybridSnapshot(
        packVoltageV = pack.first,
        packCurrentA = pack.second,
        packPowerKw = HybridSnapshot.packPowerKw(pack.first, pack.second),
        pidStatus = status(id, pack.first != null || pack.second != null),
    )

    private fun mg(id: String, channel: ToyotaPowertrainDecoder.MgChannel?, mg1: Boolean) = one(id, channel) {
        if (mg1) HybridSnapshot(mg1TempC = it.tempC, mg1Rpm = it.rpm) else HybridSnapshot(mg2TempC = it.tempC, mg2Rpm = it.rpm)
    }

    private fun mode22Mg(id: String, reading: Pair<Double?, Double?>, mg1: Boolean): HybridSnapshot {
        val (rpm, torque) = reading
        val status = status(id, rpm != null || torque != null)
        return if (mg1) HybridSnapshot(mg1Rpm = rpm, mg1TorqueNm = torque, pidStatus = status)
        else HybridSnapshot(mg2Rpm = rpm, mg2TorqueNm = torque, pidStatus = status)
    }
}
