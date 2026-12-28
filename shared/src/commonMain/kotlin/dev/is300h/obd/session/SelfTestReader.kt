package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.selftest.Mode06Decoder
import dev.is300h.obd.selftest.MonitorNames
import dev.is300h.obd.selftest.MonitorResult
import dev.is300h.obd.selftest.SelfTestReport
import dev.is300h.obd.vehicle.VehicleProfile

/**
 * Reads the results of the car's self-tests with Mode 06. Reads only, and it starts no test.
 * It lets go of the adapter between the questions, so the live readings go on.
 */
class SelfTestReader(private val session: Elm327Session) {
    suspend fun read(profile: VehicleProfile, nowMs: Long, demo: Boolean): SelfTestReport {
        val monitors = supported()
        val results = mutableListOf<MonitorResult>()
        val unread = mutableListOf<String>()
        for (monitor in monitors.sorted()) {
            val found = Mode06Decoder.results(monitor, ask(monitor))
            if (found.isEmpty()) unread += MonitorNames.of(monitor) else results += found
        }
        return SelfTestReport(nowMs, profile.displayName, results, answered = monitors.isNotEmpty(), unread = unread, demo = demo)
    }

    /** Each list also says whether the next one exists, so the car is not asked for more than it has. */
    private suspend fun supported(): Set<Int> {
        val found = mutableSetOf<Int>()
        for (list in Mode06Decoder.LISTS) {
            if (list != 0 && list !in found) break
            found += Mode06Decoder.supported(list, ask(list))
        }
        return found.filter { it % 0x20 != 0 }.toSet()
    }

    private suspend fun ask(monitor: Int): String = session.withBus {
        session.restoreFunctional()
        session.send("06${Fmt.hexByte(monitor)}").takeUnless { ElmText.isNoData(it) || it.contains("TIMEOUT") }.orEmpty()
    }
}
