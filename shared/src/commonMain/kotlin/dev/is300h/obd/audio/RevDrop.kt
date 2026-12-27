package dev.is300h.obd.audio

/** Notices revs falling fast with the throttle closed, checked 40 times a second. */
internal class RevDrop(private val sampleRate: Int) {
    var falling = false
        private set
    private var rpmAtWindow = 0f
    private var samples = 0

    /** Call once per audio sample. */
    fun track(rpm: Float, load: Float) {
        samples++
        if (samples < sampleRate / 40) return
        falling = (rpm - rpmAtWindow) / (samples.toFloat() / sampleRate) < -700f && load < 0.28f
        rpmAtWindow = rpm
        samples = 0
    }
}
