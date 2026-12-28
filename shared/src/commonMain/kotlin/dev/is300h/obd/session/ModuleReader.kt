package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.elm.IsoTpAssembler.AssembledMessage
import dev.is300h.obd.faults.CarModule
import dev.is300h.obd.faults.ModuleCodes
import dev.is300h.obd.pid.DtcDecoder

/**
 * Asks the brake and airbag control units for their codes. Both requests are reads: Toyota
 * Mode 13 first, then UDS 19 02 for newer units that gave no answer to it.
 */
internal class ModuleReader(private val session: Elm327Session) {
    suspend fun read(): List<ModuleCodes> = CarModule.entries.map { module ->
        session.withBus {
            try {
                session.selectEcu(module.requestId, module.replyId)
                val older = decode(module, session.send(TOYOTA, timeoutMs = 5_000))
                if (older.answered) older else decode(module, session.send(UDS, timeoutMs = 5_000))
            } finally {
                session.restoreFunctional()
            }
        }
    }

    companion object {
        private const val TOYOTA = "13"
        private const val UDS = "19020D"

        /** Failing now, pending, or confirmed: the codes that [UDS] asks for. */
        private const val ACTIVE = 0x0D

        /** Strict, because nobody has seen these replies on these cars. Anything odd is unclear, not "no codes". */
        fun decode(module: CarModule, raw: String): ModuleCodes {
            val answer = IsoTpAssembler.assemble(raw).firstOrNull {
                it.canId == module.replyId && it.payload.isNotEmpty() && Hex.u8(it.payload[0]) in setOf(0x53, 0x59)
            } ?: return ModuleCodes(module, codes = null)
            val codes = if (Hex.u8(answer.payload[0]) == 0x53) toyotaCodes(answer) else udsCodes(answer)
            if (codes == null) return ModuleCodes(module, codes = null, unclear = Hex.toHex(answer.payload, spaced = true))
            return ModuleCodes(module, codes.distinct())
        }

        /** The number of codes, then exactly that many of two bytes each. */
        private fun toyotaCodes(answer: AssembledMessage): List<String>? {
            val data = answer.payload.drop(1).map(Hex::u8)
            if (!answer.complete || data.isEmpty() || data.size != 1 + 2 * data[0]) return null
            return data.drop(1).chunked(2).map { (a, b) -> DtcDecoder.decodePair(a, b) ?: return null }
        }

        /** 02 and the status bits this unit knows, then four bytes per code: the code, its failure type, its status. */
        private fun udsCodes(answer: AssembledMessage): List<String>? {
            val data = answer.payload.drop(1).map(Hex::u8)
            if (!answer.complete || data.size < 2 || data[0] != 0x02 || (data.size - 2) % 4 != 0) return null
            // A unit that tracks none of the requested states cannot say that there are no codes.
            if (data[1] and ACTIVE == 0) return null
            return data.drop(2).chunked(4).mapNotNull { (a, b, _, status) ->
                val code = DtcDecoder.decodePair(a, b) ?: return null
                // A unit that ignores the filter also lists tests that merely have not run yet.
                code.takeIf { status and ACTIVE != 0 }
            }
        }
    }
}
