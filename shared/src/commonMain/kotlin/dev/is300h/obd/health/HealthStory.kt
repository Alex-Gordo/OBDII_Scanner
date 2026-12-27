package dev.is300h.obd.health

/** What a score means, in the app's own words. */
enum class HealthBand(val title: String, val meaning: String) {
    GOOD("Good", "The blocks hold nearly the same voltage, which is typical of a healthy pack."),
    WATCH("Keep an eye on it", "The blocks differ more than usual. Test again after a few trips and compare."),
    CHECK("Have it checked", "The blocks differ a lot. Have a hybrid workshop look at the pack."),
}

/** One reason the score is below 100. */
data class ScoreLoss(val reason: String, val points: Int)

/** Turns the notes of a report into reasons. Saved reports keep only the notes, so old ones explain themselves too. */
object HealthStory {
    private val loss = Regex("""\(−(\d+)\)$""")
    private val reasons = listOf(
        "Rest relative delta" to "Blocks differ while standing still",
        "Load relative delta" to "Blocks differ while accelerating",
        "Load delta grew" to "The gap grows sharply under load",
        "Max pack temp" to "The pack got hot",
    )

    fun losses(report: BatteryHealthReport): List<ScoreLoss> = report.notes.mapNotNull { note ->
        val reason = reasons.firstOrNull { note.startsWith(it.first) }?.second ?: return@mapNotNull null
        val points = loss.find(note)?.groupValues?.get(1)?.toInt() ?: return@mapNotNull null
        ScoreLoss(reason, points)
    }

    fun band(report: BatteryHealthReport): HealthBand? =
        report.score?.let { HealthScore.band(it, report.restDeltaV, report.loadDeltaV) }
}
