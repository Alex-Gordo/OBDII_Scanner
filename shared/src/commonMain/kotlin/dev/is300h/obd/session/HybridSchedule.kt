package dev.is300h.obd.session

/**
 * Decides when the slow hybrid queries run while the engine sound follows the
 * car. Between runs the last snapshot is shown again.
 */
class HybridSchedule(private val everyCycles: Int = 4) {
    private var untilNext = 0
    private var lastView: Any? = null

    /**
     * Call once per poll cycle that needs hybrid data. A new [view] is always due,
     * because the last snapshot may lack the readings that screen shows.
     */
    fun due(everyCycle: Boolean, view: Any, everyCycles: Int = this.everyCycles): Boolean {
        val run = everyCycle || untilNext <= 0 || view != lastView
        lastView = view
        untilNext = if (run) everyCycles - 1 else untilNext - 1
        return run
    }

    /** The last snapshot is gone, so the next cycle has to read a new one. */
    fun reset() {
        untilNext = 0
    }
}
