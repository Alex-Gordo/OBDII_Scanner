package dev.is300h.obd.elm

/**
 * Read-only safety gate.
 *
 * This starter app is meant to *read* the car: Mode 01 current data, Mode 09
 * vehicle info, Mode 03/07/0A DTCs, Toyota Mode 21 data lists, and UDS Mode 22
 * reads. It must not send write / actuation services. The raw terminal uses the
 * same gate so a mistyped command cannot actuate the car.
 *
 * AT commands configure the adapter, but some of them decide what reaches the
 * car. After ATCAF0 the typed bytes become a raw CAN frame, so "0104" is no
 * longer an engine-load read: it means "length 1, service 04", clear DTCs.
 * ATFCSD (custom flow-control bytes) and ATCEA (extended address) can build the
 * same frame, and ATPP changes the adapter permanently. Only the commands in
 * [SafetyRules.ALLOWED_AT] and a diagnostic-range ATSH / ATCRA / ATFCSH are sent.
 * Embedded CR/LF would end the ELM command and let a second request follow.
 *
 * Mode 22 (ReadDataByIdentifier) is allowed because it is a read. Mode 2E
 * (WriteDataByIdentifier) is blocked. Of UDS 19 only the exact requests in
 * [SafetyRules.ALLOWED_REQUESTS] pass. Services that are not on the read
 * allowlist are rejected even when they are absent from older denylists.
 */
object SafetyFilter {
    data class Decision(val allowed: Boolean, val reason: String? = null)

    fun check(command: String): Decision {
        SafetyRules.controlReason(command)?.let { return Decision(false, it) }
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return Decision(false, "Empty command")
        if (trimmed.startsWith("AT", ignoreCase = true)) return AdapterCommandFilter.checkCommand(trimmed)

        val hex = trimmed.replace(" ", "").uppercase()
        if (hex.isEmpty() || hex.any { it !in "0123456789ABCDEF" }) {
            return Decision(false, "Command is not an AT command or hex OBD request")
        }
        if (hex.length < 2) return Decision(false, "OBD request too short")
        val service = hex.substring(0, 2).toInt(16)
        if (service !in SafetyRules.ALLOWED_SERVICES && hex !in SafetyRules.ALLOWED_REQUESTS) {
            return Decision(
                false,
                "Blocked service 0x${Fmt.hexByte(service)}. This app only sends read requests.",
            )
        }
        return Decision(true)
    }

    /**
     * Explorer / used-car / health tools may only send Mode 01, 03, 07, 09, 0A,
     * 13, 21, or 22 reads. Write, clear, programming, and security access stay blocked.
     */
    fun checkExplorer(command: String): Decision {
        val base = check(command)
        if (!base.allowed) {
            return Decision(
                false,
                base.reason ?: "Blocked. Explorer is read-only (modes 01/03/07/09/0A/13/21/22).",
            )
        }
        val trimmed = command.trim()
        if (trimmed.startsWith("AT", ignoreCase = true)) {
            return Decision(false, "Explorer sends OBD reads, not AT commands.")
        }
        val hex = trimmed.replace(" ", "").uppercase()
        val service = hex.substring(0, 2).toInt(16)
        if (service !in SafetyRules.EXPLORER_SERVICES) {
            return Decision(
                false,
                "Explorer blocked service 0x${Fmt.hexByte(service)}. Only read requests 01/03/07/09/0A/13/21/22 are allowed.",
            )
        }
        return Decision(true)
    }

    /** Only 11-bit diagnostic IDs may go into ATSH / ATCRA / ATFCSH. */
    fun checkHeader(header: String): Decision = AdapterCommandFilter.checkHeader(header)
}
