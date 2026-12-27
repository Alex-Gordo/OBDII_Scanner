package dev.is300h.obd.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Heat
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text on the dial and menus keeps the 4.5 to 1 contrast that WCAG AA asks for. */
class ContrastTest {
    private val backgrounds = mapOf("screen" to Color.Black, "menu" to Color(0xFF13181E), "open row" to Color(0xFF2B3036))
    private val anywhere = mapOf("silver" to Silver, "muted" to Muted, "ice" to Ice, "amber" to Amber, "heat" to Heat, "green" to EvGreen)

    private fun ratio(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun textStandsOut() {
        for ((ground, behind) in backgrounds) for ((name, color) in anywhere) {
            if (ground == "open row" && name == "muted") continue // The open row writes in white.
            val value = ratio(color, behind)
            assertTrue("$name on $ground is $value", value >= 4.5f)
        }
        assertTrue(ratio(Hot, Color(0xFF13181E)) >= 4.5f)
    }
}
