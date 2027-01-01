package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EngineSoundSyncTest {
    @Test
    fun latencyComesFromFramesStillInTheOutputBuffer() {
        // 9,600 frames at 48 kHz is 200 ms.
        assertEquals(200f, EngineSoundSync.latencyMs(20_000, 10_400, 48_000), 0.01f)
        assertEquals(0f, EngineSoundSync.latencyMs(100, 100, 48_000))
        assertEquals(EngineSoundSync.MAX_LATENCY_MS, EngineSoundSync.latencyMs(1_000_000, 0, 48_000))
    }

    @Test
    fun risingRpmIsLedByTheLatencyWindow() {
        // 2,000 rpm/s for 200 ms is a 400 rpm lead.
        val led = EngineSoundSync.leadRpm(3_000f, 2_800f, 0.1f, 200f)
        assertEquals(3_400f, led, 0.5f)
    }

    @Test
    fun leadIsClampedAndStaleSamplesAreNotExtrapolated() {
        val led = EngineSoundSync.leadRpm(4_000f, 1_000f, 0.05f, 400f)
        assertTrue(led <= 4_000f + EngineSoundSync.MAX_LEAD_RPM)
        assertEquals(3_000f, EngineSoundSync.leadRpm(3_000f, 1_000f, 0.8f, 200f))
    }

    @Test
    fun autoUsesMeasuredLatencyAndABluetoothFallback() {
        assertEquals(180f, EngineSoundSync.effectiveLatencyMs(auto = true, measuredMs = 180f, bluetooth = true, manualMs = 40f))
        assertEquals(40f, EngineSoundSync.effectiveLatencyMs(auto = false, measuredMs = 180f, bluetooth = true, manualMs = 40f))
        assertEquals(24f, EngineSoundSync.autoLatencyMs(24f, bluetooth = false))
        assertEquals(EngineSoundSync.BLUETOOTH_FALLBACK_MS, EngineSoundSync.autoLatencyMs(24f, bluetooth = true))
        assertEquals(220f, EngineSoundSync.autoLatencyMs(220f, bluetooth = true))
    }

    @Test
    fun aHeardDelayReplacesTheBluetoothGuess() {
        assertEquals(200f, EngineSoundSync.effectiveLatencyMs(true, 30f, true, 90f))
        assertEquals(190f, EngineSoundSync.effectiveLatencyMs(true, 30f, true, 90f, heardLaterMs = 160f))
        assertEquals(90f, EngineSoundSync.effectiveLatencyMs(false, 30f, true, 90f, heardLaterMs = 160f), "a lead set by hand stays")
        assertEquals(200f, EngineSoundSync.effectiveLatencyMs(true, 0f, true, 90f, heardLaterMs = 10f), "the phone has not reported yet")
        assertEquals(400f, EngineSoundSync.effectiveLatencyMs(true, 100f, true, 90f, heardLaterMs = 700f))
    }
}
