package dev.is300h.obd.vehicle

/**
 * 2019+ / 2021 Lexus ES 300h, XZ10, TNGA-K, A25A-FXS, THS gen 4.
 *
 * Chemistry depends on market: US 2019–2020 NiMH, US 2021+ often Li-ion,
 * many other markets stay NiMH. Nominal pack is 244.8 V either way.
 *
 * Addresses (community / Pelican / opendbc, unverified on this car):
 *  - 7E2→7EA Mode 21 2181 block voltages (still listed for 2019–2026 ES)
 *  - 7D2→7DA Mode 22 1F5B SOC and 10A1 MG2 (TNGA hybrid control)
 *  - 747→74F Mode 22 1819 / 182E / 1814 / 181D battery ECU (Li-ion cells)
 *
 * 2019+ Toyotas often put a Central Gateway (CGW) on the OBD port.
 * Diagnostic requests usually still pass, but some addresses differ and
 * the gateway rate-limits OBD. Missing PIDs show "no response".
 */
internal fun lexusEs300h() = VehicleProfile(
    id = "es300h_2019",
    displayName = "Lexus ES 300h (2019+)",
    summary = "XZ10 TNGA-K · A25A-FXS · NiMH or Li-ion 244.8 V · CGW possible",
    hybridSupported = true,
    communitySourced = true,
    hasCentralGateway = true,
    expectedBlockCount = 17,
    blockStyle = BlockDecodeStyle(5.0, 40.0, minCount = 11),
    hybridQueries = listOf(
        HybridQuery("2181", "7E2", "7EA", "2181", HybridDecoderKind.MODE21_2181_BLOCKS),
        HybridQuery("2187", "7E2", "7EA", "2187", HybridDecoderKind.MODE21_2187_TEMPS),
        HybridQuery("015B", "7E2", "7EA", "015B", HybridDecoderKind.MODE01_015B_SOC),
        HybridQuery("2101", "7E2", "7EA", "2101", HybridDecoderKind.MODE21_2101_SOC),
        HybridQuery("2198", "7E2", "7EA", "2198", HybridDecoderKind.MODE21_2198_CURRENT_SOC),
        HybridQuery("019A", "7E2", "7EA", "019A", HybridDecoderKind.MODE01_019A_HEV),
        HybridQuery("221F5B", "7D2", "7DA", "221F5B", HybridDecoderKind.MODE22_1F5B_SOC),
        HybridQuery("221819", "747", "74F", "221819", HybridDecoderKind.MODE22_1819_BLOCK_AVG),
        HybridQuery("22182E", "747", "74F", "22182E", HybridDecoderKind.MODE22_182E_CELLS),
        HybridQuery("221814", "747", "74F", "221814", HybridDecoderKind.MODE22_1814_TEMPS),
        HybridQuery("22181D", "747", "74F", "22181D", HybridDecoderKind.MODE22_181D_CURRENT),
    ),
    powertrainQueries = mode21PowertrainQueries() + tngaFallbackQueries(),
    notes = listOf(
        "ES 300h PIDs are community-sourced / unverified. Confirm chemistry (NiMH vs Li-ion) on the car.",
        "Older ES community logs showed 17 blocks on 2181; 2020 NiMH Techstream lists 11 sense blocks (~16 V or ~32 V).",
        "If 7E2 Mode 21 returns NO DATA, the poller tries 7D2 and 747 Mode 22 fallbacks.",
        "CGW: requests usually pass through, but some ECUs/addresses differ and polling is slower. Use the raw terminal to explore.",
        "See PIDS.md for sources and confidence levels.",
    ),
    engineReads = ES_300H_ENGINE_READS,
)

private fun tngaFallbackQueries(): List<HybridQuery> = listOf(
    HybridQuery("2210A0", "7D2", "7DA", "2210A0", HybridDecoderKind.MODE22_10A0_MG1),
    HybridQuery("2210A1", "7D2", "7DA", "2210A1", HybridDecoderKind.MODE22_10A1_MG2),
    HybridQuery("2210A4", "7D2", "7DA", "2210A4", HybridDecoderKind.MODE22_10A4_INV1),
    HybridQuery("2210A5", "7D2", "7DA", "2210A5", HybridDecoderKind.MODE22_10A5_INV2),
    HybridQuery("2210B2", "7D2", "7DA", "2210B2", HybridDecoderKind.MODE22_10B2_COOLANT),
    HybridQuery("227A76", "747", "74F", "227A76", HybridDecoderKind.MODE22_7A76_SOC),
    HybridQuery("227A53", "747", "74F", "227A53", HybridDecoderKind.MODE22_7A53_VOLTAGE),
)
