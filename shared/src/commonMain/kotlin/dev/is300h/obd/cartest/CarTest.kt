package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.Mode01Decoder

/**
 * One run of "Test my car". First it asks everything once, only while the car stands still. Then it reads what
 * the car answered again and again, also on the move. Reads only.
 *
 * It takes short turns, so the live readings go on. It is not tied to one connection: after a lost link the next
 * session continues it. [onReply] gets every reply as it came, also the empty ones.
 */
class CarTest(
    private val hybrid: Boolean,
    private val demo: Boolean,
    private val now: () -> Long,
    onReply: (CarProbe, String) -> Unit,
) {
    private val asker = Asker(onReply)
    private val queue = QuestionQueue()
    private val lists = ReadingLists()
    private var nextRound = 0
    private var speedKmh: Double? = null
    private var answering = false

    /** When the car last said something. */
    var heardAtMs = now()
        private set

    val results: List<ProbeResult> get() = queue.results
    val left: Int get() = queue.left
    val recorded: Int get() = asker.recorded

    // The demo car always drives.
    private val standing: Boolean get() = demo || speedKmh == 0.0

    val step: CarTestStep get() = when {
        !answering -> CarTestStep.NO_CAR
        lists.done && left == 0 -> CarTestStep.RECORDING
        standing -> CarTestStep.ASKING
        speedKmh == null -> CarTestStep.NO_SPEED
        else -> CarTestStep.MOVING
    }

    suspend fun turn(session: Elm327Session): Unit = session.withBus {
        try {
            session.restoreFunctional()
            answering = readSpeed(session)
            when {
                // A sleeping car would look like one that has nothing to say.
                !answering -> queue.doubtLastBatch()
                !lists.done -> lists.ask { pid -> asker.ask(session, CarQuestions.standard(pid)) }?.let { supported ->
                    queue.add((if (hybrid) CarQuestions.HYBRID else emptyList()) + CarQuestions.standardOf(supported))
                }
                standing && left > 0 -> askNew(session)
                else -> repeatKnown(session)
            }
        } finally {
            session.restoreFunctional()
        }
    }

    /** Every turn starts with these, so each recorded value has a speed and an engine speed next to it. */
    private suspend fun readSpeed(session: Elm327Session): Boolean {
        speedKmh = null
        val rpm = asker.ask(session, CarQuestions.RPM) ?: return false
        val speed = asker.ask(session, CarQuestions.SPEED) ?: return false
        speedKmh = Mode01Decoder.decodeFromRaw(0x0D, speed)
        val heard = speedKmh != null || Mode01Decoder.decodeFromRaw(0x0C, rpm) != null
        if (heard) heardAtMs = now()
        return heard
    }

    private suspend fun askNew(session: Elm327Session) {
        val batch = queue.nextBatch()
        asker.select(session, batch.first().unit)
        for (probe in batch) {
            var result = asker.ask(session, probe)?.let { ProbeResult.of(probe, it) }
            // One lost frame must not hide a reading, so an empty answer gets a second chance.
            if (result != null && result.outcome in DOUBTFUL) result = asker.ask(session, probe)?.let { ProbeResult.of(probe, it) }
            queue.done(probe, result)
            // Without the prompt each further question could cost a whole timeout.
            if (result == null) return
        }
    }

    private suspend fun repeatKnown(session: Elm327Session) {
        val rounds = queue.repeatable().groupBy { it.unit }.values.flatMap { it.chunked(PER_ROUND) }
        if (rounds.isEmpty()) return
        val round = rounds[nextRound++ % rounds.size]
        asker.select(session, round.first().unit)
        round.firstOrNull { asker.ask(session, it) == null }?.let(queue::stalled)
    }

    private companion object {
        const val PER_ROUND = 6
        val DOUBTFUL = setOf(ProbeOutcome.SILENT, ProbeOutcome.UNCLEAR)
    }
}
