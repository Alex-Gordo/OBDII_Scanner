package dev.is300h.obd.elm

/**
 * Read-only safety gate.
 *
 * This starter app is meant to *read* the car: Mode 01 current data, Mode 09
 * vehicle info, Mode 03/07/0A DTCs, Toyota Mode 21 data lists, and UDS Mode 22
 * reads. It must not send write / actuation services. The raw terminal uses the
 * same gate so a mistyped command cannot actuate the car.
 *
 * AT commands configure the adapter, not the vehicle. They are allowed only
 * when the command is a single line of AT plus letters, digits, or '?'.
 * Embedded CR/LF would end the ELM command and let a second request follow.
 *
 * Mode 22 (ReadDataByIdentifier) is allowed because it is a read. Mode 2E
 * (WriteDataByIdentifier) is blocked. Services that are not on the read
 * allowlist are rejected even when they are absent from older denylists.
 */
object SafetyFilter {
    /** SAE and Toyota services this app may send. Anything else is rejected. */
    private val ALLOWED_SERVICES = setOf(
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

    private val EXPLORER_SERVICES = setOf(0x01, 0x03, 0x07, 0x09, 0x0A, 0x13, 0x21, 0x22)

    data class Decision(val allowed: Boolean, val reason: String? = null)

    fun check(command: String): Decision {
        controlReason(command)?.let { return Decision(false, it) }
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return Decision(false, "Empty command")
        if (trimmed.startsWith("AT", ignoreCase = true)) return checkAt(trimmed)

        val hex = trimmed.replace(" ", "").uppercase()
        if (hex.isEmpty() || hex.any { it !in "0123456789ABCDEF" }) {
            return Decision(false, "Command is not an AT command or hex OBD request")
        }
        if (hex.length < 2) return Decision(false, "OBD request too short")
        val service = hex.substring(0, 2).toInt(16)
        if (service !in ALLOWED_SERVICES) {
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
        if (service !in EXPLORER_SERVICES) {
            return Decision(
                false,
                "Explorer blocked service 0x${Fmt.hexByte(service)}. Only read requests 01/03/07/09/0A/13/21/22 are allowed.",
            )
        }
        return Decision(true)
    }

    /** CAN header interpolated into ATSH / ATCRA. 11-bit (3 hex) or 29-bit (8 hex). */
    fun checkHeader(header: String): Decision {
        controlReason(header)?.let { return Decision(false, it) }
        val hex = header.trim().replace(" ", "").uppercase()
        if (hex.length != 3 && hex.length != 8) {
            return Decision(false, "CAN header must be 3 or 8 hex digits")
        }
        if (hex.any { it !in "0123456789ABCDEF" }) {
            return Decision(false, "CAN header must be hex")
        }
        return Decision(true)
    }

    private fun checkAt(trimmed: String): Decision {
        val compact = trimmed.replace(" ", "").uppercase()
        if (!compact.startsWith("AT") || compact.length < 3) {
            return Decision(false, "AT command is incomplete")
        }
        if (compact.any { it !in "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789?" }) {
            return Decision(false, "AT command contains characters that are not allowed")
        }
        return Decision(true)
    }

    private fun controlReason(command: String): String? {
        if (command.any { it.code < 0x20 || it.code == 0x7F }) {
            return "Command contains a line break or control character"
        }
        return null
    }
}
