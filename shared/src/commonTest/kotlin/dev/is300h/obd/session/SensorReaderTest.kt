package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class SensorReaderTest {
    private val car = MockObdTransport(VehicleProfiles.IS_300H_2019)
    private val sent = mutableListOf<String>()
    private val watched = object : ObdTransport by car {
        override suspend fun write(data: ByteArray) {
            val command = data.decodeToString().trim()
            if (!command.startsWith("AT")) sent += command
            car.write(data)
        }
    }

    private fun run(rounds: Int): SensorScan = runBlocking {
        val session = Elm327Session(watched, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        sent.clear()
        val reader = SensorReader(session)
        var scan = SensorScan()
        repeat(rounds) { scan = reader.read(scan) }
        session.close()
        scan
    }

    @Test
    fun itAsksForTheListFirstAndThenOnlyForWhatTheCarHas() {
        val scan = run(rounds = 5)
        assertEquals(listOf("0100", "0120", "0140", "0160", "0180"), sent.take(5))
        val offered = StandardSensors.offered(scan.supported).map { it.pid }.toSet()
        assertEquals(offered, scan.values.keys)
        assertTrue(scan.values.values.none { it == null }, "${scan.values}")
        assertEquals(24.0, scan.values[0x46])
        assertEquals(mapOf(0x1C to "06"), scan.raw)
        assertEquals(1, sent.count { it == "011C" }, "a reading that cannot be decoded is read once")
        assertTrue("0161" !in sent, "the demo car does not offer it")
    }

    @Test
    fun aSensorThatStopsAnsweringLosesItsValue() {
        car.silentPids = setOf(0x46)
        val scan = run(rounds = 5)
        assertTrue(0x46 in scan.values && scan.values[0x46] == null)
    }

    @Test
    fun aCarWithoutAListIsNotAskedForever() {
        car.unreachableCar = true
        assertTrue(!run(rounds = 2).asked)
        val scan = run(rounds = 6)
        assertTrue(scan.asked && scan.supported.isEmpty())
        assertEquals(List(3) { "0100" }, sent)
    }

    @Test
    fun aStalledAdapterEndsTheRoundAtOnce() = runTest {
        val (transport, session) = connectTimed()
        val reader = SensorReader(session)
        var scan = SensorScan()
        repeat(2) { scan = reader.read(scan) }
        transport.sent.clear()
        transport.silent = true
        scan = reader.read(scan)
        assertEquals(1, transport.sent.count { it.second.startsWith("01") }, "${transport.sent}")
        assertEquals(1, scan.values.values.count { it == null })
        assertTrue(reader.stalled, "so that nothing else is asked in this round")
        transport.silent = false
        assertTrue(reader.read(scan).values.size > scan.values.size, "the next round goes on")
        assertTrue(!reader.stalled)
    }
}
