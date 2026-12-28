package dev.is300h.obd.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.is300h.obd.connection.missingScanPermission
import dev.is300h.obd.connection.scanPermissions
import dev.is300h.obd.ui.ObdViewModel

/** Starts a scan, after asking for the Bluetooth permission when it is missing. */
@Composable
internal fun rememberScanAction(viewModel: ObdViewModel): () -> Unit {
    val context = LocalContext.current
    // After a refusal the scan does not start, and the status line says what to allow.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.startScan() }
    return {
        if (missingScanPermission(context) == null) viewModel.startScan() else ask.launch(scanPermissions().toTypedArray())
    }
}
