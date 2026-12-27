package dev.is300h.obd.runtime

import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportFactory
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.store.AndroidStore

/** Makes connections, and remembers the adapter picked last for auto-start and reconnect. */
internal class SavedAdapter(private val store: AndroidStore, private val transports: TransportFactory) {
    fun save(device: DiscoveredDevice) {
        store.lastAdapterId = device.id
        store.lastAdapterKind = device.kind.name
        store.lastAdapterAddress = device.address
        store.lastAdapterName = device.name
    }

    /** Null when this phone has no Bluetooth, or [address] is not usable. */
    fun transportFor(device: DiscoveredDevice, address: String): ObdTransport? =
        transports.create(device.kind, address, device.name)

    fun transport(): ObdTransport? {
        val address = store.lastAdapterAddress ?: return null
        val kind = TransportKind.entries.firstOrNull { it.name == store.lastAdapterKind } ?: return null
        return transports.create(kind, address, store.lastAdapterName ?: address)
    }
}
