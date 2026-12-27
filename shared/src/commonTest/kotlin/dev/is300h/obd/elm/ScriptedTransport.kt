package dev.is300h.obd.elm

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

internal class ScriptedTransport(
    private val failWriteOf: String? = null,
    private val respond: suspend (String, suspend (String) -> Unit) -> Unit,
) : ObdTransport {
    override val id: String = "scripted"
    override val displayName: String = "Scripted adapter"
    override val kind: TransportKind = TransportKind.MOCK
    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 16)
    override val incoming: Flow<ByteArray> = _incoming
    override var isConnected: Boolean = false
        private set
    private val scope = CoroutineScope(Dispatchers.Default)

    override suspend fun connect() {
        isConnected = true
    }

    override suspend fun disconnect() {
        isConnected = false
    }

    override suspend fun write(data: ByteArray) {
        val command = data.decodeToString().trim().trimEnd('\r', '\n')
        scope.launch {
            respond(command) { chunk -> _incoming.emit(chunk.encodeToByteArray()) }
        }
        check(command != failWriteOf) { "BLE write timed out" }
    }
}
