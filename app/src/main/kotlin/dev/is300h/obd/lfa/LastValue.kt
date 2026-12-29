package dev.is300h.obd.lfa

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** The last [value] that was not null. A part of a page keeps its place with dashes when the car misses one answer. */
@Composable
internal fun <T : Any> rememberLast(key: Any?, value: T?): T? {
    val last = remember(key) { LastValue<T>() }
    if (value != null) last.value = value
    return last.value
}

private class LastValue<T>(var value: T? = null)
