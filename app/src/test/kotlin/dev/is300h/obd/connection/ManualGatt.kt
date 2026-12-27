package dev.is300h.obd.connection

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.app.Application
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.runtime.runFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowBluetoothGatt

/** An adapter whose answers the test gives by hand. */
@Implements(BluetoothGatt::class)
class ManualGatt : ShadowBluetoothGatt() {
    @Implementation
    override fun requestMtu(mtu: Int): Boolean = true

    @Implementation
    override fun writeCharacteristic(characteristic: BluetoothGattCharacteristic, value: ByteArray, writeType: Int): Int = 0
}

/** The transport connected to a [ManualGatt]. */
internal class BleBench {
    private val app = ApplicationProvider.getApplicationContext<Application>().also {
        shadowOf(it).grantPermissions(BLUETOOTH_CONNECT)
    }
    private val adapter = app.getSystemService(BluetoothManager::class.java).adapter.also { shadowOf(it).setEnabled(true) }
    private val device = adapter.getRemoteDevice("00:11:22:33:44:55")
    val transport = BleObdTransport(app, device)
    val main = CoroutineScope(Dispatchers.Main)
    val gatt get() = shadowOf(device).bluetoothGatts.single()
    val callback: BluetoothGattCallback get() = shadowOf(gatt).gattCallback

    /** Connect up to the point where the app has asked for a larger packet size. */
    fun connectUntilMtuRequest(): Deferred<Unit> {
        val connecting = main.async { transport.connect() }
        runFor(10)
        val service = BluetoothGattService(BleSerialProfile.uuid16("FFF0"), 0)
        val rx = characteristic("FFF1", BluetoothGattCharacteristic.PROPERTY_NOTIFY)
        val enableNotify = BluetoothGattDescriptor(BleSerialProfile.CCCD, 0)
        rx.addDescriptor(enableNotify)
        service.addCharacteristic(rx)
        service.addCharacteristic(characteristic("FFF2", BluetoothGattCharacteristic.PROPERTY_WRITE))
        shadowOf(gatt).addDiscoverableService(service)
        gatt.discoverServices()
        callback.onServicesDiscovered(gatt, BluetoothGatt.GATT_SUCCESS)
        callback.onDescriptorWrite(gatt, enableNotify, BluetoothGatt.GATT_SUCCESS)
        runFor(10)
        return connecting
    }

    private fun characteristic(uuid: String, properties: Int) =
        BluetoothGattCharacteristic(BleSerialProfile.uuid16(uuid), properties, 0)

    fun loseLink() =
        callback.onConnectionStateChange(gatt, BluetoothGatt.GATT_FAILURE, BluetoothProfile.STATE_DISCONNECTED)
}
