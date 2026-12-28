package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Elm327Session

/**
 * One run of "Test my car". First it asks everything once, only while the car stands still. Then it reads what
 * the car answered again and again, also on the move. Reads only.
 *
 * It takes short turns, so the live readings go on. It is not tied to one connection: after a lost link the next
 * session continues it. [onReply] gets every reply as it came, also the empty ones.
 */
class CarTest(
    private val hybrid: Boolean,
    demo: Boolean,
    now: () -> Long,
    onReply: (CarProbe, String) -> Unit,
) {
    private val asker = Asker(onReply)
    private val queue = QuestionQueue()
    private val lists = ReadingLists()
    private var nextRound = 0
    private var turns = 0
    private val speed = SpeedCheck(demo, now, asker)

    /** When the car last said something. */
    val heardAtMs: Long get() = speed.heardAtMs
    val results: List<ProbeResult> get() = queue.results
    val left: Int get() = queue.left

    /** The questions that are left need a faster adapter. */
    val tooSlow: Boolean get() = queue.tooSlow
    val recorded: Int get() = asker.recorded

    val step: CarTestStep get() = when {
        !speed.answering -> CarTestStep.NO_CAR
        lists.done && left == 0 -> CarTestStep.RECORDING
        speed.hidden -> CarTestStep.NO_SPEED
        tooSlow -> CarTestStep.TOO_SLOW
        speed.standing -> if (speed.moved) CarTestStep.CATCHING_UP else CarTestStep.ASKING
        !speed.known && !speed.moved -> CarTestStep.ASKING
        else -> CarTestStep.MOVING
    }

    /** The adapter was away, so the car could not be heard. Its silence counts from now. */
    fun listenAgain() = speed.listenAgain()

    suspend fun turn(session: Elm327Session): Unit = session.withBus {
        turns++
        try {
            session.restoreFunctional()
            speed.read(session)
            if (speed.answering) queue.trustLastBatch()
            when {
                // A sleeping car would look like one that has nothing to say.
                !speed.answering -> queue.doubtLastBatch()
                !lists.done -> lists.ask { pid -> asker.ask(session, CarQuestions.standard(pid)) }?.let { supported ->
                    queue.add((if (hybrid) CarQuestions.HYBRID else emptyList()) + CarQuestions.standardOf(supported))
                }
                // With a slow adapter most tries fail, so every other turn goes to what is known.
                speed.standing && left > 0 && !(tooSlow && turns % 2 == 0) -> askNew(session)
                else -> repeatKnown(session)
            }
        } finally {
            session.restoreFunctional()
        }
    }

    private suspend fun askNew(session: Elm327Session) {
        val batch = queue.nextBatch()
        asker.select(session, batch.first().unit)
        queue.reached(inTime = speed.fresh)
        for (probe in batch) {
            do {
                // The car may have driven off since its speed was read, so the rest waits for the next turn.
                if (!speed.fresh) return
                val result = asker.ask(session, probe)?.let { ProbeResult.of(probe, it) }
                val closed = queue.done(probe, result)
                // Without the prompt each further question could cost a whole timeout.
                if (result == null) return
            } while (!closed)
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
    }
}
