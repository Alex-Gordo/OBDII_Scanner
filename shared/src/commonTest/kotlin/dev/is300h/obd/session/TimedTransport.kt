package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime

/** The demo car with a slower link. Notes when each command was sent. */
internal class TimedTransport(
    private val now: () -> Long,
    val car: MockObdTransport,
) : ObdTransport by car {
    val sent = mutableListOf<Pair<Long, String>>()

    /** The adapter takes commands and never answers. */
    var silent = false
    var extraMs = EXTRA_MS

    override suspend fun write(data: ByteArray) {
        sent += now() to data.decodeToString().trim()
        delay(extraMs)
        if (!silent) car.write(data)
    }

    companion object {
        /** On top of the 25 ms of the demo adapter, 60 ms per command. */
        const val EXTRA_MS = 35L
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun TestScope.connectTimed(
    profile: VehicleProfile = VehicleProfiles.IS_300H_2019,
): Pair<TimedTransport, Elm327Session> {
    val transport = TimedTransport({ currentTime }, MockObdTransport(profile))
    transport.connect()
    val session = Elm327Session(transport, backgroundScope)
    session.open()
    session.initialize()
    return transport to session
}
