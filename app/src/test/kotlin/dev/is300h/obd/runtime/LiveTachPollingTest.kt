package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Engine speed is read more often only while someone can see it. */
@RunWith(RobolectricTestRunner::class)
class LiveTachPollingTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    /** Engine speed readings per coolant reading, which is made once per cycle. */
    private fun rpmReadingsPerCycle(visible: Boolean, healthTest: Boolean = false): Double {
        val adapters = FakeAdapters()
        val runtime = app.startRuntime(adapters)
        runtime.setEngineForeground(visible)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        if (healthTest) runtime.startHealthTest()
        val sent = adapters.created.single().sent
        runFor(1_000)
        sent.clear()
        runFor(20_000)
        runtime.disconnect()
        runFor(1_000)
        return sent.count { it == "010C" } / sent.count { it == "0105" }.toDouble()
    }

    @Test
    fun aVisibleAppReadsEngineSpeedSeveralTimesPerCycle() {
        val visible = rpmReadingsPerCycle(visible = true)
        assertTrue("$visible per cycle", visible > 7)
    }

    @Test
    fun aHiddenAppReadsItOncePerCycle() {
        val hidden = rpmReadingsPerCycle(visible = false)
        assertTrue("$hidden per cycle", hidden < 1.5)
    }

    @Test
    fun aBatteryTestGetsTheTimeInstead() {
        val testing = rpmReadingsPerCycle(visible = true, healthTest = true)
        assertTrue("$testing per cycle", testing < 1.5)
    }
}
