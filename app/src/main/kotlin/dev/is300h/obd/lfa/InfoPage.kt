package dev.is300h.obd.lfa

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** What the driving info beside the clock shows. A tap goes to the next one. */
enum class InfoPage(internal val title: String, internal val tint: Color) {
    TRIP("This trip", Ice),
    FUEL("Fuel, L/100 km", Heat),
    ELECTRIC("Electric drive", PodGreen),
    POWER("Power now", Silver),
    ;

    internal val next: InfoPage get() = entries[(ordinal + 1) % entries.size]
}

/** One number of the driving info with its unit, and [spoken] for a screen reader. */
internal data class Figure(val value: String, val unit: String, val spoken: String, val tint: Color = Silver) {
    /** "10:28", "100%" and "₪288" are wider than their column at the usual size. */
    val size: Float get() = if (value.count { it != '.' && it != ':' } > 3) 20.5f else 25f
}

/** The numbers of a [page]. The power page is a bar and has none. */
internal fun figures(page: InfoPage, reading: ClusterReading): List<Figure> = when (page) {
    InfoPage.TRIP -> listOf(
        distance(reading.tripKm),
        time(reading.tripMin),
        reading.avgKmh?.roundToInt().orDash().let { Figure(it, "avg km/h", "average $it kilometers per hour") },
    )
    InfoPage.FUEL -> listOf(
        use(reading.fuelNow).let { Figure(it, "now", "now $it") },
        use(reading.consumption).let { Figure(it, "this trip", "this trip $it") },
        // The price is the owner's own setting and the litres can be an estimate.
        (reading.tripCost?.let { "₪${it.roundToInt()}" } ?: "—").let { Figure(it, "est. cost", "cost about $it") },
    )
    InfoPage.ELECTRIC -> listOf(
        (reading.evShare?.let { "${it.roundToInt()}%" } ?: "—").let { Figure(it, "of trip", "$it of the trip", PodGreen) },
        distance(reading.evKm),
    )
    InfoPage.POWER -> emptyList()
}

/** What a screen reader says for the whole panel. */
internal fun spokenInfo(page: InfoPage, reading: ClusterReading): String {
    val numbers = if (page == InfoPage.POWER) "${dec(reading.packKw, 0)} kW from the battery" else figures(page, reading).joinToString { it.spoken }
    return "${reading.clock}. ${page.title}: $numbers"
}

/** From 100 on, the tenth makes way for the third digit, so every number fits its place. */
private fun distance(km: Float?): Figure = dec(km, if ((km ?: 0f) < 99.95f) 1 else 0).let { Figure(it, "km", "$it km") }

private fun use(litres: Float?): String = dec(litres, if ((litres ?: 0f) < 99.95f) 1 else 0)

private fun time(minutes: Int?): Figure = when {
    minutes == null -> Figure("—", "min", "— min")
    minutes < 60 -> Figure("$minutes", "min", "$minutes min")
    else -> Figure("%d:%02d".format(minutes / 60, minutes % 60), "hours", "${minutes / 60} h ${minutes % 60} min")
}
