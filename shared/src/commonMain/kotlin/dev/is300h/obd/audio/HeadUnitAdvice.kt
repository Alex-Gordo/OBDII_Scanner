package dev.is300h.obd.audio

data class ToneAdvice(
    val bass: Int,
    val mid: Int,
    val treble: Int,
    val bassErrorDb: Double,
    val midErrorDb: Double,
    val trebleErrorDb: Double,
) {
    fun summary(): String {
        fun step(name: String, value: Int): String = when {
            value > 0 -> "$name +$value"
            value < 0 -> "$name $value"
            else -> "$name 0"
        }
        return listOf(step("Bass", bass), step("Mid", mid), step("Treble", treble)).joinToString(", ")
    }
}

data class BalanceAdvice(
    val balance: Int,
    val fader: Int,
    val leftDb: Double?,
    val rightDb: Double?,
    val frontDb: Double?,
    val rearDb: Double?,
) {
    fun summary(): String {
        val bal = when {
            balance > 0 -> "Balance right $balance"
            balance < 0 -> "Balance left ${-balance}"
            else -> "Balance 0"
        }
        val fad = when {
            fader > 0 -> "Fader rear $fader"
            fader < 0 -> "Fader front ${-fader}"
            else -> "Fader 0"
        }
        return "$bal, $fad"
    }
}
