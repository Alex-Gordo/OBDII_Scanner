package dev.is300h.obd.pid

/** One decoded hybrid-battery reading. Missing fields stay null; the UI shows "no response". */
data class HybridSnapshot(
    val blockVolts: List<Double> = emptyList(),
    val blockLabel: String = "block",
    val minBlockV: Double? = null,
    val maxBlockV: Double? = null,
    /** Pair / similar-block delta used for health, alerts, and the voltage-diff lamp. */
    val deltaBlockV: Double? = null,
    /** Raw max−min of every parsed block. Large on mixed 16/32 V ES sense blocks. */
    val rawDeltaBlockV: Double? = null,
    val mixedBlockWidths: Boolean = false,
    val auxBatteryV: Double? = null,
    val packVoltageV: Double? = null,
    val socPercent: Double? = null,
    val socSource: String? = null,
    val temperaturesC: List<NamedTemp> = emptyList(),
    val packCurrentA: Double? = null,
    val packPowerKw: Double? = null,
    val chargeLimitKw: Double? = null,
    val dischargeLimitKw: Double? = null,
    val socMinPercent: Double? = null,
    val socMaxPercent: Double? = null,
    val mg1Rpm: Double? = null,
    val mg2Rpm: Double? = null,
    val mg1TorqueNm: Double? = null,
    val mg2TorqueNm: Double? = null,
    val mg1TempC: Double? = null,
    val mg2TempC: Double? = null,
    val inverterMg1TempC: Double? = null,
    val inverterMg2TempC: Double? = null,
    val inverterCoolantC: Double? = null,
    val blockResistancesOhm: List<Double> = emptyList(),
    val coolingFanMode: Int? = null,
    val pidStatus: Map<String, String> = emptyMap(),
    val notes: List<String> = emptyList(),
    val raw: Map<String, String> = emptyMap(),
) {
    /**
     * First successful reading wins for measured values so a later Mode 22
     * fallback cannot replace a good Mode 21 block list (for example Li-ion
     * cells overwriting NiMH sense blocks).
     */
    fun merge(extra: HybridSnapshot): HybridSnapshot {
        val blocks = if (blockVolts.isNotEmpty()) blockVolts else extra.blockVolts
        val label = if (blockVolts.isNotEmpty()) blockLabel else extra.blockLabel
        val temps = if (temperaturesC.isNotEmpty()) temperaturesC else extra.temperaturesC
        val resistances = if (blockResistancesOhm.isNotEmpty()) blockResistancesOhm else extra.blockResistancesOhm
        val voltage = packVoltageV ?: extra.packVoltageV
        val current = packCurrentA ?: extra.packCurrentA
        val power = packPowerKw ?: extra.packPowerKw ?: packPowerKw(voltage, current)
        return copy(
            blockVolts = blocks,
            blockLabel = label,
            minBlockV = minBlockV ?: extra.minBlockV,
            maxBlockV = maxBlockV ?: extra.maxBlockV,
            deltaBlockV = deltaBlockV ?: extra.deltaBlockV,
            rawDeltaBlockV = rawDeltaBlockV ?: extra.rawDeltaBlockV,
            mixedBlockWidths = mixedBlockWidths || extra.mixedBlockWidths,
            auxBatteryV = auxBatteryV ?: extra.auxBatteryV,
            packVoltageV = voltage,
            socPercent = socPercent ?: extra.socPercent,
            socSource = socSource ?: extra.socSource,
            temperaturesC = temps,
            packCurrentA = current,
            packPowerKw = power,
            chargeLimitKw = chargeLimitKw ?: extra.chargeLimitKw,
            dischargeLimitKw = dischargeLimitKw ?: extra.dischargeLimitKw,
            socMinPercent = socMinPercent ?: extra.socMinPercent,
            socMaxPercent = socMaxPercent ?: extra.socMaxPercent,
            mg1Rpm = mg1Rpm ?: extra.mg1Rpm,
            mg2Rpm = mg2Rpm ?: extra.mg2Rpm,
            mg1TorqueNm = mg1TorqueNm ?: extra.mg1TorqueNm,
            mg2TorqueNm = mg2TorqueNm ?: extra.mg2TorqueNm,
            mg1TempC = mg1TempC ?: extra.mg1TempC,
            mg2TempC = mg2TempC ?: extra.mg2TempC,
            inverterMg1TempC = inverterMg1TempC ?: extra.inverterMg1TempC,
            inverterMg2TempC = inverterMg2TempC ?: extra.inverterMg2TempC,
            inverterCoolantC = inverterCoolantC ?: extra.inverterCoolantC,
            blockResistancesOhm = resistances,
            coolingFanMode = coolingFanMode ?: extra.coolingFanMode,
            pidStatus = pidStatus + extra.pidStatus,
            notes = (notes + extra.notes).distinct(),
            raw = raw + extra.raw,
        )
    }

    companion object {
        fun packPowerKw(voltageV: Double?, currentA: Double?): Double? {
            if (voltageV == null || currentA == null) return null
            return voltageV * currentA / 1000.0
        }
    }
}

data class NamedTemp(val name: String, val celsius: Double)
