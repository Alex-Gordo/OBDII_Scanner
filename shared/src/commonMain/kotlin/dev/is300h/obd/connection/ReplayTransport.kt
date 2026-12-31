package dev.is300h.obd.connection

import dev.is300h.obd.cartest.CarRecording
import dev.is300h.obd.vehicle.VehicleProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Plays a recorded drive back in real time, as if the car were there. Every reply is one that this car gave.
 * A question that is not in the recording gets no answer, also one for several readings at once, so the app
 * asks for them one at a time.
 */
class ReplayTransport(private val recording: CarRecording, private val now: () -> Long) : ObdTransport {
    val profile: VehicleProfile get() = recording.profile
    override val id: String = "replay:${profile.id}"
    override val displayName: String = "Replay (${profile.displayName})"

    /** Like the demo, so nothing of it is saved with real drives. */
    override val kind: TransportKind = TransportKind.MOCK

    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    override val incoming: Flow<ByteArray> = _incoming
    private val ends = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the recording is over. */
    override val linkDrops: Flow<Unit> = ends
    override var isConnected: Boolean = false
        private set

    private val adapter = MockAdapter()
    private var startedMs = 0L

    override suspend fun connect() {
        startedMs = now()
        isConnected = true
    }

    override suspend fun disconnect() {
        isConnected = false
    }

    override suspend fun write(data: ByteArray) {
        if (!isConnected) return
        val command = data.decodeToString().trim()
        delay(REPLY_MS)
        val ms = recording.startMs + now() - startedMs
        if (ms > recording.endMs) ends.tryEmit(Unit)
        _incoming.emit(adapter.framed(command, respond(command.replace(" ", "").uppercase(), ms)).encodeToByteArray())
    }

    private fun respond(cmd: String, ms: Long): String = when {
        // The voltage at the plug is not in the recording.
        cmd == "ATRV" -> "?"
        cmd.startsWith("AT") -> adapter.at(cmd)
        ms > recording.endMs -> NO_DATA
        else -> recording.reply(ms, adapter.header, cmd) ?: NO_DATA
    }

    private companion object {
        const val REPLY_MS = 25L
    }
}
