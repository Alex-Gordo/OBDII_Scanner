package dev.is300h.obd.connection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TransportTimeoutTest {
    /** The runtime stops on CancellationException, so a timeout must be an ordinary failure. */
    @Test
    fun timeoutIsAnIoFailureNotACancellation() = runTest {
        val error = runCatching {
            withIoTimeout(3_000, "BLE write timed out") { awaitCancellation() }
        }.exceptionOrNull()
        assertTrue("was $error", error is IOException && error !is CancellationException)
        assertEquals("BLE write timed out", error?.message)
    }

    @Test
    fun realCancellationStillPassesThrough() = runTest {
        var seen: Throwable? = null
        val job = launch {
            try {
                withIoTimeout(3_000, "timed out") { awaitCancellation() }
            } catch (t: Throwable) {
                seen = t
                throw t
            }
        }
        runCurrent()
        job.cancel()
        job.join()
        assertTrue("was $seen", seen is CancellationException)
    }

    @Test
    fun resultAndErrorsPassThrough() = runTest {
        assertEquals(7, withIoTimeout(3_000, "timed out") { 7 })
        val waiter = CompletableDeferred<Unit>()
        waiter.completeExceptionally(IllegalStateException("BLE disconnected"))
        val error = runCatching { withIoTimeout(3_000, "timed out") { waiter.await() } }.exceptionOrNull()
        assertTrue("was $error", error is IllegalStateException)
    }
}
