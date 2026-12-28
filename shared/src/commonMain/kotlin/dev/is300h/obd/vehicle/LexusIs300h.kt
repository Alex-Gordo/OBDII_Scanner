package dev.is300h.obd.vehicle

/**
 * 2019 Lexus IS 300h, XE30, 2AR-FSE, THS II.
 * Pack: NiMH, 32 modules × 7.2 V = 230.4 V. Community OBD "blocks" are
 * usually module pairs (~14.4 V), so ~16 blocks is the working guess.
 * Pre-TNGA; typically no central gateway on the OBD port.
 */
internal fun lexusIs300h() = VehicleProfile(
    id = "is300h_2019",
    displayName = "Lexus IS 300h (2019)",
    summary = "XE30 · 2AR-FSE · NiMH 230.4 V · hybrid ECU 7E2→7EA",
    hybridSupported = true,
    communitySourced = true,
    hasCentralGateway = false,
    expectedBlockCount = 16,
    blockStyle = BlockDecodeStyle(5.0, 25.0, minCount = 16),
    hybridQueries = listOf(
        HybridQuery("2181", "7E2", "7EA", "2181", HybridDecoderKind.MODE21_2181_BLOCKS, optional = false),
        HybridQuery("2187", "7E2", "7EA", "2187", HybridDecoderKind.MODE21_2187_TEMPS),
        HybridQuery("015B", "7E2", "7EA", "015B", HybridDecoderKind.MODE01_015B_SOC),
        HybridQuery("2101", "7E2", "7EA", "2101", HybridDecoderKind.MODE21_2101_SOC),
        HybridQuery("2198", "7E2", "7EA", "2198", HybridDecoderKind.MODE21_2198_CURRENT_SOC),
        HybridQuery("019A", "7E2", "7EA", "019A", HybridDecoderKind.MODE01_019A_HEV),
    ),
    powertrainQueries = mode21PowertrainQueries(),
    notes = listOf(
        "Hybrid PIDs are community-sourced (public Torque lists, Pelican, forums) and unverified on this car.",
        "2181 formula: (A*256+B)*79.99/65535 V per block.",
        "Parse however many blocks come back; 16 is a guess from 32 NiMH modules.",
        "See PIDS.md for sources and confidence levels.",
    ),
)

internal fun mode21PowertrainQueries(): List<HybridQuery> = listOf(
    HybridQuery("2161", "7E2", "7EA", "2161", HybridDecoderKind.MODE21_2161_MG1),
    HybridQuery("2162", "7E2", "7EA", "2162", HybridDecoderKind.MODE21_2162_MG2),
    HybridQuery("2167", "7E2", "7EA", "2167", HybridDecoderKind.MODE21_2167_MG1_TORQUE),
    HybridQuery("2168", "7E2", "7EA", "2168", HybridDecoderKind.MODE21_2168_MG2_TORQUE),
    HybridQuery("2170", "7E2", "7EA", "2170", HybridDecoderKind.MODE21_2170_INV1),
    HybridQuery("2171", "7E2", "7EA", "2171", HybridDecoderKind.MODE21_2171_INV2),
    HybridQuery("2175", "7E2", "7EA", "2175", HybridDecoderKind.MODE21_2175_INV_COOLANT),
    HybridQuery("2195", "7E2", "7EA", "2195", HybridDecoderKind.MODE21_2195_IR),
    HybridQuery("219B", "7E2", "7EA", "219B", HybridDecoderKind.MODE21_219B_FAN),
)
