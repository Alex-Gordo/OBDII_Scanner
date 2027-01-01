package dev.is300h.obd.runtime

import dev.is300h.obd.audio.CabinAudioEngine
import dev.is300h.obd.audio.MicCalibration
import dev.is300h.obd.audio.SoundCheck
import dev.is300h.obd.audio.SoundNote
import dev.is300h.obd.audio.SoundNotes
import dev.is300h.obd.audio.SpeakerDelay
import dev.is300h.obd.audio.SpeakerFindings
import dev.is300h.obd.audio.SpeakerSweep
import dev.is300h.obd.audio.SweepCapture
import dev.is300h.obd.audio.SweepIssue
import dev.is300h.obd.audio.SweepReading
import dev.is300h.obd.audio.SweepRetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The automatic speaker check: sweeps at each phone position, tries again when one went wrong, and averages. */
internal class SoundCheckControl(
    core: RuntimeCore,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val record: (ShortArray, () -> Boolean) -> SweepCapture = CabinAudioEngine(core.context)::captureSweep,
) {
    private val scope = core.scope
    private val store = core.store
    private val now = core.now
    private val _state = core.state
    private var job: Job? = null

    private class Measured(val reading: SweepReading, val capture: SweepCapture)
    private class Unusable(val issue: SweepIssue) : Exception(SweepRetry.advice(issue))

    fun setPositions(count: Int) = show { copy(positions = count) }

    fun start() {
        if (_state.value.audioBusy) return
        val positions = _state.value.soundCheck.positions
        _state.update {
            it.copy(
                audioBusy = true,
                // Made-up numbers must not stay on the page when this check fails.
                audioCurrent = it.audioCurrent?.takeUnless { old -> old.demo },
                audioPrevious = it.audioPrevious?.takeUnless { old -> old.demo },
                soundCheck = SoundCheck(positions, running = true, status = "Starting…"),
            )
        }
        job = scope.launch {
            try {
                finish(measureAll(positions))
            } catch (stopped: CancellationException) {
                end("Stopped.", failed = false)
                throw stopped
            } catch (error: Exception) {
                end(error.message ?: "The check failed.", failed = true)
            }
        }
    }

    fun noMicrophone() = show { copy(failed = true, fresh = false, status = "The check needs the microphone. Tap again and allow it, or turn it on for this app in the phone's settings.") }

    fun stop() {
        job?.cancel()
    }

    private suspend fun measureAll(positions: Int): List<Measured> {
        val done = mutableListOf<Measured>()
        for (position in 1..positions) {
            if (position > 1) moveTo(position, positions)
            try {
                done += measure(position, positions)
            } catch (unusable: Unusable) {
                // The first position is the driver's head. Without it there is nothing to average.
                if (done.isEmpty()) throw unusable
            }
        }
        return done
    }

    private suspend fun moveTo(position: Int, positions: Int) {
        for (seconds in MOVE_SECONDS downTo 1) {
            show { copy(status = "Position $position of $positions: move the phone ${WHERE[(position - 2) % WHERE.size]}. Next sweep in $seconds s.") }
            delay(1_000)
        }
    }

    private suspend fun measure(position: Int, positions: Int): Measured {
        var amplitude = SweepRetry.START
        var issue = SweepIssue.NOT_HEARD
        for (attempt in 1..SweepRetry.TRIES) {
            val again = if (attempt == 1) "" else " Trying again, because ${REASON.getValue(issue)}."
            show { copy(status = "Position $position of $positions: hold the phone still and keep quiet.$again") }
            val (capture, result) = withContext(io) {
                val capture = record(SpeakerSweep.signal(amplitude)) { isActive }
                capture to SpeakerSweep.analyze(capture.pcm)
            }
            result.reading?.let { return Measured(it, capture) }
            issue = result.issue ?: issue
            amplitude = SweepRetry.louderOrSofter(issue, amplitude)
        }
        throw Unusable(issue)
    }

    private fun finish(done: List<Measured>) {
        val found = SpeakerFindings.of(done.map { it.reading })
        val first = done.first()
        val delay = speakerDelay(first)
        if (delay != null) {
            store.speakerDelay = delay
            _state.update { it.copy(speakerDelay = delay) }
        }
        val onPhone = first.capture.onPhoneSpeaker
        val notes = listOfNotNull(PHONE_ITSELF.takeIf { onPhone }) + SoundNotes.of(found, delay)
        _state.update {
            val measurement = found.measurement(it.profile.id, it.audioTarget, now(), MicCalibration.parse(it.audioCalibration))
            it.copy(
                audioBusy = false,
                audioPrevious = it.audioCurrent,
                audioCurrent = measurement,
                audioDspText = if (it.audioDspMode) dspText(measurement) else it.audioDspText,
                soundCheck = SoundCheck(
                    positions = it.soundCheck.positions,
                    status = "Done. " + if (done.size == 1) "Measured at 1 position." else "Average of ${done.size} positions.",
                    fresh = true,
                    notes = notes,
                ),
            )
        }
    }

    /** Only for Bluetooth: on other outputs the phone knows its delay well. */
    private fun speakerDelay(first: Measured): SpeakerDelay? {
        val output = first.capture.bluetoothOutput ?: return null
        val claimed = first.capture.claimedStart ?: return null
        val ms = (first.reading.delayFrames - claimed) * 1000.0 / SpeakerSweep.RATE
        if (ms < -50.0 || ms > 1_000.0) return null
        return SpeakerDelay(output, ms.toFloat().coerceAtLeast(0f))
    }

    private fun end(status: String, failed: Boolean) =
        _state.update { it.copy(audioBusy = false, soundCheck = SoundCheck(it.soundCheck.positions, status = status, failed = failed)) }

    private fun show(change: SoundCheck.() -> SoundCheck) = _state.update { it.copy(soundCheck = it.soundCheck.change()) }

    private companion object {
        const val MOVE_SECONDS = 4
        val WHERE = listOf("10 cm to the left", "10 cm to the right of your head", "10 cm forward", "10 cm up")
        val REASON = mapOf(
            SweepIssue.NOT_HEARD to "the phone did not hear it",
            SweepIssue.TOO_LOUD to "it was too loud",
            SweepIssue.TOO_NOISY to "it was too noisy",
            SweepIssue.CHANGED to "the sound changed",
        )
        val PHONE_ITSELF = SoundNote(
            "Not the car", "Played on the phone itself", "This is the sound of the phone's own speaker. Connect the phone to the car's Bluetooth audio and check again.", warning = true,
        )
    }
}
