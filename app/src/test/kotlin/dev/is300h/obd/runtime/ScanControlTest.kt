package dev.is300h.obd.runtime

import android.Manifest
import android.bluetooth.BluetoothManager
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** A scan says what stands in its way, and it ends. */
@RunWith(RobolectricTestRunner::class)
class ScanControlTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val runtime = app.runtime
    private val state get() = runtime.state.value
    private val bluetooth = shadowOf(app.getSystemService(BluetoothManager::class.java).adapter)

    private fun allow() = shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)

    @Test
    fun withoutThePermissionItSaysWhatToAllow() {
        runtime.scan.startScan()
        assertFalse(state.scanning)
        assertTrue(state.status, "Nearby devices" in state.status)
    }

    @Test
    fun withBluetoothOffItSaysSoInsteadOfScanningForever() {
        allow()
        bluetooth.setEnabled(false)
        runtime.scan.startScan()
        assertFalse(state.scanning)
        assertEquals("Bluetooth is off. Turn it on and tap Scan again.", state.status)
    }

    @Test
    fun aScanThatFindsNothingEndsByItself() {
        allow()
        bluetooth.setEnabled(true)
        runtime.scan.startScan()
        runFor(29_000)
        assertTrue(state.scanning)
        runFor(2_000)
        assertFalse(state.scanning)
        assertTrue(state.status, state.status.startsWith("No adapters found"))
    }

    @Test
    fun anEndedScanLeavesTheStatusOfAConnectionAlone() {
        allow()
        bluetooth.setEnabled(true)
        runtime.scan.startScan()
        runtime.connectMock()
        runFor(31_000)
        assertFalse(state.scanning)
        assertFalse(state.status, state.status.startsWith("No adapters found"))
    }

    @Test
    fun anEndedScanLeavesTheStatusOfAStartingConnectionAlone() {
        allow()
        bluetooth.setEnabled(true)
        runtime.scan.startScan()
        runtime.connectMock()
        assertTrue(state.connecting)
        val status = state.status
        runtime.scan.stopScan()
        assertFalse(state.scanning)
        assertEquals(status, state.status)
    }
}
