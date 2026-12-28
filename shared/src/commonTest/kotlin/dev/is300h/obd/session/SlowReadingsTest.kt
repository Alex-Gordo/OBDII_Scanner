package dev.is300h.obd.session

import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlowReadingsTest {
    private fun skipsAndKeeps(profile: VehicleProfile, skipped: List<String>) = runTest {
        val (transport, session) = connectTimed(profile)
        val poller = HybridPoller(session, profile)
        val full = poller.poll()
        transport.sent.clear()
        val next = poller.poll(slowFrom = full)

        val sent = transport.sent.map { it.second }
        // One ECU after the other, in the order of the profile.
        val queries = (profile.hybridQueries + profile.powertrainQueries).groupBy { it.requestHeader }.values.flatten().map { it.request }
        assertEquals(queries - skipped.toSet(), sent.filter { it in queries })
        assertTrue(full.temperaturesC.isNotEmpty())
        assertEquals(full.temperaturesC, next.temperaturesC)
        assertEquals(full.inverterMg1TempC, next.inverterMg1TempC)
        assertEquals(full.inverterMg2TempC, next.inverterMg2TempC)
        assertEquals(full.inverterCoolantC, next.inverterCoolantC)
        assertEquals(full.blockResistancesOhm, next.blockResistancesOhm)
        assertEquals(full.coolingFanMode, next.coolingFanMode)
        assertEquals(full.pidStatus.toList(), next.pidStatus.toList())
    }

    @Test
    fun is300hSkipsSixQueries() = skipsAndKeeps(
        VehicleProfiles.IS_300H_2019,
        listOf("2187", "2170", "2171", "2175", "2195", "219B"),
    )

    @Test
    fun es300hSkipsItsFallbacksToo() = skipsAndKeeps(
        VehicleProfiles.ES_300H_2019,
        listOf("2187", "221814", "2170", "2171", "2175", "2195", "219B", "2210A4", "2210A5", "2210B2"),
    )

    @Test
    fun oldValuesAreDroppedWhenTheCarStopsAnswering() = runTest {
        val (transport, session) = connectTimed()
        val poller = HybridPoller(session, VehicleProfiles.IS_300H_2019)
        val full = poller.poll()
        transport.car.unreachableCar = true
        val next = poller.poll(slowFrom = full)
        assertTrue(next.temperaturesC.isEmpty())
        assertEquals(null, next.inverterCoolantC)
    }
}
