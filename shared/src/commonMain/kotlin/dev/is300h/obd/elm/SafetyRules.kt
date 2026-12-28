package dev.is300h.obd.elm

/** The allowlists behind [SafetyFilter]. Adding an entry here widens what may reach the car. */
internal object SafetyRules {
    /** SAE and Toyota services this app may send. Anything else is rejected. */
    val ALLOWED_SERVICES = setOf(
        0x01, // Current data
        0x02, // Freeze frame
        0x03, // Stored DTCs
        0x05, // Oxygen sensor monitoring
        0x06, // On-board monitoring
        0x07, // Pending DTCs
        0x09, // Vehicle information
        0x0A, // Permanent DTCs
        0x13, // Toyota enhanced DTC read, kept for the hybrid profile
        0x21, // Toyota data list read
        0x22, // Read data by identifier
    )

    /**
     * Whole requests from services that stay blocked otherwise. "19 02" lists codes, and
     * 0D asks for the failing, pending, and confirmed ones. Approved by the owner on 28 Dec 2026.
     */
    val ALLOWED_REQUESTS = setOf("19020D")

    val EXPLORER_SERVICES = setOf(0x01, 0x03, 0x07, 0x09, 0x0A, 0x13, 0x21, 0x22)

    /** Adapter setup this app needs, plus harmless identification reads. */
    val ALLOWED_AT = setOf(
        "ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATAT1", "ATCAF1", "ATSP6", // init
        "ATAR", "ATFCSM0", "ATFCSM1", "ATFCSD300000", // ECU selection; 30 00 00 = continue, no delay
        "ATI", "ATRV", "ATDP", "ATDPN", // identity, supply voltage, protocol
    )

    val ALLOWED_AT_WITH_HEADER = listOf("ATSH", "ATCRA", "ATFCSH")

    /** 11-bit IDs used for diagnostics. Lower IDs carry the car's own control traffic. */
    val DIAGNOSTIC_IDS = 0x700..0x7FF

    /**
     * Toyota shares 750 between several ECUs and reads the first byte as the ECU
     * number. The adapter puts the length there, so "0104" (sent as 02 01 04)
     * would mean "ECU 2, length 1, service 04", clear DTCs.
     */
    const val SHARED_TOYOTA_ID = 0x750

    fun controlReason(command: String): String? {
        if (command.any { it.code < 0x20 || it.code == 0x7F }) {
            return "Command contains a line break or control character"
        }
        return null
    }
}
