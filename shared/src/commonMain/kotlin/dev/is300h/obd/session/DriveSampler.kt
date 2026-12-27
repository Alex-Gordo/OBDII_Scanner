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
    internal suspend fun sampleLocked(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample {
        val sample = Mode01Decoder.apply(previous, SPEED, read(SPEED))
        if (pedalMisses >= MAX_PEDAL_MISSES) return sample
        val pedal = read(Mode01Decoder.PEDAL_PID)
        pedalMisses = if (pedal == null) pedalMisses + 1 else 0
        return sample.copy(acceleratorPedalPct = pedal)
    }

    private suspend fun read(pid: Int): Double? {
        val raw = try {
            session.send("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return null
        }
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) return null
        return Mode01Decoder.decodeFromRaw(pid, raw)
    }

    private companion object {
        const val SPEED = 0x0D
        /** After this many misses in a row the car is taken not to report the pedal. */
        const val MAX_PEDAL_MISSES = 3
    }
}
