package dev.is300h.obd.audio

/**
 * The sound of the rattle finder: a short chirp, then slow bass steps. The chirp shows how late the speakers play, so
 * that each step is looked for where it was heard and not where it was sent. Bluetooth can be half a second late.
 */
object RattleSweep {
    const val RATE = 48_000
    const val STEP_FRAMES = RATE / 2
    const val STEPS = 24
    const val TAIL_SECONDS = 1.0
    private const val LEAD = RATE / 4
    private const val AMPLITUDE = 0.25
    private val chirp = SweepTone(RATE, seconds = 0.3, fromHz = 500.0, toHz = 6_000.0)

    /** Frames from the start of [intro] to the first bass step. */
    val introFrames: Int = LEAD + chirp.frames + RATE * 2 / 5

    fun intro(): ShortArray {
        val out = ShortArray(introFrames * 2)
        chirp.samples.forEachIndexed { i, sample ->
            val value = (sample * AMPLITUDE * 32_767).toInt().toShort()
            out[(LEAD + i) * 2] = value
            out[(LEAD + i) * 2 + 1] = value
        }
        return out
    }

    fun hz(step: Int): Double = RattleFinder.sweepHz(step + 0.5, STEPS.toDouble())

    fun step(step: Int): ShortArray = SignalGen.sine(STEP_FRAMES, RATE, hz(step), amplitude = AMPLITUDE)

    /**
     * Null when the microphone did not hear the chirp. [heardAt] are the frames of the recording at which the user
     * tapped that it rattled.
     */
    fun analyze(recording: ShortArray, heardAt: List<Int>): List<RattleMarker>? {
        val samples = ToneAnalysis.pcmToDouble(recording)
        val head = samples.copyOf(minOf(samples.size, introFrames + 2 * RATE))
        val loudness = SweepResponse(chirp, head).envelope(chirp.fromHz, chirp.toHz)
        val arrival = SweepArrivals.find(loudness, LEAD, 0, 1, RATE)?.turns?.first() ?: return null
        val firstStep = introFrames + (arrival - LEAD).toInt()
        val marked = heardAt.map { (it - firstStep) / STEP_FRAMES }.toSet()
        return (0 until STEPS).mapNotNull { step ->
            // The end of a step, when the sound has settled.
            val to = firstStep + (step + 1) * STEP_FRAMES - RATE / 50
            if (to > samples.size) return@mapNotNull null
            RattleFinder.analyzeWindow(samples.copyOfRange(to - RATE / 5, to), RATE, hz(step), step in marked)
        }
    }
}
