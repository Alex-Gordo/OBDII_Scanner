package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.GroupedReply
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/**
 * Reads Mode 01 values, up to six with one request. Every request costs a Bluetooth round trip, so this is
 * much faster than one at a time. A car or an adapter that does not go along gets single requests again.
 *
 * One reader belongs to one connection, because it learns what this car answers. The caller holds the bus.
 */
class StandardReader(private val session: Elm327Session, private val grouping: Boolean = true) {
    /** Refused groups in a row, although the car answered single requests. */
    private var refusals = 0

    /** Readings that the car leaves out of a group, and how often it then gave them alone. */
    private val leftOut = mutableMapOf<Int, Int>()

    /** Readings that the car does not have, so asking again alone is a waste. */
    private val absent = mutableSetOf<Int>()

    /** True while groups are worth a try. */
    val groups: Boolean get() = grouping && refusals < MAX_REFUSALS

    /** True once this car has answered several readings together. */
    var faster = false
        private set

    /** The last request got no finished reply. */
    var stalled = false
        private set

    /** Reads [pids] and hands each value to [onValue] as it arrives. Null stands for no answer. */
    suspend fun read(pids: List<Int>, onValue: (pid: Int, value: Double?) -> Unit) {
        val (alone, together) = pids.partition { !groups || (leftOut[it] ?: 0) >= MAX_REFUSALS }
        for (group in together.chunked(GroupedReply.MOST)) {
            if (group.size == 1 || !groups) group.forEach { onValue(it, single(it)) } else readGroup(group, onValue)
        }
        alone.forEach { onValue(it, single(it)) }
    }

    private suspend fun readGroup(pids: List<Int>, onValue: (Int, Double?) -> Unit) {
        val raw = send(pids)
        if (stalled || raw == null) return pids.forEach { onValue(it, null) }
        val reply = GroupedReply.split(pids, raw)
        if (reply.byPid.size > 1) {
            faster = true
            refusals = 0
        }
        reply.byPid.forEach { (pid, value) -> onValue(pid, value) }
        if (reply.byPid.isEmpty()) readRefused(pids, onValue) else readLeftOut(pids - reply.byPid.keys, reply.whole, onValue)
    }

    /** Nothing came back. If the first reading does not come alone either, the car is silent, and that says nothing about groups. */
    private suspend fun readRefused(pids: List<Int>, onValue: (Int, Double?) -> Unit) {
        val first = single(pids.first())
        onValue(pids.first(), first)
        if (first != null) refusals++
        for (pid in pids.drop(1)) onValue(pid, if (first == null || stalled) null else single(pid))
    }

    /** Asks for the rest alone, but only once for what the car does not have. */
    private suspend fun readLeftOut(pids: List<Int>, whole: Boolean, onValue: (Int, Double?) -> Unit) {
        for (pid in pids) {
            // After a stall every further question could cost a whole timeout.
            val value = if (stalled || (whole && pid in absent)) null else single(pid)
            onValue(pid, value)
            if (!whole || stalled) continue
            if (value != null) leftOut[pid] = (leftOut[pid] ?: 0) + 1 else absent += pid
        }
    }

    private suspend fun single(pid: Int): Double? {
        val raw = send(listOf(pid)) ?: return null
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) return null
        return Mode01Decoder.decodeFromRaw(pid, raw)
    }

    /** Null when the request could not be sent. */
    private suspend fun send(pids: List<Int>): String? {
        stalled = true
        val raw = try {
            session.send("01" + pids.joinToString("", transform = Fmt::hexByte))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return null
        }
        stalled = !raw.contains('>')
        return raw
    }

    private companion object {
        const val MAX_REFUSALS = 2
    }
}
