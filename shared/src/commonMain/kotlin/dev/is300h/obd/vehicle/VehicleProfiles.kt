package dev.is300h.obd.vehicle

/**
 * Built-in profiles. Hybrid PIDs are community-sourced and unverified on the
 * owner's cars. See PIDS.md for sources and confidence levels.
 */
object VehicleProfiles {
    val GENERIC = VehicleProfile(
        id = "generic",
        displayName = "Generic OBD-II",
        summary = "SAE Mode 01 live data only. No hybrid battery PIDs.",
        hybridSupported = false,
        communitySourced = false,
        hasCentralGateway = false,
        expectedBlockCount = null,
        blockStyle = BlockDecodeStyle(5.0, 25.0),
        hybridQueries = emptyList(),
        notes = listOf("Standard Mode 01 formulas are SAE J1979."),
    )

    /**
     * 2019 Lexus IS 300h, XE30, 2AR-FSE, THS II.
     * Pack: NiMH, 32 modules × 7.2 V = 230.4 V. Community OBD "blocks" are
     * usually module pairs (~14.4 V), so ~16 blocks is the working guess.
     * Pre-TNGA; typically no central gateway on the OBD port.
     */
    val IS_300H_2019 = VehicleProfile(
        id = "is300h_2019",
        displayName = "Lexus IS 300h (2019)",
        summary = "XE30 · 2AR-FSE · NiMH 230.4 V · hybrid ECU 7E2→7EA",
        hybridSupported = true,
        communitySourced = true,
        hasCentralGateway = false,
        expectedBlockCount = 16,
        blockStyle = BlockDecodeStyle(5.0, 25.0),
        hybridQueries = listOf(
            HybridQuery("2181", "7E2", "7EA", "2181", HybridDecoderKind.MODE21_2181_BLOCKS, optional = false),
            HybridQuery("2187", "7E2", "7EA", "2187", HybridDecoderKind.MODE21_2187_TEMPS),
            HybridQuery("015B", "7E2", "7EA", "015B", HybridDecoderKind.MODE01_015B_SOC),
            HybridQuery("2101", "7E2", "7EA", "2101", HybridDecoderKind.MODE21_2101_SOC),
            HybridQuery("2198", "7E2", "7EA", "2198", HybridDecoderKind.MODE21_2198_CURRENT_SOC),
            HybridQuery("019A", "7E2", "7EA", "019A", HybridDecoderKind.MODE01_019A_HEV),
        ),
        powertrainQueries = isPowertrain(),
        notes = listOf(
            "Hybrid PIDs are community-sourced (public Torque lists, Pelican, forums) and unverified on this car.",
            "2181 formula: (A*256+B)*79.99/65535 V per block.",
            "Parse however many blocks come back; 16 is a guess from 32 NiMH modules.",
            "See PIDS.md for sources and confidence levels.",
        ),
    )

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
    val ES_300H_2019 = VehicleProfile(
        id = "es300h_2019",
        displayName = "Lexus ES 300h (2019+)",
        summary = "XZ10 TNGA-K · A25A-FXS · NiMH or Li-ion 244.8 V · CGW possible",
        hybridSupported = true,
        communitySourced = true,
        hasCentralGateway = true,
        expectedBlockCount = 17,
        blockStyle = BlockDecodeStyle(5.0, 40.0),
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
        powertrainQueries = isPowertrain() + esTngaFallbacks(),
        notes = listOf(
            "ES 300h PIDs are community-sourced / unverified. Confirm chemistry (NiMH vs Li-ion) on the car.",
            "Older ES community logs showed 17 blocks on 2181; 2020 NiMH Techstream lists 11 sense blocks (~16 V or ~32 V).",
            "If 7E2 Mode 21 returns NO DATA, the poller tries 7D2 and 747 Mode 22 fallbacks.",
            "CGW: requests usually pass through, but some ECUs/addresses differ and polling is slower. Use the raw terminal to explore.",
            "See PIDS.md for sources and confidence levels.",
        ),
    )

    val ALL: List<VehicleProfile> = listOf(IS_300H_2019, ES_300H_2019, GENERIC)

    fun byId(id: String): VehicleProfile = ALL.firstOrNull { it.id == id } ?: GENERIC

    private fun isPowertrain(): List<HybridQuery> = listOf(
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

    private fun esTngaFallbacks(): List<HybridQuery> = listOf(
        HybridQuery("2210A0", "7D2", "7DA", "2210A0", HybridDecoderKind.MODE22_10A0_MG1),
        HybridQuery("2210A1", "7D2", "7DA", "2210A1", HybridDecoderKind.MODE22_10A1_MG2),
        HybridQuery("2210A4", "7D2", "7DA", "2210A4", HybridDecoderKind.MODE22_10A4_INV1),
        HybridQuery("2210A5", "7D2", "7DA", "2210A5", HybridDecoderKind.MODE22_10A5_INV2),
        HybridQuery("2210B2", "7D2", "7DA", "2210B2", HybridDecoderKind.MODE22_10B2_COOLANT),
        HybridQuery("227A76", "747", "74F", "227A76", HybridDecoderKind.MODE22_7A76_SOC),
        HybridQuery("227A53", "747", "74F", "227A53", HybridDecoderKind.MODE22_7A53_VOLTAGE),
    )
}
