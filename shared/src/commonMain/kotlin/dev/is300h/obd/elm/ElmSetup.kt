package dev.is300h.obd.elm

/** The init sequence from the [Elm327Session] notes. Throws when the adapter does not answer as expected. */
internal suspend fun Elm327Session.runSetup(atzTimeoutMs: Long) {
    expectAdapter("ATZ", timeoutMs = atzTimeoutMs, requireElm = true)
    for (command in listOf("ATE0", "ATL0", "ATS0", "ATH1", "ATAT1", "ATCAF1", "ATSP6")) expectAdapter(command)
}

private suspend fun Elm327Session.expectAdapter(command: String, timeoutMs: Long = 5_000, requireElm: Boolean = false) {
    val raw = send(command, timeoutMs = timeoutMs)
    val upper = raw.uppercase()
    val dead = raw.isBlank() ||
        raw.contains("TIMEOUT") ||
        ElmText.isNoData(raw) ||
        upper.contains("UNABLE TO CONNECT") ||
        upper.trim() == "?" ||
        upper.contains("ERROR")
    val identified = upper.contains("ELM") || upper.contains("OBD") || upper.contains("OK")
    val accepted = if (requireElm) {
        upper.contains("ELM") || upper.contains("OBD")
    } else {
        upper.contains("OK") || identified
    }
    if (dead || !accepted) {
        throw IllegalStateException("Adapter did not answer $command")
    }
}

/** Asks for the rest of a long reply at once, and to the ECU of ATFCSH. The same for every ECU. */
internal val OWN_FLOW_COMMANDS = listOf("ATFCSD300000", "ATFCSM1")

/** Changing the address leaves the flow control as it is. Other adapter commands may not. */
internal fun keepsFlow(command: String): Boolean =
    !command.startsWith("AT", ignoreCase = true) || SafetyRules.ALLOWED_AT_WITH_HEADER.any { command.startsWith(it, ignoreCase = true) }

/** Adapter commands that send requests to one ECU, and the flow control for its long replies there. */
internal fun selectCommands(requestHeader: String, responseHeader: String): List<String> {
    val request = requestHeader.trim().replace(" ", "").uppercase()
    val response = responseHeader.trim().replace(" ", "").uppercase()
    return listOf("ATSH$request", "ATCRA$response", "ATFCSH$request")
}

internal fun headerRefusal(header: String): String? {
    val decision = SafetyFilter.checkHeader(header)
    return if (decision.allowed) null else decision.reason ?: "CAN header rejected"
}

/**
 * Back to asking every ECU. ATFCSM0 returns flow control to automatic; otherwise
 * multi-frame replies from other ECUs stop after the first frame, because the
 * "continue" still goes to the last selected ECU.
 */
internal val FUNCTIONAL_COMMANDS = listOf("ATFCSM0", "ATAR", "ATSH7DF")
