package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.SupportList
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.sensors.StandardSensor
import dev.is300h.obd.sensors.StandardSensors
import kotlinx.coroutines.CancellationException

/**
 * Asks the car which Mode 01 readings it has, then reads the extra ones a few at a time,
 * so that the live readings are not held up. Reads only.
 */
class SensorReader(private val session: Elm327Session) {
    private var attempts = 0
    private var next = 0

    /** The last question got no finished reply. The round ends then, because each further one could cost a whole timeout. */
    var stalled = false
        private set

    /** One step: the list first, afterwards the next [count] sensors in turn. */
    suspend fun read(previous: SensorScan, count: Int = PER_CYCLE): SensorScan {
        stalled = false
        if (!previous.asked) return askForList(previous)
        val raw = previous.raw.toMutableMap()
        val values = previous.values.toMutableMap()
        val unread = StandardSensors.undecoded(previous.supported).filter { it !in raw }.take(count)
        for (pid in unread) {
            val reply = ask(pid).orEmpty()
            if (stalled) return previous.copy(raw = raw)
            raw[pid] = StandardSensor.dataBytes(pid, reply)?.joinToString(" ", transform = Fmt::hexByte).orEmpty()
        }
        val sensors = StandardSensors.offered(previous.supported)
        repeat(minOf(count - unread.size, sensors.size)) {
            if (stalled) return@repeat
            val sensor = sensors[next++ % sensors.size]
            values[sensor.pid] = ask(sensor.pid)?.let(sensor::decode)
        }
        return previous.copy(values = values, raw = raw)
    }

    /** Each list also says whether the next one exists. A list without an answer is asked for again, a few times. */
    private suspend fun askForList(previous: SensorScan): SensorScan {
        attempts++
        val found = mutableSetOf<Int>()
        var complete = true
        for (list in SupportList.ALL) {
            if (stalled || (list != 0 && list !in found)) break
            val named = SupportList.named(REPLY, list, ask(list).orEmpty())
            if (named.isEmpty()) complete = false
            found += named
        }
        val done = complete || attempts >= MAX_ATTEMPTS
        if (done) attempts = 0
        return previous.copy(supported = previous.supported + found, asked = done)
    }

    /** Null without an answer. One failed reading must not end the round. */
    private suspend fun ask(pid: Int): String? = try {
        session.withBus {
            stalled = true
            session.restoreFunctional()
            val raw = session.send("01${Fmt.hexByte(pid)}")
            stalled = !raw.contains('>')
            raw.takeUnless { ElmText.isNoData(it) || it.contains("TIMEOUT") }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        null
    }

    private companion object {
        const val PER_CYCLE = 8
        const val MAX_ATTEMPTS = 3
        const val REPLY = 0x41
    }
}
