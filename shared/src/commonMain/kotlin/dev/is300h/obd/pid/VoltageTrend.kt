package dev.is300h.obd.pid

import dev.is300h.obd.elm.Fmt

data class VoltageSample(val timestampMs: Long, val volts: Double)

data class VoltageTrendSnapshot(
    val samples: List<VoltageSample>,
    val latestV: Double?,
    val minV: Double?,
    val maxV: Double?,
    val sagV: Double?,
) {
    fun summary(): String {
        if (latestV == null) return "No 0142 voltage yet."
        return "Now ${Fmt.fixed(latestV, 2)} V · min ${Fmt.fixed(minV ?: latestV, 2)} · max ${Fmt.fixed(maxV ?: latestV, 2)}"
    }

    companion object {
        const val NOTE =
            "Mode 01 PID 0142 control-module voltage. On the IS 300h this is a 12 V system reading, not the high-voltage pack. " +
                "It matters if a Stage 2 amp is added: the car has no alternator, and a DC-DC converter feeds the aux battery. " +
                "Watch for sag under bass load. Never touch the hybrid high-voltage system."
    }
}

/** Rolling 0142 trend. Shared so the dashboard card stays platform-free. */
class VoltageTrend(private val capacity: Int = 60) {
    private val samples = ArrayDeque<VoltageSample>()

    fun add(timestampMs: Long, volts: Double?) {
        if (volts == null) return
        samples.addLast(VoltageSample(timestampMs, volts))
        while (samples.size > capacity) samples.removeFirst()
    }

    fun snapshot(): VoltageTrendSnapshot {
        val list = samples.toList()
        val latest = list.lastOrNull()?.volts
        val min = list.minOfOrNull { it.volts }
        val max = list.maxOfOrNull { it.volts }
        val sag = if (min != null && max != null) max - min else null
        return VoltageTrendSnapshot(list, latest, min, max, sag)
    }

    fun clear() = samples.clear()
}
