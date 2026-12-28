package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.Mode01Decoder

/** Engine speed and speed at the start of every turn: does the car answer, and does it stand still? */
internal class SpeedCheck(private val demo: Boolean, private val now: () -> Long, private val asker: Asker) {
    private var kmh: Double? = null
    private var readAtMs = 0L
    private var misses = 0
    private var heardSinceBreak = true

    /** When the car last said something. */
    var heardAtMs = now()
        private set

    var answering = false
        private set

    /** The drive has begun. */
    var moved = false
        private set

    val known: Boolean get() = demo || kmh != null

    /** The car answers, but not with its speed. One lost reply does not count as that. */
    val hidden: Boolean get() = misses >= MANY

    // The demo car always drives.
    val standing: Boolean get() = demo || kmh == 0.0

    /** False when the car may have driven off since its speed was read. */
    val fresh: Boolean get() = now() - readAtMs < HOLDS_MS

    suspend fun read(session: Elm327Session) {
        kmh = null
        answering = false
        val rpm = asker.ask(session, CarQuestions.RPM) ?: return
        val speed = asker.ask(session, CarQuestions.SPEED) ?: return
        readAtMs = now()
        kmh = Mode01Decoder.decodeFromRaw(0x0D, speed)
        answering = kmh != null || Mode01Decoder.decodeFromRaw(0x0C, rpm) != null
        if (known) misses = 0 else if (answering) misses++
        if (answering) {
            heardAtMs = now()
            heardSinceBreak = true
        }
        if (known && !standing) moved = true
    }

    /** The adapter was away, so the car could not be heard. Its silence counts from now, but only once. */
    fun listenAgain() {
        if (!heardSinceBreak) return
        heardSinceBreak = false
        heardAtMs = now()
    }

    private companion object {
        const val HOLDS_MS = 2_000L
        const val MANY = 5
    }
}
