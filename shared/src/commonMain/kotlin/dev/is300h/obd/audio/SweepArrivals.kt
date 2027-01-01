package dev.is300h.obd.audio

/** When each sweep of a series reached the microphone, in frames of the recording. Null for one that was not heard. */
internal class SweepArrivals private constructor(val turns: List<Double?>) {
    companion object {
        /** A click this many times above the usual level is a sweep, not noise. */
        private const val CLEAR = 12.0

        /** The direct sound can be softer than the reflection that follows it. */
        private const val FIRST_SOUND = 0.4
        private const val BEFORE_PEAK = 240

        /**
         * Looks for [count] clicks that are [spacing] apart, up to [maxDelay] frames late. Looking for all of them at
         * once also works when one side is silent.
         */
        fun find(loudness: DoubleArray, lead: Int, spacing: Int, count: Int, maxDelay: Int): SweepArrivals? {
            val sums = DoubleArray(maxDelay) { d -> (0 until count).sumOf { loudness.getOrElse(lead + it * spacing + d) { 0.0 } } }
            val delay = sums.indices.maxBy { sums[it] }
            if (sums[delay] <= CLEAR * median(sums)) return null
            return SweepArrivals(
                (0 until count).map { turn ->
                    val around = lead + turn * spacing + delay
                    arrival(loudness, around, quiet = median(loudness.copyOfRange(around + 24_000, around + 34_000)))
                },
            )
        }

        private fun arrival(loudness: DoubleArray, around: Int, quiet: Double): Double? {
            val near = (around - 960).coerceAtLeast(1)..(around + 960)
            val peak = near.maxBy { loudness[it] }
            if (loudness[peak] <= CLEAR * quiet) return null
            val level = FIRST_SOUND * loudness[peak]
            val first = ((peak - BEFORE_PEAK).coerceAtLeast(1)..peak).first { loudness[it] >= level }
            val before = loudness[first - 1]
            return if (loudness[first] <= before) first.toDouble() else first - (loudness[first] - level) / (loudness[first] - before)
        }

        private fun median(values: DoubleArray): Double = values.sortedArray()[values.size / 2]
    }
}
