package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.faults.CarModule
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class ModuleReaderTest {
    private fun read(brakes: List<Int>?, parked: Boolean = true, profile: VehicleProfile = VehicleProfiles.IS_300H_2019): FaultReport = runBlocking {
        val car = MockObdTransport(profile).apply { car.brakeCodes = brakes }
        val session = Elm327Session(car, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val report = FaultReader(session).read(profile, nowMs = 5, demo = true, parked = parked)
        assertContains(session.send("010D"), "7E8", message = "the engine still answers afterwards")
        report.also { session.close() }
    }

    private fun FaultReport.of(module: CarModule) = modules.single { it.module == module }

    @Test
    fun brakeCodesAreListedWithoutTouchingTheEngineLight() {
        val report = read(listOf(0x4200, 0x5241))
        assertEquals(listOf("C0200", "C1241"), report.of(CarModule.BRAKES).codes)
        assertTrue(report.faults.isEmpty())
        assertEquals("The engine light is off, and the engine reported no codes. The brakes report C0200, C1241.", report.headline)
        assertContains(report.toText("now"), "Brakes (ABS): C0200, C1241")
    }

    @Test
    fun aSilentOrRefusingUnitIsNotCalledHealthy() {
        assertEquals("No codes", read(emptyList()).of(CarModule.BRAKES).summary)
        val refused = read(null)
        assertEquals("Did not answer", refused.of(CarModule.BRAKES).summary)
        assertEquals("Did not answer", refused.of(CarModule.AIRBAGS).summary)
    }

    @Test
    fun aMovingCarIsNotAsked() {
        val report = read(emptyList(), parked = false)
        assertTrue(report.modules.isEmpty())
        assertContains(report.toText("now"), "stands still")
    }

    @Test
    fun anotherMakeIsNotAsked() {
        val report = read(emptyList(), profile = VehicleProfiles.GENERIC)
        assertTrue(report.modules.isEmpty() && !report.notParked)
    }

    @Test
    fun onlyAnExactAnswerCounts() {
        fun decode(raw: String) = ModuleReader.decode(CarModule.BRAKES, "$raw\r\r>")
        assertEquals(emptyList(), decode("7B8025300").codes)
        assertEquals(listOf("C0200"), decode("7B80453014200").codes)
        assertEquals(listOf("C0200"), decode("7B8037F1378\r7B80453014200").codes, "after asking for more time")
        assertEquals("Did not answer", decode("7B8037F1378").summary)
        assertEquals("Did not answer", decode("7E8025300").summary, "another unit")
        for (silent in listOf("NO DATA", "CAN ERROR", "TIMEOUT", "")) assertEquals("Did not answer", decode(silent).summary)
        // A code more or less than announced, a status byte after each code, an empty code, no number, half a reply.
        for (odd in listOf("7B80453024200", "7B8065301420008", "7B80453010000", "7B80153", "7B81009530442004420")) {
            assertEquals("Unclear answer", decode(odd).summary, odd)
            assertContains(decode(odd).notes().single().text, "there may be codes: 53")
        }
    }
}
