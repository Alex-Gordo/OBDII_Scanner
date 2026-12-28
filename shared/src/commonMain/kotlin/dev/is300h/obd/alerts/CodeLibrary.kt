package dev.is300h.obd.alerts

/** What the general code library says about one code. Written for all makes, not for these cars. */
data class CodeDetails(
    val title: String,
    val description: String,
    val causes: List<LikelyCause>,
    val symptoms: List<String>,
)

data class LikelyCause(val text: String, val likelihood: String)

/**
 * The OBDex descriptions of standard trouble codes. They are split into one text file per first
 * three letters of the code, so a lookup reads one small file. The app installs [source] at start.
 * Without it, or for a code the library lacks, [find] returns null.
 */
object CodeLibrary {
    /** Reads the file with this name, or returns null when there is none. */
    var source: (String) -> String? = { null }
        set(value) {
            field = value
            latest = null
        }

    private var latest: Pair<String, String>? = null

    /**
     * Toyota gives these codes another meaning than the standard list. Both would only confuse,
     * so the app shows its own meaning alone.
     */
    private val toyotaMeaning = setOf("C0200", "C0205")

    const val NOTE = "General information for all makes, from OBDex. Not checked against Lexus manuals. " +
        "Limits and examples of other makers may not apply to this car."

    fun find(code: String?): CodeDetails? {
        if (code == null || code in toyotaMeaning || !code.matches(STANDARD)) return null
        val name = code.take(3)
        val text = latest?.takeIf { it.first == name }?.second
            ?: source(name)?.also { latest = name to it }
            ?: return null
        val start = text.indexOf("\n#$code\n")
        if (start < 0) return null
        val end = text.indexOf("\n#", start + 1).let { if (it < 0) text.length else it }
        return parse(text.substring(start + code.length + 3, end))
    }

    /** One entry: each line is a letter for its kind, a space, and the text. */
    private fun parse(entry: String): CodeDetails? {
        val lines = entry.lines().filter { it.length > 2 }.map { it[0] to it.substring(2) }
        fun all(kind: Char) = lines.filter { it.first == kind }.map { it.second }
        return CodeDetails(
            title = all('T').firstOrNull() ?: return null,
            description = all('D').joinToString(" "),
            causes = LIKELIHOOD.flatMap { (kind, words) -> all(kind).map { LikelyCause(it, words) } },
            symptoms = all('S'),
        )
    }

    private val STANDARD = Regex("[PCBU][0-9A-F]{4}")
    private val LIKELIHOOD = listOf('H' to "Most likely", 'M' to "Possible", 'L' to "Less likely")
}
