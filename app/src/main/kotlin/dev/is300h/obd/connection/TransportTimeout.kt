package dev.is300h.obd.connection

import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/**
 * Run [block] with a time limit and report a timeout as an [IOException].
 *
 * `withTimeout` throws a CancellationException. The runtime reads that as "the
 * user cancelled" and stops reconnecting and polling, so a slow adapter must not
 * surface as one. Real cancellation still passes through unchanged.
 */
internal suspend fun <T : Any> withIoTimeout(
    timeoutMs: Long,
    message: String,
    block: suspend () -> T,
): T = withTimeoutOrNull(timeoutMs) { block() } ?: throw IOException(message)
