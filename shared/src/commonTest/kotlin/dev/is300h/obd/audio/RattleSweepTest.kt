package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RattleSweepTest {
    private val played = (0 until RattleSweep.STEPS).fold(RattleSweep.intro()) { all, step -> all + RattleSweep.step(step) }

    private fun record(ms: Double, gain: Double = 0.3): ShortArray =
        SimulatedCabin(SimulatedSpeaker(gain = gain), SimulatedSpeaker(gain = gain), bluetoothMs = ms).record(played, RattleSweep.TAIL_SECONDS)

    @Test
    fun aLateSpeakerDoesNotRattle() {
        for (ms in listOf(0.0, 200.0, 450.0, 900.0)) assertEquals(emptyList(), RattleSweep.analyze(record(ms), emptyList()), "at $ms ms")
    }

    @Test
    fun aRealRattleIsFoundAtItsPitch() {
        val recording = record(450.0)
        val step = 14
        val from = RattleSweep.introFrames + step * RattleSweep.STEP_FRAMES + RattleSweep.RATE * 453 / 1000
        for (i in from until from + RattleSweep.STEP_FRAMES) {
            recording[i] = (recording[i] + 7_000 * sin(2 * PI * 1.45 * RattleSweep.hz(step) * i / RattleSweep.RATE)).toInt().toShort()
        }
        val found = assertNotNull(RattleSweep.analyze(recording, emptyList()))
        assertEquals(listOf(RattleSweep.hz(step)), found.map { it.hz })
    }

    @Test
    fun aTapBelongsToTheStepThatWasHeard() {
        val tapped = RattleSweep.introFrames + 10 * RattleSweep.STEP_FRAMES
        val found = assertNotNull(RattleSweep.analyze(record(600.0), listOf(tapped)))
        assertEquals(listOf(RattleSweep.hz(8)), found.map { it.hz })
        assertTrue(found.single().userHeard)
    }

    @Test
    fun silenceIsNotAPass() = assertNull(RattleSweep.analyze(record(200.0, gain = 0.0), emptyList()))
}
