package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.faults.CarModule
import dev.is300h.obd.faults.ModuleCodes
import dev.is300h.obd.pid.DtcDecoder

/**
 * Asks the brake and airbag control units for their codes with Toyota Mode 13, a read.
 * Newer cars may only know UDS 19, which the safety filter blocks. They count as "did not answer".
 */
internal class ModuleReader(private val session: Elm327Session) {
    suspend fun read(): List<ModuleCodes> = CarModule.entries.map { module ->
        val raw = session.withBus {
            try {
                session.selectEcu(module.requestId, module.replyId)
                session.send("13", timeoutMs = 5_000)
            } finally {
                session.restoreFunctional()
            }
        }
        decode(module, raw)
    }

    companion object {
        private const val POSITIVE = 0x53

        /** Strict, because nobody has seen this reply on these cars: a number of codes, then exactly that many. */
        fun decode(module: CarModule, raw: String): ModuleCodes {
            val answer = IsoTpAssembler.assemble(raw)
                .firstOrNull { it.canId == module.replyId && it.payload.isNotEmpty() && Hex.u8(it.payload[0]) == POSITIVE }
                ?: return ModuleCodes(module, codes = null)
            val data = answer.payload.drop(1).map(Hex::u8)
            val codes = data.drop(1).chunked(2).mapNotNull { if (it.size == 2) DtcDecoder.decodePair(it[0], it[1]) else null }
            val fits = answer.complete && data.isNotEmpty() && data.size == 1 + 2 * data[0] && codes.size == data[0]
            if (!fits) return ModuleCodes(module, codes = null, unclear = Hex.toHex(answer.payload, spaced = true))
            return ModuleCodes(module, codes.distinct())
        }
    }
}
