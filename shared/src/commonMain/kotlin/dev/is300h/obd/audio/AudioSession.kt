package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt

data class AudioMeasurement(
    val label: String,
    val timestampMs: Long,
    val profileId: String,
    val target: TargetCurveKind,
    val bands: List<RtaBand>,
    val tone: ToneAdvice,
    val balance: BalanceAdvice?,
    val demo: Boolean,
    val calibrated: Boolean,
    val id: String = sessionId(timestampMs, label),
) {
    fun withLabel(newLabel: String): AudioMeasurement {
        val clean = newLabel.trim().ifBlank { "session" }.replace(',', ';')
        return copy(label = clean, id = sessionId(timestampMs, clean))
    }

    /** The same recording judged against another target sound. */
    fun withTarget(kind: TargetCurveKind): AudioMeasurement =
        copy(target = kind, tone = HeadUnitAdvisor.tone(bands, TargetCurve.bands(kind)))

    companion object {
        fun sessionId(timestampMs: Long, label: String): String =
            "$timestampMs-${label.trim().ifBlank { "session" }.replace(',', ';')}"
    }
}

object AudioSessionCodec {
    fun encode(m: AudioMeasurement): String = listOf(
        m.label.replace(',', ';'),
        m.timestampMs.toString(),
        m.profileId,
        m.target.name,
        m.bands.joinToString(";") { "${Fmt.fixed(it.centerHz, 1)}:${Fmt.fixed(it.db, 2)}" },
        m.tone.bass.toString(),
        m.tone.mid.toString(),
        m.tone.treble.toString(),
        m.balance?.balance?.toString() ?: "",
        m.balance?.fader?.toString() ?: "",
        if (m.demo) "1" else "0",
        if (m.calibrated) "1" else "0",
        m.id.replace(',', ';'),
    ).joinToString(",")

    fun decode(line: String): AudioMeasurement? {
        val p = line.split(',')
        if (p.size < 12) return null
        val bands = p[4].split(';').mapNotNull { cell ->
            val bits = cell.split(':')
            if (bits.size != 2) null
            else {
                val hz = bits[0].toDoubleOrNull() ?: return@mapNotNull null
                val db = bits[1].toDoubleOrNull() ?: return@mapNotNull null
                RtaBand(hz, db)
            }
        }
        val target = runCatching { TargetCurveKind.valueOf(p[3]) }.getOrDefault(TargetCurveKind.CAR_HOUSE)
        val tone = HeadUnitAdvisor.tone(bands, TargetCurve.bands(target))
        val balance = if (p[8].isNotBlank() || p[9].isNotBlank()) {
            BalanceAdvice(p[8].toIntOrNull() ?: 0, p[9].toIntOrNull() ?: 0, null, null, null, null)
        } else {
            null
        }
        val timestamp = p[1].toLongOrNull() ?: return null
        val label = p[0]
        val id = p.getOrNull(12)?.takeIf { it.isNotBlank() } ?: AudioMeasurement.sessionId(timestamp, label)
        return AudioMeasurement(
            label = label,
            timestampMs = timestamp,
            profileId = p[2],
            target = target,
            bands = bands,
            tone = tone,
            balance = balance,
            demo = p[10] == "1",
            calibrated = p[11] == "1",
            id = id,
        )
    }

    fun header(): String =
        "label,timestamp_ms,profile,target,bands,bass,mid,treble,balance,fader,demo,calibrated,id"
}
