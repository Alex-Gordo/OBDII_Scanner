package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Engine speed is read more often only while someone can see it. */
@RunWith(RobolectricTestRunner::class)
class LiveTachPollingTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private class Counts(val rpm: Int, val coolant: Int, val hybrid: Int) {
        val rpmPerCycle = rpm / coolant.toDouble()
    }

    /** Requests in 20 seconds at 60 ms per command. One that asks for several readings counts for each of them. */
    private fun requests(visible: Boolean, healthTest: Boolean = false, singles: Boolean = false): Counts {
        val adapters = FakeAdapters {
            FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019).apply { singleRequestsOnly = singles }).apply { slowMs = 35 }
        }
        val runtime = app.startRuntime(adapters)
        runtime.setEngineForeground(visible)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        if (healthTest) runtime.health.start()
        val sent = adapters.created.single().sent
        runFor(1_000)
        sent.clear()
        runFor(20_000)
        fun readings(pid: String) = sent.count { it.startsWith("01") && pid in it.drop(2).chunked(2) }
        val counts = Counts(readings("0C"), readings("05"), sent.count { it == "2181" })
        runtime.disconnect()
        runFor(1_000)
        return counts
    }

    @Test
    fun aVisibleAppReadsEngineSpeedSeveralTimesPerCycle() {
        assertTrue(requests(visible = true, singles = true).rpmPerCycle > 7)
        assertTrue(requests(visible = true).rpmPerCycle > 2.5)
    }

    @Test
    fun severalReadingsAtOnceMakeTheNeedleQuickerAndTheHybridValuesNoSlower() {
        val before = requests(visible = true, singles = true)
        val after = requests(visible = true)
        val seen = "engine speed ${before.rpm} to ${after.rpm}, coolant ${before.coolant} to ${after.coolant}, hybrid ${before.hybrid} to ${after.hybrid}"
        println(seen)
        assertTrue(seen, after.rpm > before.rpm && after.coolant > 2 * before.coolant && after.hybrid >= before.hybrid)
    }

    @Test
    fun aHiddenAppReadsItOncePerCycle() {
        assertTrue(requests(visible = false).rpmPerCycle < 1.5)
    }

    @Test
    fun aBatteryTestGetsTheTimeInstead() {
        assertTrue(requests(visible = true, healthTest = true).rpmPerCycle < 1.5)
    }
}
