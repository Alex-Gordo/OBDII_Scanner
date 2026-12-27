package dev.is300h.obd.connection

import android.bluetooth.BluetoothGatt
import dev.is300h.obd.runtime.runFor
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ManualGatt::class])
class BleObdTransportTest {
    private val bench = BleBench()

    @Test
    fun connectWaitsForThePacketSizeAnswer() {
        val connecting = bench.connectUntilMtuRequest()
        assertFalse(connecting.isCompleted)
        bench.callback.onMtuChanged(bench.gatt, 185, BluetoothGatt.GATT_SUCCESS)
        runFor(10)
        assertTrue(connecting.isCompleted && bench.transport.isConnected)
    }

    @Test
    fun connectGoesOnWhenTheAdapterIgnoresThePacketSize() {
        val connecting = bench.connectUntilMtuRequest()
        runFor(2_100)
        assertTrue(connecting.isCompleted && bench.transport.isConnected)
    }

    @Test
    fun aLinkLostWhileConnectingFailsTheConnection() {
        val connecting = bench.connectUntilMtuRequest()
        bench.loseLink()
        runFor(10)
        assertEquals("BLE disconnected while connecting", connecting.getCompletionExceptionOrNull()?.message)
    }

    @Test
    fun aLostLinkEndsTheWriteAtOnce() {
        bench.connectUntilMtuRequest()
        bench.callback.onMtuChanged(bench.gatt, 185, BluetoothGatt.GATT_SUCCESS)
        runFor(10)
        val writing = bench.main.async { bench.transport.write("010C\r".encodeToByteArray()) }
        runFor(10)
        assertFalse(writing.isCompleted)
        bench.loseLink()
        runFor(10)
        assertNotNull(writing.getCompletionExceptionOrNull())
    }
}
