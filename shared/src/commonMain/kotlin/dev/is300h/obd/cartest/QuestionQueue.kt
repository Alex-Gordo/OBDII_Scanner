package dev.is300h.obd.cartest

/** The questions of a [CarTest] that are still open, and the answers to the others. */
internal class QuestionQueue {
    private val waiting = ArrayDeque<CarProbe>()
    private val answers = linkedMapOf<CarProbe, ProbeResult>()
    private val stalls = mutableMapOf<CarProbe, Int>()
    private val emptyOnce = mutableSetOf<CarProbe>()
    private var lastBatch = emptyList<CarProbe>()
    private var lateTurns = 0
    private var late = false

    /** Only questions are left that the adapter is too slow for. They are still tried when the car stands still. */
    val tooSlow: Boolean get() = late && left > 0 && waiting.none { it.unit == CarUnit.STANDARD }

    val left: Int get() = waiting.size
    val results: List<ProbeResult> get() = answers.values.toList()

    fun add(probes: List<CarProbe>) {
        waiting += probes
    }

    /** A few questions to one control unit. The speed is read again before the next few. */
    fun nextBatch(): List<CarProbe> {
        // The standard ones need no control unit to be selected, so a slow adapter gets to them first.
        val first = waiting.takeIf { late }?.firstOrNull { it.unit == CarUnit.STANDARD } ?: waiting.first()
        return waiting.filter { it.unit == first.unit }.take(PER_BATCH).also { lastBatch = it }
    }

    /**
     * True when the question is closed. One lost frame must not hide a reading, so an empty answer gets a second try.
     * A null [result] means that the adapter got stuck. Then the question is asked once more at the end.
     */
    fun done(probe: CarProbe, result: ProbeResult?): Boolean {
        if (result != null && result.outcome in DOUBTFUL && emptyOnce.add(probe)) return false
        waiting.remove(probe)
        when {
            result != null -> answers[probe] = result
            stalled(probe) < 2 -> waiting += probe
            else -> answers[probe] = ProbeResult(probe, ProbeOutcome.UNCLEAR, "The adapter did not finish the answer")
        }
        return true
    }

    /**
     * Notes whether the adapter was pointed at a control unit in time to ask it something. When that fails turn after
     * turn, the driver need not wait for the questions that need it.
     */
    fun reached(inTime: Boolean) {
        lateTurns = if (inTime) 0 else lateTurns + 1
        if (lateTurns >= MAX_LATE) late = true
    }

    /** The car still answers, so its silence on the last few questions was real. */
    fun trustLastBatch() {
        lastBatch = emptyList()
    }

    /** The car fell silent, so it may have been silent already when the last few questions got no answer. */
    fun doubtLastBatch() {
        val doubtful = lastBatch.filter { answers[it]?.outcome == ProbeOutcome.SILENT }
        doubtful.forEach(answers::remove)
        emptyOnce -= lastBatch.toSet()
        doubtful.reversed().forEach(waiting::addFirst)
        lastBatch = emptyList()
    }

    /** Notes that the adapter got stuck on [probe], and returns how often it did. */
    fun stalled(probe: CarProbe): Int = ((stalls[probe] ?: 0) + 1).also { stalls[probe] = it }

    /** What the car answers, without the questions that keep blocking the adapter for seconds. */
    fun repeatable(): List<CarProbe> = answers.values
        .filter { it.outcome == ProbeOutcome.ANSWERED && CarQuestions.worthRepeating(it.probe) && (stalls[it.probe] ?: 0) < MAX_STALLS }
        .map { it.probe }

    private companion object {
        const val PER_BATCH = 4
        const val MAX_STALLS = 3
        const val MAX_LATE = 8
        val DOUBTFUL = setOf(ProbeOutcome.SILENT, ProbeOutcome.UNCLEAR)
    }
}
