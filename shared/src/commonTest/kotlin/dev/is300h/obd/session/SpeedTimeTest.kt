package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** Acceleration is a change of speed over time, so the time must be that of the speed reply. */
class SpeedTimeTest {
    private var clockMs = 0L

    /** Every request takes 100 ms on [clockMs], and the ones in [slow] two seconds. */
    private inner class SlowCar(private val slow: Set<String>, private val car: ObdTransport = MockObdTransport(VehicleProfiles.IS_300H_2019)) :
        ObdTransport by car {
        override suspend fun write(data: ByteArray) {
            clockMs += if (data.decodeToString().trim() in slow) 2_000 else 100
            car.write(data)
        }
    }

    /** Time from the start of a round to its last speed reply, and to its end. */
    private fun round(slow: Set<String>, withDrive: Boolean): Pair<Long, Long> = runBlocking {
        val session = Elm327Session(SlowCar(slow), CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.withBus { session.restoreFunctional() }
        val start = clockMs
        var speedAt = 0L
        DashboardPoller(session, StandardReader(session, grouping = false)).poll(drive = DriveSampler(session).takeIf { withDrive }, onSpeedRead = { speedAt = clockMs })
        session.close()
        speedAt - start to clockMs - start
    }

    @Test
    fun aSlowReplyAfterTheSpeedDoesNotMoveItsTime() {
        assertEquals(200L to 800L, round(emptySet(), withDrive = false))
        assertEquals(200L to 2_700L, round(setOf("0105"), withDrive = false))
    }

    @Test
    fun withTheEngineSoundTheLastOfTheExtraSpeedReadingsCounts() {
        val (speed, end) = round(setOf("0149"), withDrive = true)
        assertEquals(2_000, end - speed, "only the pedal reply comes after the last speed")
    }
}
