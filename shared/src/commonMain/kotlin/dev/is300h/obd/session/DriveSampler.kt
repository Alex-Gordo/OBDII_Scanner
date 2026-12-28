package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/**
 * Speed and accelerator pedal only, so the engine sound can follow the car
 * between the slower readings. Both are read-only Mode 01 requests.
 */
class DriveSampler(private val session: Elm327Session) {
    private var pedalMisses = 0

    suspend fun poll(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample =
        session.withBus { sampleLocked(previous) }

    /** For a caller that already holds the bus with functional addressing. */
    internal suspend fun sampleLocked(
        previous: Mode01Decoder.LiveSample,
        onSpeedRead: () -> Unit = {},
    ): Mode01Decoder.LiveSample {
        val sample = Mode01Decoder.apply(previous, SPEED, request(SPEED)?.let { decode(SPEED, it) })
        onSpeedRead()
        if (pedalMisses >= MAX_PEDAL_MISSES) return sample
        val reply = request(Mode01Decoder.PEDAL_PID)
        val pedal = reply?.let { decode(Mode01Decoder.PEDAL_PID, it) }
        when {
            pedal != null -> pedalMisses = 0
            // Only a car that is answering can show that it has no pedal reading.
            reply != null && sample.speedKmh != null -> pedalMisses++
        }
        return sample.copy(acceleratorPedalPct = pedal)
    }

    /** The full reply, or null when the adapter or the bus stalled. */
    private suspend fun request(pid: Int): String? {
        val raw = try {
            session.send("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return null
        }
        return raw.takeIf(::isCompleteReply)
    }

    private fun decode(pid: Int, raw: String): Double? =
        if (ElmText.isNoData(raw)) null else Mode01Decoder.decodeFromRaw(pid, raw)

    internal companion object {
        private const val SPEED = 0x0D

        /** After this many refusals in a row the car is taken not to report the pedal. */
        private const val MAX_PEDAL_MISSES = 3

        /** Without the prompt the session timed out, and UNABLE TO CONNECT means the bus is down. */
        fun isCompleteReply(raw: String): Boolean =
            raw.contains('>') && !raw.uppercase().contains("UNABLE TO CONNECT")
    }
}
