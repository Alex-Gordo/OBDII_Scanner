package dev.is300h.obd.elm

/**
 * Read-only safety gate.
 *
 * This starter app is meant to *read* the car: Mode 01 current data, Mode 09
 * vehicle info, Mode 03/07/0A DTCs, Toyota Mode 21 data lists, and UDS Mode 22
 * reads. It must not send write / actuation services. The raw terminal uses the
 * same gate so a mistyped command cannot actuate the car.
 *
 * AT commands always pass: they configure the adapter, not the vehicle.
 *
 * Mode 22 (ReadDataByIdentifier) is allowed because it is a read. Mode 2E
 * (WriteDataByIdentifier) is blocked.
 */
object SafetyFilter {
    private val BLOCKED_SERVICES = setOf(
        0x04, // Clear DTCs
        0x08, // Control operation of on-board component
        0x10, // Diagnostic session control
        0x11, // ECU reset
        0x14, // Clear diagnostic information (UDS)
        0x27, // Security access
        0x28, // Communication control
        0x2E, // Write data by identifier
        0x2F, // Input/output control
        0x31, // Routine control
        0x34, // Request download
        0x36, // Transfer data
        0x37, // Request transfer exit
        0x3B, // Write data by local identifier
        0x3D, // Write memory by address
    )

    data class Decision(val allowed: Boolean, val reason: String? = null)

    fun check(command: String): Decision {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return Decision(false, "Empty command")
        if (trimmed.startsWith("AT", ignoreCase = true)) return Decision(true)

        val hex = trimmed.replace(" ", "").uppercase()
        if (hex.isEmpty() || hex.any { it !in "0123456789ABCDEF" }) {
            return Decision(false, "Command is not an AT command or hex OBD request")
        }
        if (hex.length < 2) return Decision(false, "OBD request too short")
        val service = hex.substring(0, 2).toInt(16)
        if (service in BLOCKED_SERVICES) {
            return Decision(
                false,
                "Blocked service 0x${Fmt.hexByte(service)} (write/actuation). This app only sends read requests.",
            )
        }
        return Decision(true)
    }

    /**
     * Explorer / used-car / health tools may only send Mode 01, 03, 07, 09, 0A,
     * 21, or 22 reads. Write, clear, programming, and security access stay blocked.
     */
    fun checkExplorer(command: String): Decision {
        val base = check(command)
        if (!base.allowed) {
            return Decision(
                false,
                base.reason ?: "Blocked. Explorer is read-only (modes 01/03/07/09/0A/21/22).",
            )
        }
        val trimmed = command.trim()
        if (trimmed.startsWith("AT", ignoreCase = true)) return Decision(true)
        val hex = trimmed.replace(" ", "").uppercase()
        val service = hex.substring(0, 2).toInt(16)
        val allowed = setOf(0x01, 0x03, 0x07, 0x09, 0x0A, 0x21, 0x22)
        if (service !in allowed) {
            return Decision(
                false,
                "Explorer blocked service 0x${Fmt.hexByte(service)}. Only read requests 01/03/07/09/0A/21/22 are allowed.",
            )
        }
        return Decision(true)
    }
}
