package dev.is300h.obd.lfa

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

/** The speaker setup, the curve to aim for, and the measurement to show, if there is one. */
data class ClusterAudio(val stage: String, val target: String, val sound: ClusterSound? = null)

/** One sound measurement. Both curves have one value per frequency band, from bass to treble. */
data class ClusterSound(val source: String, val advice: String, val rtaDb: List<Float>, val targetDb: List<Float>)

internal val DemoAudio = ClusterAudio(
    "Stage 1 · head unit",
    "Rock / metal",
    ClusterSound(
        "Example, not your car",
        "Bass -1, Mid 0, Treble +1",
        rtaDb = listOf(1.2f, 2.6f, 1.4f, 0.2f, -0.3f, 0.4f, 1.1f, -1.6f, -2.1f),
        targetDb = listOf(0.5f, 2.5f, 1.0f, 0f, 0f, 0f, 1.0f, -0.5f, -1.0f),
    ),
)

@Composable
internal fun AudioDetails(audio: ClusterAudio, actions: ClusterActions) {
    Pair("STAGE", audio.stage)
    Pair("TARGET", audio.target)
    val sound = audio.sound
    if (sound == null) {
        Text("No sound measurement yet", color = Muted, fontSize = 14.sp)
    } else {
        Text(sound.source, color = Muted, fontSize = 13.sp)
        RtaCurve(sound)
        Pair("ADVICE", sound.advice)
        Hint("Bass is on the left, treble on the right. Blue is the measured sound, grey is the target. The app does not change your car's settings.")
    }
    // Needs only the phone, so it is offered without a car too.
    MenuLink(if (sound == null) "Measure the sound" else "Open car audio tuning", actions.onAudio)
}
