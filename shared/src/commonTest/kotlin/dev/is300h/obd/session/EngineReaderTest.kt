package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class EngineReaderTest {
    private val es = VehicleProfiles.ES_300H_2019
    private val sent = mutableListOf<String>()

    /** [asked] can differ from the car, as when the wrong profile is chosen. */
    private fun run(car: VehicleProfile, asked: VehicleProfile, rounds: Int): SensorScan = runBlocking {
        val mock = MockObdTransport(car)
        val watched = object : ObdTransport by mock {
            override suspend fun write(data: ByteArray) {
                sent += data.decodeToString().trim()
                mock.write(data)
            }
        }
        val session = Elm327Session(watched, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        sent.clear()
        val reader = EngineReader(session)
        var scan = SensorScan()
        repeat(rounds) { scan = reader.read(asked.engineReads, scan) }
        session.close()
        scan
    }

    @Test
    fun aFewReadingsPerRoundUntilAllAreThere() {
        assertEquals(3, run(es, es, rounds = 1).engine.size)
        sent.clear()
        val scan = run(es, es, rounds = 4)
        assertEquals(es.engineReads.map { it.request }.toSet(), scan.engine.keys)
        assertEquals(listOf(250.0), scan.engine["221074"])
        assertEquals(listOf(10000.0, 10000.0, 410.0), scan.engine["221F6D"])
        assertEquals(12, sent.count { it.startsWith("22") }, "answered ones are read again")
        assertTrue(sent.lastIndexOf("ATSH7DF") > sent.indexOfLast { it.startsWith("22") }, "the address is put back: $sent")
    }

    @Test
    fun aCarWithoutThemIsAskedOnceAndThenLeftAlone() {
        val scan = run(VehicleProfiles.IS_300H_2019, es, rounds = 6)
        assertEquals(es.engineReads.size, sent.count { it.startsWith("22") })
        assertTrue(scan.engine.size == es.engineReads.size && scan.engine.values.all { it == null })
        sent.clear()
        run(VehicleProfiles.IS_300H_2019, VehicleProfiles.IS_300H_2019, rounds = 2)
        assertEquals(emptyList(), sent, "a profile without them sends nothing, not even an address")
    }

    @Test
    fun aStalledAdapterEndsTheRoundAtOnce() = runTest {
        val (transport, session) = connectTimed(es)
        transport.sent.clear()
        transport.silent = true
        val reader = EngineReader(session)
        val stuck = reader.read(es.engineReads, SensorScan())
        assertTrue(transport.sent.count { it.second.startsWith("22") } <= 1, "${transport.sent}")
        assertTrue(stuck.engine.isEmpty(), "the adapter was at fault, not the car")
        transport.silent = false
        var scan = stuck
        repeat(4) { scan = reader.read(es.engineReads, scan) }
        assertTrue(scan.engine.size == es.engineReads.size && scan.engine.values.all { it != null }, "${scan.engine}")
    }
}
