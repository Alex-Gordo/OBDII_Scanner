package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoundNotesTest {
    private val found = DemoMeasurement.findings(TargetCurveKind.FLAT)
    private fun notes(found: SpeakerFindings, delay: SpeakerDelay? = null) = SoundNotes.of(found, delay).associateBy { it.label }

    @Test
    fun theSideThatIsNearerIsTheOneToDelay() {
        val right = notes(found).getValue("Timing of the sides")
        assertEquals("The right is 1.4 ms later", right.value)
        assertTrue("48 cm" in right.meaning && "delay the left side by 1.4 ms" in right.meaning, right.meaning)
        assertEquals("The left is 1.4 ms later", notes(found.copy(rightLaterMs = -1.4)).getValue("Timing of the sides").value)
    }

    @Test
    fun theLouderSideIsNamed() {
        assertEquals("Right is 2.2 dB quieter", notes(found).getValue("Left and right").value)
        assertEquals("Left is 2.0 dB quieter", notes(found.copy(leftDb = -20.0, rightDb = -18.0)).getValue("Left and right").value)
    }

    @Test
    fun problemsAreMarked() {
        assertTrue(notes(found).values.none { it.warning })
        assertTrue(notes(found.copy(bassTogether = -0.9)).getValue("Bass of both sides").warning)
        assertTrue(notes(found.copy(rightDb = null)).getValue("Silent side").value.endsWith("right"))
        assertTrue(notes(found.copy(hiddenHz = listOf(63.0, 80.0, 100.0))).getValue("Deepest bass").warning)
        assertTrue(notes(found.copy(midDistortion = 0.08)).getValue("Distortion").warning)
    }

    @Test
    fun anUnknownDelayIsNotMentioned() {
        assertTrue("Delay of the speakers" !in notes(found))
        assertEquals("180 ms more than the phone reports", notes(found, SpeakerDelay("Lexus", 180f)).getValue("Delay of the speakers").value)
        assertEquals("Already known", notes(found, SpeakerDelay("Lexus", 4f)).getValue("Delay of the speakers").value)
    }
}
