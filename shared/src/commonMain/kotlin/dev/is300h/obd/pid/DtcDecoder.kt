package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/**
 * SAE J1979 Mode 03 / 07 / 0A diagnostic trouble codes.
 *
 * Each DTC is two bytes:
 *   bits 15-14 → P/C/B/U, bits 13-12 → first digit, remaining 12 bits → hex digits.
 *
 * This app never sends Mode 04 / UDS 14. Codes are read-only.
 */
object DtcDecoder {
    enum class Kind { STORED, PENDING, PERMANENT, TOYOTA_ENHANCED }

    data class Dtc(
        val code: String,
        val kind: Kind,
        val source: String,
        val communitySourced: Boolean = false,
    )

    /**
     * Codes from one request. When [complete] is false the reply was cut short:
     * [codes] holds only what arrived, so it must not be shown as the full list.
     */
    data class Reading(val codes: List<Dtc>, val complete: Boolean)

    fun decodePair(a: Int, b: Int): String? {
        val raw = ((a and 0xFF) shl 8) or (b and 0xFF)
        if (raw == 0) return null
        val family = when ((raw shr 14) and 0x3) {
            0 -> 'P'
            1 -> 'C'
            2 -> 'B'
            else -> 'U'
        }
        val d1 = (raw shr 12) and 0x3
        val d2 = (raw shr 8) and 0xF
        val d3 = (raw shr 4) and 0xF
        val d4 = raw and 0xF
        return "$family$d1${d2.toString(16).uppercase()}${d3.toString(16).uppercase()}${d4.toString(16).uppercase()}"
    }

    /** [declaredSize] is the full length announced by the ECU, when the payload was cut short. */
    fun decodePayload(
        payload: ByteArray,
        kind: Kind,
        source: String,
        declaredSize: Int = payload.size,
    ): List<Dtc> {
        if (payload.isEmpty()) return emptyList()
        val sid = Hex.u8(payload[0])
        val expected = when (kind) {
            Kind.STORED -> 0x43
            Kind.PENDING -> 0x47
            Kind.PERMANENT -> 0x4A
            Kind.TOYOTA_ENHANCED -> sid
        }
        if (kind != Kind.TOYOTA_ENHANCED && sid != expected) return emptyList()
        var data = payload.copyOfRange(1, payload.size)
        // Some ECUs prefix a count byte. If the full length after the SID is odd, drop it.
        // Judge by the announced length: a cut reply can have either parity.
        if (data.isNotEmpty() && (declaredSize - 1) % 2 == 1) data = data.copyOfRange(1, data.size)
        val out = mutableListOf<Dtc>()
        var i = 0
        while (i + 1 < data.size) {
            val code = decodePair(Hex.u8(data[i]), Hex.u8(data[i + 1]))
            if (code != null) {
                out += Dtc(code, kind, source, communitySourced = kind == Kind.TOYOTA_ENHANCED)
            }
            i += 2
        }
        return out
    }

    fun decodeFromRaw(raw: String, kind: Kind, source: String, preferCanId: String? = "7E8"): Reading {
        val sid = when (kind) {
            Kind.STORED -> 0x43
            Kind.PENDING -> 0x47
            Kind.PERMANENT -> 0x4A
            Kind.TOYOTA_ENHANCED -> 0x53 // Toyota Mode 13 positive response, community
        }
        val messages = IsoTpAssembler.assemble(raw)
        val ordered = if (preferCanId != null) {
            messages.sortedBy { if (it.canId.equals(preferCanId, ignoreCase = true)) 0 else 1 }
        } else {
            messages
        }
        val codes = ordered.flatMap { msg ->
            // Without CAN IDs a lost line cannot be located, so later bytes may be misaligned.
            if (!msg.complete && msg.canId == null) {
                emptyList()
            } else if (msg.payload.isNotEmpty() && Hex.u8(msg.payload[0]) == sid) {
                decodePayload(msg.payload, kind, source + (msg.canId?.let { "/$it" } ?: ""), msg.declaredSize)
            } else {
                emptyList()
            }
        }.distinctBy { it.code + it.kind }
        return Reading(codes, complete = messages.all { it.complete } && !wasInterrupted(raw) && !IsoTpAssembler.leftPending(raw))
    }

    /** Adapter messages that mean some of the reply was dropped. */
    private fun wasInterrupted(raw: String): Boolean {
        val u = raw.uppercase()
        return u.contains("ERROR") || u.contains("BUFFER FULL") || u.contains("STOPPED")
    }
}
