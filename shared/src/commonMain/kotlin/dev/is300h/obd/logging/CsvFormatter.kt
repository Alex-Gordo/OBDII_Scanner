package dev.is300h.obd.logging

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/**
 * CSV formatting only. File I/O stays on the platform (Android filesDir, later
 * iOS Documents) so commonMain stays portable.
 */
object CsvFormatter {
    fun header(maxBlocks: Int = 20): String {
        val blocks = (1..maxBlocks).joinToString(",") { "block_$it" }
        return "timestamp_ms,profile,rpm,speed_kmh,coolant_c,iat_c,load_pct,throttle_pct,ecu_v,fuel_pct,soc_pct,pack_a,pack_kw,mg1_rpm,mg2_rpm,mg2_nm,block_min,block_max,block_delta,$blocks"
    }

    fun row(
        timestampMs: Long,
        profileId: String,
        live: Mode01Decoder.LiveSample,
        hybrid: HybridSnapshot,
        maxBlocks: Int = 20,
    ): String {
        val blockCells = (0 until maxBlocks).joinToString(",") { i ->
            hybrid.blockVolts.getOrNull(i)?.let { format(it) } ?: ""
        }
        return listOf(
            timestampMs.toString(),
            profileId,
            live.rpm?.let { format(it) } ?: "",
            live.speedKmh?.toString() ?: "",
            live.coolantC?.toString() ?: "",
            live.intakeAirC?.toString() ?: "",
            live.engineLoadPct?.let { format(it) } ?: "",
            live.throttlePct?.let { format(it) } ?: "",
            live.controlModuleVoltage?.let { format(it) } ?: "",
            live.fuelLevelPct?.let { format(it) } ?: "",
            hybrid.socPercent?.let { format(it) } ?: "",
            hybrid.packCurrentA?.let { format(it) } ?: "",
            hybrid.packPowerKw?.let { format(it) } ?: "",
            hybrid.mg1Rpm?.let { format(it) } ?: "",
            hybrid.mg2Rpm?.let { format(it) } ?: "",
            hybrid.mg2TorqueNm?.let { format(it) } ?: "",
            hybrid.minBlockV?.let { format(it) } ?: "",
            hybrid.maxBlockV?.let { format(it) } ?: "",
            hybrid.deltaBlockV?.let { format(it) } ?: "",
            blockCells,
        ).joinToString(",")
    }

    private fun format(value: Double): String {
        val scaled = kotlin.math.round(value * 1000.0) / 1000.0
        return scaled.toString()
    }
}
