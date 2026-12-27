package dev.is300h.obd.audio

/**
 * JNI entry to the firing-order core and the Oboe output stream.
 * [available] is false when the native library cannot be loaded, and the
 * Kotlin synth stays in charge.
 */
object NativeEngineSound {
    val available: Boolean
    val engineNames: List<String>
    val defaultEngine: Int

    init {
        var loaded = false
        var names = emptyList<String>()
        var defaultIndex = 0
        try {
            System.loadLibrary("engine_sound")
            val count = nativeEngineCount()
            names = List(count) { nativeEngineName(it) }
            defaultIndex = nativeDefaultEngine().coerceIn(0, (count - 1).coerceAtLeast(0))
            loaded = count > 0
        } catch (_: Throwable) {
            loaded = false
        }
        available = loaded
        engineNames = names
        defaultEngine = defaultIndex
    }

    fun start(engineIndex: Int): Boolean = available && nativeStart(engineIndex)
    fun stop() { if (available) nativeStop() }
    fun setEngine(engineIndex: Int) { if (available) nativeSetEngine(engineIndex) }
    fun setTarget(rpm: Float, load: Float, volume: Float, audible: Boolean, sparkCut: Boolean, slewMs: Float) {
        if (available) nativeSetTarget(rpm, load, volume, audible, sparkCut, slewMs)
    }
    fun gearIn() { if (available) nativeGearIn() }
    fun idleRpm(engineIndex: Int): Float = nativeEngineIdle(engineIndex)
    fun redlineRpm(engineIndex: Int): Float = nativeEngineRedline(engineIndex)
    fun latencyMs(): Float = if (available) nativeLatencyMs() else 0f

    private external fun nativeStart(engineIndex: Int): Boolean
    private external fun nativeStop()
    private external fun nativeSetEngine(engineIndex: Int)
    private external fun nativeSetTarget(rpm: Float, load: Float, volume: Float, audible: Boolean, sparkCut: Boolean, slewMs: Float)
    private external fun nativeGearIn()
    private external fun nativeEngineIdle(index: Int): Float
    private external fun nativeEngineRedline(index: Int): Float
    private external fun nativeLatencyMs(): Float
    private external fun nativeEngineCount(): Int
    private external fun nativeDefaultEngine(): Int
    private external fun nativeEngineName(index: Int): String
    private external fun nativeSampleRate(): Int
}
