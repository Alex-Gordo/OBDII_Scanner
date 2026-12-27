package dev.is300h.obd.cluster

/** Light behind the needle: how far it lags, how hot it looks, and how much the bezel glows. */
object LfaLight {
    const val TRAIL_SEC = 0.32f

    /**
     * Rpm the light trail still reaches. It lags the needle by about a third of a second,
     * so the gap between the two is the length of the electric streak. A shorter [tauSec] keeps
     * the light from flowing down behind a needle that has already dropped a gear.
     */
    fun trailFollow(trail: Float, needle: Float, dtSec: Float, tauSec: Float = TRAIL_SEC): Float {
        val dt = dtSec.coerceIn(0f, 0.05f)
        return trail + (needle - trail) * (1f - kotlin.math.exp(-dt / tauSec))
    }

    /** 0 = calm blue, 1 = amber, 2 = red. Sport heats up earlier. */
    fun trailHeat(rpm: Float, sport: Boolean): Float {
        val amberAt = if (sport) 2_600f else 4_700f
        val blueUntil = if (sport) 1_200f else 3_300f
        val redAt = if (sport) 5_000f else LfaMath.REDLINE
        return when {
            rpm <= blueUntil -> 0f
            rpm <= amberAt -> (rpm - blueUntil) / (amberAt - blueUntil)
            rpm <= redAt -> 1f + (rpm - amberAt) / (redAt - amberAt)
            else -> 2f
        }
    }

    /** Strength of the red glow around the bezel, 0..1. */
    fun haloStrength(rpm: Float, sport: Boolean): Float {
        val from = if (sport) 3_200f else 4_400f
        return ((rpm - from) / (LfaMath.REDLINE + 400f - from)).coerceIn(0f, 1f)
    }
}
