package dev.is300h.obd.audio

object DemoMeasurement {
    /**
     * Synthetic cabin: bass bump, treble dip, slight left-heavy balance.
     * Used when the phone has no car audio path.
     */
    fun bands(target: TargetCurveKind): List<RtaBand> {
        val curve = TargetCurve.bands(target)
        return curve.map { band ->
            val bassBump = if (band.centerHz in 50.0..125.0) 3.2 else 0.0
            val trebleDip = if (band.centerHz >= 8000.0) -2.4 else 0.0
            val mid = if (band.centerHz in 800.0..1250.0) 0.6 else 0.0
            band.copy(db = band.db + bassBump + trebleDip + mid)
        }
    }

    /** What the speaker check would say about this cabin. */
    fun findings(target: TargetCurveKind): SpeakerFindings = SpeakerFindings(
        positions = 3, bands = bands(target), hiddenHz = emptyList(), leftDb = -18.0, rightDb = -20.2, rightLaterMs = 1.4,
        widestGap = RtaBand(3150.0, -5.0), lowestHz = 50.0, bassTogether = 0.8, bassDistortion = 0.03, midDistortion = 0.006, aboveNoiseDb = 40.0,
    )

    fun measurement(profileId: String, target: TargetCurveKind, nowMs: Long, label: String = "demo"): AudioMeasurement {
        val bands = bands(target)
        val tone = HeadUnitAdvisor.tone(bands, TargetCurve.bands(target))
        val balance = HeadUnitAdvisor.balance(leftDb = -18.0, rightDb = -20.2, frontDb = -19.0, rearDb = -21.0)
        return AudioMeasurement(label, nowMs, profileId, target, bands, tone, balance, demo = true, calibrated = false)
    }
}
