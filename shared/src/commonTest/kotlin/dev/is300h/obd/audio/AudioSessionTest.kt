package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioSessionTest {
    @Test
    fun demoMeasurementRecommendsBassCut() {
        val demo = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.CAR_HOUSE, 1L)
        assertTrue(demo.tone.bass < 0)
        assertTrue(demo.bands.isNotEmpty())
        val named = demo.withLabel("stock baseline")
        val roundTrip = AudioSessionCodec.decode(AudioSessionCodec.encode(named))
        assertEquals(named.profileId, roundTrip!!.profileId)
        assertEquals(named.bands.size, roundTrip.bands.size)
        assertEquals("stock baseline", roundTrip.label)
        assertEquals(named.id, roundTrip.id)
    }

    @Test
    fun rewExportContainsFrequencyAndSpl() {
        val demo = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.FLAT, 1L, "stock baseline")
        val text = RewExport.text(demo)
        val data = text.lineSequence().filter { it.isNotBlank() && !it.startsWith("*") }.toList()
        assertTrue(data.isNotEmpty())
        val first = data.first().split(Regex("\\s+"))
        assertEquals(2, first.size)
        assertTrue(first[0].toDouble() > 0.0)
        assertTrue(RewExport.csv(demo).startsWith("frequency_hz,spl_db"))
        assertTrue(text.contains("stock baseline"))
    }

    @Test
    fun overlayComparesAnyTwoNamedSessions() {
        val stock = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.FLAT, 10L, "stock baseline")
        val upgradedBands = stock.bands.map {
            if (it.centerHz == 1000.0) it.copy(db = it.db - 2.0) else it
        }
        val upgraded = stock.copy(
            label = "new speakers",
            timestampMs = 20L,
            id = AudioMeasurement.sessionId(20L, "new speakers"),
            bands = upgradedBands,
        )
        val overlay = AudioCompare.overlay(stock, upgraded)
        val mid = overlay.bands.first { it.centerHz == 1000.0 }
        assertEquals(-2.0, mid.deltaDb, 0.001)
        assertEquals(stock.id, AudioCompare.find(listOf(stock, upgraded), stock.id)!!.id)
        assertTrue(overlay.summary().contains("stock baseline"))
        assertTrue(overlay.summary().contains("new speakers"))
    }
}
