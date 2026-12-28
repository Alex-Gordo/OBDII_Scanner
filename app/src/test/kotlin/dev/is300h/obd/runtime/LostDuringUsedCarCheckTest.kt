package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Half a check must not become a report that looks complete. */
@RunWith(RobolectricTestRunner::class)
class LostDuringUsedCarCheckTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private lateinit var adapter: FakeAdapter
    private val runtime = ObdRuntime(
        app,
        FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019)).also { adapter = it } },
        ::simulatedNow,
    )

    private fun reports() = File(app.filesDir, "logs").listFiles().orEmpty().filter { it.name.startsWith("used_car") }

    private fun checkFor(ms: Long) {
        runtime.connectDevice(VEEPEAK)
        runFor(6_000)
        runtime.reports.runUsedCarCheck()
        runFor(ms)
    }

    @Test
    fun aLostLinkOrADisconnectSavesNothing() {
        for (end in listOf({ adapter.breakLink() }, { runtime.disconnect() })) for (ms in listOf(300L, 700L, 900L)) {
            checkFor(ms)
            assertTrue("still running after $ms ms", runtime.state.value.checks.runningUsedCar)
            end()
            runFor(60_000)
            assertFalse(runtime.state.value.checks.runningUsedCar)
            assertEquals(emptyList<File>(), reports())
        }
    }

    @Test
    fun aCheckThatFinishesIsSaved() {
        checkFor(20_000)
        assertTrue(reports().single { it.extension == "txt" }.readText().contains("HV blocks: 16"))
    }
}
