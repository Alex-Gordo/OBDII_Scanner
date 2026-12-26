package dev.is300h.obd.elm

/**
 * Cleans raw ELM327 serial text into lines a parser can consume.
 *
 * Typical adapter chatter:
 *   SEARCHING...
 *   NO DATA
 *   ?
 *   7E8 04 41 0C 1A F8
 *   >
 */
object ElmText {
    private val NOISE = setOf(
        "SEARCHING...",
        "SEARCHING",
        "BUS INIT: OK",
        "BUS INIT: ...",
        "BUS INIT:ERROR",
        "OK",
    )

    data class Cleaned(
        val lines: List<String>,
        val error: String? = null,
    )

    fun clean(raw: String, echoCommand: String? = null): Cleaned {
        val withoutPrompt = raw.replace(">", "\n")
        val lines = withoutPrompt
            .split('\r', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot { echoCommand != null && it.equals(echoCommand.trim(), ignoreCase = true) }
            .filterNot { NOISE.contains(it.uppercase()) }
            .filterNot { line ->
                val u = line.uppercase()
                u == "NO DATA" || u == "STOPPED" || u.startsWith("STOPPED")
            }

        val error = lines.firstOrNull { line ->
            val u = line.uppercase()
            u == "?" ||
                u == "NO DATA" ||
                u.startsWith("UNABLE TO CONNECT") ||
                u.startsWith("CAN ERROR") ||
                u.startsWith("BUS ERROR") ||
                u.startsWith("DATA ERROR") ||
                u.startsWith("BUFFER FULL") ||
                u.startsWith("STOPPED") ||
                u.startsWith("FB ERROR") ||
                u.startsWith("RX ERROR") ||
                (u.contains("ERROR") && !u.startsWith("7"))
        }
        return Cleaned(lines = lines, error = error)
    }

    fun isNoData(raw: String): Boolean {
        val u = raw.uppercase()
        return u.contains("NO DATA") || u.contains("UNABLE TO CONNECT") || u.trim() == "?"
    }
}
