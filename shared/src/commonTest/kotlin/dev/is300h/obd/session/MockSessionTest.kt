package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MockSessionTest {
    @Test
    fun demoAdapterReturnsMode01AndHybridBlocks() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val live = DashboardPoller(session).poll()
        assertTrue(live.rpm != null && live.rpm > 0)
        val hybrid = HybridPoller(session, VehicleProfiles.IS_300H_2019).poll()
        assertEquals(16, hybrid.blockVolts.size)
        assertTrue(hybrid.mg1Rpm != null)
        assertTrue(hybrid.mg2Rpm != null)
        assertTrue(hybrid.mg2TorqueNm != null)
        assertTrue(hybrid.socPercent != null)
        session.close()
    }

    @Test
    fun esDemoReturnsMixedBlocksAndDoesNotCrashOnMissingPid() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.ES_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val hybrid = HybridPoller(session, VehicleProfiles.ES_300H_2019).poll()
        assertTrue(hybrid.blockVolts.isNotEmpty())
        assertTrue(hybrid.blockVolts.size >= 11)
        assertTrue(hybrid.mixedBlockWidths || hybrid.blockVolts.any { it > 28.0 })
        assertTrue(hybrid.deltaBlockV != null && hybrid.deltaBlockV < 1.0)
        session.close()
    }

    @Test
    fun busLockIsReleasedBetweenExplorerStyleRequests() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val dashboard = async {
            // Starts while the explorer-style request holds the header, then runs after release.
            delay(30)
            DashboardPoller(session).poll()
        }
        session.withBus {
            session.selectEcu("7E2", "7EA")
            session.send("2181", timeoutMs = 4_000)
            session.restoreFunctional()
        }
        val live = dashboard.await()
        assertTrue(live.rpm != null && live.rpm > 0)
        session.close()
    }
}
