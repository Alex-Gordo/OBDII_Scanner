package dev.is300h.obd.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Launch adapter work started by a button and pass a failure to [onError].
 *
 * The adapter can drop out during any write. The runtime scope has no exception
 * handler, so an error that leaves a plain `launch` closes the app.
 */
internal fun CoroutineScope.launchReporting(
    onError: (Throwable) -> Unit,
    block: suspend CoroutineScope.() -> Unit,
): Job = launch {
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (t: Throwable) {
        onError(t)
    }
}
