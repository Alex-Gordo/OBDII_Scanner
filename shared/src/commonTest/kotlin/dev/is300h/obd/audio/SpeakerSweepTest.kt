package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpeakerSweepTest {
    private val played = SpeakerSweep.signal(0.25)
    private fun check(cabin: SimulatedCabin): SweepResult = SpeakerSweep.analyze(cabin.record(played))
    private fun heard(cabin: SimulatedCabin): SweepReading = assertNotNull(check(cabin).reading, "issue ${check(cabin).issue}")
    private fun findings(vararg cabins: SimulatedCabin) = SpeakerFindings.of(cabins.map(::heard))

    @Test
    fun evenSpeakersNeedNoChange() {
        val found = findings(SimulatedCabin())
        val measured = found.measurement("car", TargetCurveKind.FLAT, 1L, emptyList())
        assertEquals("Bass 0, Mid 0, Treble 0", measured.tone.summary())
        assertEquals("Balance 0, Fader 0", measured.balance?.summary())
        assertTrue(found.bassTogether!! > 0.9, "together ${found.bassTogether}")
        assertTrue(!found.leftSilent && !found.rightSilent && !found.bassHidden)
    }

    @Test
    fun theDelayIsFoundOnTimeAndVeryLate() {
        for (ms in listOf(0.0, 40.0, 220.0, 450.0, 800.0)) {
            val late = heard(SimulatedCabin(bluetoothMs = ms)).delayFrames * 1000 / SpeakerSweep.RATE
            assertEquals(ms + 3.0, late, 0.1, "at $ms ms")
        }
    }

    @Test
    fun theSideThatIsFurtherAwayArrivesLater() {
        for (drift in listOf(0.0, 1e-4, -1e-4)) {
            val near = SimulatedSpeaker(lateMs = 2.0)
            val far = SimulatedSpeaker(lateMs = 3.4, gain = 0.2)
            assertEquals(1.4, heard(SimulatedCabin(near, far, drift = drift)).rightLaterMs!!, 0.06, "drift $drift")
            assertEquals(-1.4, heard(SimulatedCabin(far, near, drift = drift)).rightLaterMs!!, 0.06, "drift $drift")
        }
    }

    @Test
    fun theQuieterSideIsTurnedUp() {
        val found = findings(SimulatedCabin(right = SimulatedSpeaker(gain = 0.15)))
        assertEquals(6.0, found.leftDb!! - found.rightDb!!, 0.3)
        assertEquals("Balance right 4, Fader 0", found.measurement("car", TargetCurveKind.FLAT, 1L, emptyList()).balance?.summary())
    }

    @Test
    fun aRecordingWithoutTheSoundGivesNoAdvice() {
        val silent = SimulatedSpeaker(gain = 0.0)
        for (noise in listOf(0.0, 0.0005, 0.02, 0.2)) {
            assertEquals(SweepIssue.NOT_HEARD, check(SimulatedCabin(silent, silent, noise = noise)).issue, "noise $noise")
        }
    }

    @Test
    fun oneDeadSideIsNamed() {
        val dead = SimulatedSpeaker(gain = 0.0)
        val right = findings(SimulatedCabin(right = dead))
        assertTrue(right.rightSilent)
        assertNull(right.measurement("car", TargetCurveKind.FLAT, 1L, emptyList()).balance)
        val left = heard(SimulatedCabin(left = dead))
        assertNull(left.left)
        assertEquals(223.0, left.delayFrames * 1000 / SpeakerSweep.RATE, 0.2)
    }

    @Test
    fun anOverloadedMicrophoneIsNoticed() {
        val loud = SimulatedSpeaker(gain = 5.0)
        assertEquals(SweepIssue.TOO_LOUD, check(SimulatedCabin(loud, loud)).issue)
    }

    @Test
    fun aChangeDuringTheCheckIsNoticed() {
        val recording = SimulatedCabin().record(played)
        for (i in recording.size / 2 until recording.size) recording[i] = (recording[i] / 3).toShort()
        assertEquals(SweepIssue.CHANGED, SpeakerSweep.analyze(recording).issue)
    }

    @Test
    fun distortionIsMeasured() {
        val clean = heard(SimulatedCabin(noise = 0.0001))
        assertTrue(clean.midDistortion!! < 0.005, "clean ${clean.midDistortion}")
        // Squaring a sine of height a adds a second harmonic of a * k / 2. Both speakers play 0.25 * 0.3 each.
        val one = SimulatedSpeaker(lateMs = 3.0)
        val rough = heard(SimulatedCabin(one, one, noise = 0.0001, squared = 0.8))
        assertEquals(0.06, rough.midDistortion!!, 0.03)
        assertEquals(0.06, rough.bassDistortion!!, 0.03)
    }

    @Test
    fun aReversedSpeakerCancelsTheBass() {
        val found = findings(SimulatedCabin(right = SimulatedSpeaker(gain = -0.3)))
        assertTrue(found.maybeReversed, "together ${found.bassTogether}")
    }

    @Test
    fun theWiringIsNeverJudgedWrongBecauseOneSideIsLate() {
        for (late in listOf(0.0, 1.0, 1.5, 2.0, 2.5, 3.0, 5.0, 8.0)) {
            fun together(gain: Double) = findings(SimulatedCabin(right = SimulatedSpeaker(lateMs = 3.0 + late, gain = gain))).bassTogether
            assertTrue((together(0.3) ?: 0.0) > -0.5, "correct wires, $late ms: ${together(0.3)}")
            assertTrue((together(-0.3) ?: 0.0) <= 0.3, "swapped wires, $late ms: ${together(-0.3)}")
        }
    }

    @Test
    fun smallSpeakersHaveNoDeepBass() {
        val small = SimulatedSpeaker(lowCutHz = 700.0)
        val found = findings(SimulatedCabin(small, small))
        assertTrue(found.lowestHz!! in 160.0..250.0, "lowest ${found.lowestHz}")
        assertTrue(findings(SimulatedCabin()).lowestHz!! <= 31.5)
    }

    @Test
    fun severalPositionsAreAveraged() {
        val near = SimulatedCabin(SimulatedSpeaker(lateMs = 2.0), SimulatedSpeaker(lateMs = 3.0, gain = 0.15))
        val far = SimulatedCabin(SimulatedSpeaker(lateMs = 3.0, gain = 0.15), SimulatedSpeaker(lateMs = 2.0))
        val found = findings(near, far)
        assertEquals(2, found.positions)
        assertTrue(abs(found.leftDb!! - found.rightDb!!) < 0.5)
        assertEquals(1.0, found.rightLaterMs!!, 0.06, "the delay belongs to the first position")
    }
}
