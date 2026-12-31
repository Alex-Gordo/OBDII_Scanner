package dev.is300h.obd.connection

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Byte pipe to an ELM327-compatible adapter.
 *
 * This interface lives in commonMain so Android, iOS, and unit tests share one
 * session implementation. Platform code only has to move bytes:
 *
 *  - Android app: BLE GATT serial + Classic SPP
 *  - iOS (later): CoreBluetooth GATT serial only — iOS does not expose Classic SPP
 *  - Tests / demo: [MockObdTransport]
 */
interface ObdTransport {
    val id: String
    val displayName: String
    val kind: TransportKind

    /** Incoming adapter bytes. Collect this *before* [connect] so nothing is lost. */
    val incoming: Flow<ByteArray>

    val isConnected: Boolean

    /**
     * Unexpected loss of an established link. A local [disconnect] does not emit.
     * Default is empty so test fakes stay small.
     */
    val linkDrops: Flow<Unit>
        get() = emptyFlow()

    /** Ask the phone for quick round trips. Only Bluetooth LE has a choice. */
    fun requestFastLink() {}

    suspend fun connect()
    suspend fun disconnect()
    suspend fun write(data: ByteArray)
}

enum class TransportKind {
    BLE,
    CLASSIC_SPP,
    MOCK,
}

/** One row in the device picker. */
data class DiscoveredDevice(
    val id: String,
    val name: String,
    val kind: TransportKind,
    val address: String? = null,
    val rssi: Int? = null,
    val bonded: Boolean = false,
    val likelyObd: Boolean = false,
)
