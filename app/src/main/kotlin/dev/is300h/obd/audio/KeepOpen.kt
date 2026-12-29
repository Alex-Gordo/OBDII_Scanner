package dev.is300h.obd.audio

/**
 * Opens the output again whenever it fails, so the sound does not stay away until it is switched
 * off and on. Returns when [running] turns false or the thread is interrupted.
 */
internal fun <T : Any> keepOpen(running: () -> Boolean, open: () -> T?, pauseMs: Long = 1_000L, play: (T) -> Unit) {
    while (running()) {
        open()?.let { output -> runCatching { play(output) } }
        try {
            if (running()) Thread.sleep(pauseMs)
        } catch (_: InterruptedException) {
            return
        }
    }
}
