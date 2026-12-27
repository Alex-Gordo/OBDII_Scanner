package dev.is300h.obd.runtime

import dev.is300h.obd.audio.NativeEngineSound
import dev.is300h.obd.store.AndroidStore

internal fun resolvedEngineIndex(store: AndroidStore): Int {
    val stored = store.engineIndex
    if (stored >= 0) return stored
    return NativeEngineSound.defaultEngine
}

internal fun engineNameFor(index: Int): String {
    val names = NativeEngineSound.engineNames
    if (names.isEmpty()) return "LFA-style V10"
    return names[index.coerceIn(0, names.lastIndex)]
}
