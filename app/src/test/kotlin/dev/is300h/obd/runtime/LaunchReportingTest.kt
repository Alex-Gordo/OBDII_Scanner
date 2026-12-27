package dev.is300h.obd.runtime

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchReportingTest {
    private var uncaught: Throwable? = null

    /** Same shape as the runtime scope. An uncaught error here would close the app. */
    private fun TestScope.runtimeLikeScope() = CoroutineScope(
        SupervisorJob() + StandardTestDispatcher(testScheduler) + CoroutineExceptionHandler { _, t -> uncaught = t },
    )

    @Test
    fun aFailedWriteIsReportedInsteadOfClosingTheApp() = runTest {
        var reported: Throwable? = null
        runtimeLikeScope().launchReporting({ reported = it }) { throw IOException("BLE write timed out") }
        runCurrent()
        assertEquals("BLE write timed out", reported?.message)
        assertNull(uncaught)
    }

    @Test
    fun stoppingTheWorkIsNotReportedAsAnError() = runTest {
        var reported: Throwable? = null
        val job = runtimeLikeScope().launchReporting({ reported = it }) { awaitCancellation() }
        runCurrent()
        job.cancel()
        runCurrent()
        assertTrue(job.isCancelled)
        assertNull(reported)
        assertNull(uncaught)
    }
}
