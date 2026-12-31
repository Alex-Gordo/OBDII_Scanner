package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session

/**
 * Notices when the Bluetooth link has become slow. The phone asks for a fast link when it connects, but the
 * adapter can ask for a slower one at any time after that. The adapter answers `ATRV` without the car, so the
 * time that takes is the speed of the link alone.
 */
class LinkPace(private val now: () -> Long) {
    private var lastCheckMs = now()
    private var slow = 0

    /** True when the fast link should be asked for again. Does nothing until the next check is due. */
    suspend fun hasSlowedDown(session: Elm327Session): Boolean {
        if (slow == 0 && now() - lastCheckMs < EVERY_MS) return false
        // Timed inside the bus lock, so another question in the queue does not count.
        val tookMs = session.withBus {
            val start = now()
            session.send("ATRV")
            now() - start
        }
        lastCheckMs = now()
        slow = if (tookMs >= SLOW_MS) slow + 1 else 0
        if (slow < 2) return false
        slow = 0
        return true
    }

    companion object {
        /** An adapter that insists on a slow link is not asked more often than this. */
        const val EVERY_MS = 15_000L

        /** A fast link takes about 50 ms, according to obd2-reader. Not measured on the Veepeak. */
        const val SLOW_MS = 150L
    }
}
