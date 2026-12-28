package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.faults.CarModule
import dev.is300h.obd.faults.ModuleCodes
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** A brake unit that only knows the newer request, as expected on the ES 300h. */
class UdsModuleTest {
    private fun brakes(older: List<Int>?, newer: List<Long>?): ModuleCodes = runBlocking {
        val profile = VehicleProfiles.ES_300H_2019
        val car = MockObdTransport(profile).apply { car.brakeCodes = older; car.udsBrakeCodes = newer }
        val session = Elm327Session(car, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val report = FaultReader(session).read(profile, nowMs = 5, demo = true)
        assertContains(session.send("010D"), "7E8", message = "the engine still answers afterwards")
        session.close()
        report.modules.single { it.module == CarModule.BRAKES }
    }

    private fun decode(raw: String) = ModuleReader.decode(CarModule.BRAKES, "$raw\r\r>")

    @Test
    fun aUnitThatRefusesTheOlderRequestIsAskedWithTheNewer() {
        assertEquals(listOf("C1256", "C0200"), brakes(null, listOf(0x52561408, 0x42001101)).codes)
        assertEquals("No codes", brakes(null, emptyList()).summary)
        assertEquals("Did not answer", brakes(null, null).summary)
    }

    @Test
    fun anAnswerToTheOlderRequestIsEnough() {
        assertEquals("No codes", brakes(emptyList(), listOf(0x52561408)).summary)
    }

    @Test
    fun testsThatHaveNotRunAreNotCodes() {
        assertEquals(emptyList(), brakes(null, listOf(0x52561450)).codes)
        assertEquals(listOf("C0200"), brakes(null, listOf(0x52561450, 0x4200112F)).codes)
    }

    @Test
    fun onlyAnExactAnswerCounts() {
        assertEquals(emptyList(), decode("7B80359027F").codes)
        assertEquals(listOf("C1256"), decode("7B8075902 7F52561408".replace(" ", "")).codes)
        assertEquals("Did not answer", decode("7B8037F1911").summary)
        assertEquals("Did not answer", decode("7B8037F1978").summary)
        assertEquals("No codes", decode("7B803590208").summary, "confirmed codes only")
        // No usable status bits, another sub-function, no status byte, half a code, an empty code, a reply cut short.
        for (odd in listOf("7B803590200", "7B803590272", "7B80359037F", "7B8025902", "7B80559027F5256", "7B80759027F00000008", "7B8100B59027F525614")) {
            assertEquals("Unclear answer", decode(odd).summary, odd)
        }
    }
}
