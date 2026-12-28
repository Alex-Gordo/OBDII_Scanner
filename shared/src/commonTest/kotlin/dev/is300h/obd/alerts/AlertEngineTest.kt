package dev.is300h.obd.alerts

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.NamedTemp
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlertEngineTest {
    @Test
    fun firesOnNewDtcTempVoltageAndDelta() {
        val engine = AlertEngine(AlertSettings(hvTempC = 40.0, twelveVoltLow = 12.2, blockDeltaV = 0.2))
        engine.seedDtcs(emptyList())
        val events = engine.evaluate(
            nowMs = 1_000,
            live = Mode01Decoder.LiveSample(controlModuleVoltage = 11.8),
            hybrid = HybridSnapshot(
                deltaBlockV = 0.45,
                temperaturesC = listOf(NamedTemp("TB1", 46.0)),
            ),
            dtcs = listOf(DtcDecoder.Dtc("P0A80", DtcDecoder.Kind.STORED, "test")),
        )
        val kinds = events.map { it.kind }.toSet()
        assertTrue(AlertKind.NEW_DTC in kinds)
        assertTrue(AlertKind.HV_TEMP in kinds)
        assertTrue(AlertKind.TWELVE_VOLT in kinds)
        assertTrue(AlertKind.BLOCK_DELTA in kinds)
    }

    @Test
    fun doesNotRepeatSameDtc() {
        val engine = AlertEngine()
        val dtc = listOf(DtcDecoder.Dtc("P0420", DtcDecoder.Kind.STORED, "test"))
        engine.evaluate(1, Mode01Decoder.LiveSample(), HybridSnapshot(), dtc)
        val second = engine.evaluate(2, Mode01Decoder.LiveSample(), HybridSnapshot(), dtc)
        assertEquals(0, second.count { it.kind == AlertKind.NEW_DTC })
    }

    @Test
    fun hotCoolantWarnsOnceUntilTheCooldownEnds() {
        val engine = AlertEngine()
        fun fired(nowMs: Long, celsius: Int?) =
            engine.evaluate(nowMs, Mode01Decoder.LiveSample(coolantC = celsius), HybridSnapshot(), emptyList())
                .filter { it.kind == AlertKind.COOLANT }
        assertEquals(0, fired(0, null).size)
        assertEquals(0, fired(1, AlertGuide.COOLANT_HOT_C - 1).size)
        assertContains(fired(2, AlertGuide.COOLANT_HOT_C).single().message, "Reading 105 °C")
        assertEquals(0, fired(30_000, 110).size)
        assertEquals(1, fired(60_002, 110).size)
    }
}
