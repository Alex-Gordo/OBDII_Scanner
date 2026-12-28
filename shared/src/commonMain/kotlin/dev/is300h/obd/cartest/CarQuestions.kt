package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.SupportList
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.vehicle.ES_300H_ENGINE_READS

/** The questions of "Test my car". Reads only. */
internal object CarQuestions {
    private const val RPM_PID = 0x0C
    private const val SPEED_PID = 0x0D
    val RPM = standard(RPM_PID)
    val SPEED = standard(SPEED_PID)

    /** Both hybrids get the same questions, also the engine ones that are only known from an ES 300h. */
    val HYBRID: List<CarProbe> = HYBRID_PROBES + ES_300H_ENGINE_READS.map { read ->
        CarProbe(CarUnit.ENGINE, read.request, read.values.first().name + if (read.values.size > 1) ", and more" else "")
    }

    /** Standard readings that a hybrid value can be checked against. They are read again and again while driving. */
    private val COMPARE = listOf(0x04, 0x05, 0x0F, 0x10, 0x11, 0x42, 0x46, 0x49, 0x5B, 0x5C, 0x5E, 0x62, 0x9A).map { standard(it).request }

    fun standard(pid: Int): CarProbe = CarProbe(CarUnit.STANDARD, "01${Fmt.hexByte(pid)}", name(pid))

    /** Everything the car says it has, apart from the lists themselves and the two readings of every turn. */
    fun standardOf(supported: Set<Int>): List<CarProbe> =
        supported.sorted().filter { !SupportList.isList(it) && it != RPM_PID && it != SPEED_PID }.map(::standard)

    fun worthRepeating(probe: CarProbe): Boolean = probe.unit != CarUnit.STANDARD || probe.request in COMPARE

    private fun name(pid: Int): String = when (pid) {
        0x01 -> "Engine light and self-tests"
        0x04 -> "Engine load"
        0x05 -> "Coolant"
        RPM_PID -> "Engine speed"
        SPEED_PID -> "Speed"
        0x0F -> "Intake air"
        0x10 -> "Air flow"
        0x11 -> "Throttle"
        0x2F -> "Fuel level"
        0x31 -> "Driven since codes were cleared"
        0x42 -> "12 V system"
        0x5E -> "Fuel rate"
        0x9A -> "Hybrid system voltage and current"
        else -> StandardSensors.ALL.firstOrNull { it.pid == pid }?.name
            ?: if (SupportList.isList(pid)) "List of readings" else "Reading without a name yet"
    }
}
