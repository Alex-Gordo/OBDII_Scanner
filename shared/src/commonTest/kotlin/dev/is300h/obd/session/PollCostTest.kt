package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every command costs one Bluetooth round trip, so the number per poll cycle sets the refresh rate. */
class PollCostTest {
    private class Counting(private val inner: ObdTransport) : ObdTransport by inner {
        var writes = 0

        override suspend fun write(data: ByteArray) {
            writes++
            inner.write(data)
        }
    }

    private fun commandsInSecondCycle(withHybrid: Boolean, profile: VehicleProfile = VehicleProfiles.IS_300H_2019, powertrain: Boolean = false, grouping: Boolean = false) = runBlocking {
        val transport = Counting(MockObdTransport(profile))
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val reader = StandardReader(session, grouping)
        suspend fun cycle() {
            DiagnosticPoller(session, reader).pollTripPids(DashboardPoller(session, reader).poll())
            if (withHybrid) HybridPoller(session, profile).poll(includePowertrain = powertrain)
        }
        cycle()
        val before = transport.writes
        cycle()
        (transport.writes - before).also { session.close() }
    }

    @Test
    fun aCycleWithoutHybridDataOnlyAsksForReadings() {
        assertEquals(11, commandsInSecondCycle(withHybrid = false))
    }

    @Test
    fun askingForSeveralReadingsAtOnceTakesThreeCommandsInsteadOfEleven() {
        assertEquals(3, commandsInSecondCycle(withHybrid = false, grouping = true))
    }

    @Test
    fun aHybridCycleSelectsAndRestoresOnce() {
        // 11 readings, 5 to select the hybrid ECU, 6 hybrid queries, 2 inverter temperatures, 3 to restore.
        assertEquals(27, commandsInSecondCycle(withHybrid = true))
    }

    @Test
    fun theEsAsksEachOfItsThreeEcusOnlyOnce() {
        // 11 readings, 15 to select three ECUs, 11 hybrid queries, 4 inverter temperatures, 3 to restore.
        assertEquals(44, commandsInSecondCycle(withHybrid = true, VehicleProfiles.ES_300H_2019))
        // 12 more powertrain queries, and no other change of ECU.
        assertEquals(56, commandsInSecondCycle(withHybrid = true, VehicleProfiles.ES_300H_2019, powertrain = true))
    }
}
