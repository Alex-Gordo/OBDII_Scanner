package dev.is300h.obd.vehicle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VehicleProfileTest {
    @Test
    fun threeProfilesAreSelectable() {
        assertEquals(3, VehicleProfiles.ALL.size)
        assertEquals("is300h_2019", VehicleProfiles.byId("is300h_2019").id)
        assertEquals("es300h_2019", VehicleProfiles.byId("es300h_2019").id)
        assertEquals("generic", VehicleProfiles.byId("missing").id)
    }

    @Test
    fun genericHasNoHybridQueries() {
        assertFalse(VehicleProfiles.GENERIC.hybridSupported)
        assertTrue(VehicleProfiles.GENERIC.hybridQueries.isEmpty())
    }

    @Test
    fun esProfileHasMode21AndMode22Fallbacks() {
        val ids = VehicleProfiles.ES_300H_2019.hybridQueries.map { it.id }
        assertTrue("2181" in ids)
        assertTrue("221F5B" in ids)
        assertTrue("22182E" in ids)
        assertTrue(VehicleProfiles.ES_300H_2019.hasCentralGateway)
        assertTrue(VehicleProfiles.ES_300H_2019.communitySourced)
        val power = VehicleProfiles.ES_300H_2019.powertrainQueries.map { it.id }
        assertTrue("2161" in power)
        assertTrue("2210A1" in power)
    }

    @Test
    fun isProfileUses7E2() {
        val q = VehicleProfiles.IS_300H_2019.hybridQueries.first()
        assertEquals("7E2", q.requestHeader)
        assertEquals("7EA", q.responseHeader)
        assertFalse(VehicleProfiles.IS_300H_2019.hasCentralGateway)
        val power = VehicleProfiles.IS_300H_2019.powertrainQueries.map { it.id }
        assertTrue("2168" in power)
        assertTrue("2175" in power)
        assertTrue("019A" in VehicleProfiles.IS_300H_2019.hybridQueries.map { it.id })
    }
}
