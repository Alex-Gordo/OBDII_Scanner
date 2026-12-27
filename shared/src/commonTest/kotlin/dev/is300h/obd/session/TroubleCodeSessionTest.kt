package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

private val FOUR_CODES = listOf(0x0A80, 0x0420, 0x0301, 0x0171)

class TroubleCodeSessionTest {
    @Test
    fun codesSurviveAHybridQuery() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        HybridPoller(session, VehicleProfiles.IS_300H_2019).poll(includePowertrain = false)
        val read = DiagnosticPoller(session).readDtcs(VehicleProfiles.IS_300H_2019)
        assertEquals(listOf("P0A80", "P0420", "P0301", "P0171"), read.stored.map { it.code })
        assertTrue(read.incomplete.isEmpty())
        session.close()
    }

    @Test
    fun wrongFlowControlCutsTheReplyAndIsReported() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.selectEcu("7E2", "7EA")
        val read = DtcDecoder.decodeFromRaw(session.send("03"), DtcDecoder.Kind.STORED, "test")
        assertEquals(2, read.codes.size)
        assertFalse(read.complete)
        session.close()
    }

    @Test
    fun incompleteReadKeepsEarlierCodesOfThatKind() {
        val stored = DtcDecoder.Dtc("P0171", DtcDecoder.Kind.STORED, "test")
        val pending = DtcDecoder.Dtc("P0420", DtcDecoder.Kind.PENDING, "test")
        val cut = DtcBundle(emptyList(), emptyList(), emptyList(), emptyList(), setOf(DtcDecoder.Kind.STORED))
        assertEquals(listOf(stored), cut.knownCodes(listOf(stored, pending)))
    }

    @Test
    fun rawCanModeWouldClearCodesAndTheFilterStopsIt() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.send("ATCAF0")
        session.send("0104")
        assertEquals(FOUR_CODES, transport.storedCodes)

        // Without the filter the same two commands clear the codes.
        session.send("ATCAF0", allowUnsafe = true)
        session.send("0104")
        assertTrue(transport.storedCodes.isEmpty())
        session.close()
    }

    @Test
    fun aCarThatCannotBeReachedIsNotReportedAsNoCodes() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.GENERIC, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        transport.unreachableCar = true
        val read = DiagnosticPoller(session).readDtcs(VehicleProfiles.GENERIC)
        assertEquals(
            setOf(DtcDecoder.Kind.STORED, DtcDecoder.Kind.PENDING, DtcDecoder.Kind.PERMANENT),
            read.incomplete,
        )
        session.close()
    }
}
