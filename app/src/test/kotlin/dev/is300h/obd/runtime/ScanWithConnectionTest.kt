package dev.is300h.obd.runtime

import android.Manifest
import android.bluetooth.BluetoothManager
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** "Scanning…" never stays on the screen after the scan, whatever the connection does. */
@RunWith(RobolectricTestRunner::class)
class ScanWithConnectionTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val adapters = FakeAdapters { FakeAdapter(refuse = it > 0) }
    private val runtime = app.startRuntime(adapters)
    private val state get() = runtime.state.value

    @Before
    fun connect() {
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        shadowOf(app.getSystemService(BluetoothManager::class.java).adapter).setEnabled(true)
        runtime.setAutoStart(false)
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertNotNull(state.connectedName)
    }

    @Test
    fun aScanWhileConnectedSaysItFinished() {
        runtime.scan.startScan()
        runFor(31_000)
        assertEquals("Scan finished.", state.status)
    }

    @Test
    fun aScanAfterALostLinkSaysHowItEnded() {
        adapters.created[0].dropLink()
        runFor(500)
        assertTrue(state.linkLost)
        runFor(TripKeeper.PATIENCE_MS + 60_000)
        runtime.scan.startScan()
        runFor(31_000)
        assertTrue(state.status, state.status.startsWith("No adapters found"))
    }
}
