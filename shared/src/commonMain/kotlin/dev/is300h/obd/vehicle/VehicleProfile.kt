package dev.is300h.obd.vehicle

import dev.is300h.obd.sensors.EngineRead

/**
 * A vehicle profile tells the poller *where* to ask and *how* to decode.
 *
 * Add a new car by appending a [VehicleProfiles] entry: headers, request bytes,
 * decoder kind, and a note about provenance. The UI picker reads this list.
 */
data class VehicleProfile(
    val id: String,
    val displayName: String,
    val summary: String,
    val hybridSupported: Boolean,
    val communitySourced: Boolean,
    val hasCentralGateway: Boolean,
    val expectedBlockCount: Int?,
    val blockStyle: BlockDecodeStyle,
    val hybridQueries: List<HybridQuery>,
    /** MG / inverter / extra SOC fallbacks. Polled on the overview and HV screens. */
    val powertrainQueries: List<HybridQuery> = emptyList(),
    val notes: List<String>,
    /** Extra engine values, read only while the "All sensors" page is open. */
    val engineReads: List<EngineRead> = emptyList(),
)

data class BlockDecodeStyle(
    val minV: Double,
    val maxV: Double,
    /** The pack has at least this many blocks, so none of these may be left out as an empty slot. */
    val minCount: Int = 0,
)

enum class HybridDecoderKind {
    MODE21_2181_BLOCKS,
    MODE21_2187_TEMPS,
    MODE21_2101_SOC,
    MODE21_2198_CURRENT_SOC,
    MODE01_015B_SOC,
    MODE22_1F5B_SOC,
    MODE22_1819_BLOCK_AVG,
    MODE22_182E_CELLS,
    MODE22_1814_TEMPS,
    MODE22_181D_CURRENT,
    MODE01_019A_HEV,
    MODE21_2161_MG1,
    MODE21_2162_MG2,
    MODE21_2167_MG1_TORQUE,
    MODE21_2168_MG2_TORQUE,
    MODE21_2170_INV1,
    MODE21_2171_INV2,
    MODE21_2175_INV_COOLANT,
    MODE21_2195_IR,
    MODE21_219B_FAN,
    MODE22_10A0_MG1,
    MODE22_10A1_MG2,
    MODE22_10A4_INV1,
    MODE22_10A5_INV2,
    MODE22_10B2_COOLANT,
    MODE22_7A76_SOC,
    MODE22_7A53_VOLTAGE,
}

data class HybridQuery(
    val id: String,
    val requestHeader: String,
    val responseHeader: String,
    /** Hex request without spaces, e.g. "2181" or "221F5B". */
    val request: String,
    val decoder: HybridDecoderKind,
    val optional: Boolean = true,
)
