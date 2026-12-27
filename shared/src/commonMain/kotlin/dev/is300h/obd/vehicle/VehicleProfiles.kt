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

    val IS_300H_2019 = lexusIs300h()

    val ES_300H_2019 = lexusEs300h()

    val ALL: List<VehicleProfile> = listOf(IS_300H_2019, ES_300H_2019, GENERIC)

    fun byId(id: String): VehicleProfile = ALL.firstOrNull { it.id == id } ?: GENERIC
}
