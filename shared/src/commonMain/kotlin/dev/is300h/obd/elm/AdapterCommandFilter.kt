package dev.is300h.obd.elm

/** The part of [SafetyFilter] that judges AT commands and CAN headers. */
internal object AdapterCommandFilter {
    /**
     * CAN header interpolated into ATSH / ATCRA / ATFCSH. Only 11-bit diagnostic
     * IDs: the session always runs ATSP6, where an adapter would cut a 29-bit
     * header down to its low 11 bits and address something else.
     */
    fun checkHeader(header: String): SafetyFilter.Decision {
        SafetyRules.controlReason(header)?.let { return SafetyFilter.Decision(false, it) }
        val hex = header.trim().replace(" ", "").uppercase()
        if (hex.length != 3) {
            return SafetyFilter.Decision(false, "CAN header must be 3 hex digits")
        }
        if (hex.any { it !in "0123456789ABCDEF" }) {
            return SafetyFilter.Decision(false, "CAN header must be hex")
        }
        if (hex.toInt(16) !in SafetyRules.DIAGNOSTIC_IDS) {
            return SafetyFilter.Decision(false, "CAN header must be a diagnostic address, 700 to 7FF")
        }
        if (hex.toInt(16) == SafetyRules.SHARED_TOYOTA_ID) {
            return SafetyFilter.Decision(false, "CAN header 750 is blocked: it can turn a read into a clear-codes request")
        }
        return SafetyFilter.Decision(true)
    }

    fun checkCommand(trimmed: String): SafetyFilter.Decision {
        val compact = trimmed.replace(" ", "").uppercase()
        if (!compact.startsWith("AT") || compact.length < 3) {
            return SafetyFilter.Decision(false, "AT command is incomplete")
        }
        if (compact in SafetyRules.ALLOWED_AT) return SafetyFilter.Decision(true)
        val prefix = SafetyRules.ALLOWED_AT_WITH_HEADER.firstOrNull { compact.startsWith(it) }
        if (prefix != null) return checkHeader(compact.removePrefix(prefix))
        return SafetyFilter.Decision(false, "Blocked $compact. Only the adapter commands this app needs are allowed.")
    }
}
