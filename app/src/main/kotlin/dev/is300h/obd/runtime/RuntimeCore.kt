package dev.is300h.obd.runtime

import android.content.Context
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.store.AndroidStore
import dev.is300h.obd.ui.ObdUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The open connection, or nulls without one. */
internal class AdapterLink {
    var transport: ObdTransport? = null
    var session: Elm327Session? = null

    /** Demo readings are simulated, so they are shown but never saved with real ones. */
    val isDemo: Boolean get() = transport?.kind == TransportKind.MOCK
}

/** What every part of [ObdRuntime] shares: one scope, one screen state, one store and one connection. */
internal class RuntimeCore(
    val context: Context,
    val scope: CoroutineScope,
    val state: MutableStateFlow<ObdUiState>,
    val store: AndroidStore,
    val now: () -> Long,
) {
    val link = AdapterLink()
    val keeper = TripKeeper(this)

    fun reportFailure(what: String, error: Throwable) =
        state.update { it.copy(status = "$what: ${error.message}") }
}
