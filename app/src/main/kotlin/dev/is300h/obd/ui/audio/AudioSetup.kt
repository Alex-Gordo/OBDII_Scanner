package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The speaker setup, how to measure, and head-unit or DSP advice. */
@Composable
internal fun AudioSetupSection(state: ObdUiState, viewModel: ObdViewModel) {
    val preset = AudioSystemPresets.byStage(state.audioStage)
    Text(preset.summary, style = MaterialTheme.typography.bodySmall)
    preset.tuningNotes().forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AudioSystemPresets.ALL.forEach { item ->
            FilterChip(
                selected = state.audioStage == item.stage,
                onClick = { viewModel.setAudioStage(item.stage) },
                label = { Text(item.title) },
            )
        }
    }
    Text(
        "This screen measures and recommends steps. It does not change the car. " +
            "Phone mics are uncalibrated. Put the phone at the driver head, connect Bluetooth audio, and use a comfortable volume.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(state.audioStatus)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("DSP mode")
        Switch(
            checked = state.audioDspMode,
            onCheckedChange = viewModel::setAudioDspMode,
            enabled = state.audioStage == AudioStage.STAGE3_DSP,
        )
    }
    Text(
        if (state.audioDspMode) {
            "DSP mode proposes parametric filters for an aftermarket processor. It replaces the 3-band head-unit advice."
        } else {
            "Head-unit mode recommends Bass, Mid, and Treble steps for the factory radio."
        },
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
internal fun AudioTargetChips(state: ObdUiState, viewModel: ObdViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.audioTarget == TargetCurveKind.CAR_HOUSE,
            onClick = { viewModel.setAudioTarget(TargetCurveKind.CAR_HOUSE) },
            label = { Text("Car house") },
        )
        FilterChip(
            selected = state.audioTarget == TargetCurveKind.FLAT,
            onClick = { viewModel.setAudioTarget(TargetCurveKind.FLAT) },
            label = { Text("Flat") },
        )
        FilterChip(
            selected = state.audioTarget == TargetCurveKind.ROCK_METAL,
            onClick = { viewModel.setAudioTarget(TargetCurveKind.ROCK_METAL) },
            label = { Text("Rock/metal") },
        )
    }
}
