package dev.is300h.obd.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.audio.AudioCompare
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.audio.PolarityConfig
import dev.is300h.obd.audio.PolarityTestKind
import dev.is300h.obd.audio.RtaBand
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.NumberInput
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.pid.PowerFlow
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.pid.VoltageTrendSnapshot
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.service.ObdForegroundService
import dev.is300h.obd.vehicle.VehicleProfiles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObdApp(viewModel: ObdViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The app opens on the dial. The classic screens are a visit: Back or "Dial" returns.
    var visitingClassic by rememberSaveable { mutableStateOf(false) }
    var returnOnConnect by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(state.connectedName) {
        if (state.connectedName != null && returnOnConnect) {
            returnOnConnect = false
            visitingClassic = false
        }
    }
    if (state.lfaCluster && !visitingClassic) {
        LfaHost(
            state,
            viewModel,
            onConnect = {
                viewModel.setScreen(AppScreen.CONNECT)
                returnOnConnect = state.connectedName == null
                visitingClassic = true
            },
            onClassic = {
                returnOnConnect = false
                visitingClassic = true
            },
            onBatteryTest = {
                viewModel.setScreen(AppScreen.HEALTH)
                returnOnConnect = false
                visitingClassic = true
            },
        )
        return
    }
    BackHandler(enabled = state.lfaCluster) { visitingClassic = false }
    androidx.compose.runtime.LaunchedEffect(
        state.connectedName,
        state.linkLost,
        state.live.rpm,
        state.live.speedKmh,
        state.live.throttlePct,
        state.live.acceleratorPedalPct,
        state.live.engineLoadPct,
        state.hybrid.packPowerKw,
        state.engineDemoRpm,
    ) {
        viewModel.updateEngineDrive(
            rpm = state.live.rpm?.toFloat() ?: 0f,
            // Without a speed reading from the car it stays null, so "Parked only" keeps the sound muted.
            speedKmh = state.live.speedKmh?.toFloat() ?: if (state.connectedName == null && !state.linkLost) 0f else null,
            roadSpeedKmh = state.live.speedKmh?.toFloat(),
            load = dev.is300h.obd.audio.EngineSoundPolicy.load(
                state.live.throttlePct?.toFloat(),
                state.live.engineLoadPct?.toFloat(),
                state.hybrid.packPowerKw?.toFloat(),
            ),
            powerKw = state.hybrid.packPowerKw?.toFloat() ?: 0f,
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OBDII Scanner") },
                actions = {
                    if (state.lfaCluster) {
                        TextButton(onClick = { visitingClassic = false }) { Text("Dial") }
                    }
                    if (state.connectedName != null) {
                        TextButton(onClick = viewModel::disconnect) { Text("Disconnect") }
                    } else if (state.connecting || (state.linkLost && state.autoStart)) {
                        TextButton(onClick = viewModel::disconnect) { Text("Cancel") }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                listOf(
                    AppScreen.CONNECT to "Link",
                    AppScreen.DASHBOARD to "Dash",
                    AppScreen.OVERVIEW to "Hyb",
                    AppScreen.HYBRID to "HV",
                    AppScreen.TRIP to "Trip",
                    AppScreen.MORE to "More",
                ).forEach { (screen, label) ->
                    NavigationBarItem(
                        selected = state.screen == screen || (screen == AppScreen.MORE && state.screen.ordinal >= AppScreen.TERMINAL.ordinal),
                        onClick = { viewModel.setScreen(screen) },
                        icon = { Text(label.take(1)) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Text(state.status, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            when (state.screen) {
                AppScreen.CONNECT -> ConnectScreen(state, viewModel) {
                    if (state.autoStart) ObdForegroundService.start(context)
                }
                AppScreen.DASHBOARD -> DashboardScreen(state)
                AppScreen.OVERVIEW -> OverviewScreen(state)
                AppScreen.HYBRID -> HybridScreen(state)
                AppScreen.TRIP -> TripScreen(state, viewModel)
                AppScreen.MORE -> MoreScreen(viewModel)
                AppScreen.TERMINAL -> TerminalScreen(state, viewModel)
                AppScreen.LOG -> LogScreen(state, viewModel)
                AppScreen.HEALTH -> HealthScreen(state, viewModel)
                AppScreen.USEDCAR -> UsedCarScreen(state, viewModel)
                AppScreen.EXPLORER -> ExplorerScreen(state, viewModel)
                AppScreen.ALERTS -> AlertsScreen(state, viewModel)
                AppScreen.SETTINGS -> SettingsScreen(state, viewModel)
                AppScreen.AUDIO -> AudioScreen(state, viewModel)
            }
        }
    }
}

@Composable
private fun ConnectScreen(state: ObdUiState, viewModel: ObdViewModel, onConnectedHint: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vehicle profile", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VehicleProfiles.ALL.forEach { profile ->
                FilterChip(
                    selected = state.profile.id == profile.id,
                    onClick = { viewModel.setProfile(profile) },
                    label = { Text(profile.displayName) },
                )
            }
        }
        Text(state.profile.summary, style = MaterialTheme.typography.bodySmall)
        state.profile.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        if (state.profile.hasCentralGateway) {
            Text(
                "This profile expects a possible Central Gateway on the OBD port. Missing PIDs show as no response.",
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Auto-start trip log")
            Switch(checked = state.autoStart, onCheckedChange = {
                viewModel.setAutoStart(it)
                if (it) onConnectedHint()
            })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Open on the dial")
            Switch(checked = state.lfaCluster, onCheckedChange = viewModel::setLfaCluster)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startScan) { Text("Scan") }
            Button(onClick = viewModel::stopScan) { Text("Stop") }
            Button(onClick = viewModel::connectMock) { Text("Demo adapter") }
        }
        Text("Bluetooth 12+: grant Scan, Connect, and Notifications. Classic Veepeak pairing PIN is usually 1234.")
        state.devices.forEach { device ->
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(device.name)
                        Text(
                            "${device.kind} ${device.address ?: ""} ${if (device.likelyObd) "· likely OBD" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Button(onClick = {
                        viewModel.connectDevice(device)
                        onConnectedHint()
                    }) { Text("Connect") }
                }
            }
        }
        if (state.devices.isEmpty()) Text("No adapters yet. Demo adapter works without hardware.")
        if (state.devices.any { it.kind == TransportKind.CLASSIC_SPP && !it.bonded }) {
            Text("Pair Classic adapters in Android Bluetooth settings before connecting.")
        }
    }
}

@Composable
private fun DashboardScreen(state: ObdUiState) {
    val live = state.live
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Mode 01 live data", style = MaterialTheme.typography.titleMedium)
        Metric("RPM", live.rpm?.let { "%.0f".format(it) }, 0x0C, live)
        Metric("Speed", live.speedKmh?.let { "$it km/h" }, 0x0D, live)
        Metric("Coolant", live.coolantC?.let { "$it °C" }, 0x05, live)
        Metric("Intake air", live.intakeAirC?.let { "$it °C" }, 0x0F, live)
        Metric("Engine load", live.engineLoadPct?.let { "%.1f %%".format(it) }, 0x04, live)
        Metric("Throttle", live.throttlePct?.let { "%.1f %%".format(it) }, 0x11, live)
        Metric("Control module V", live.controlModuleVoltage?.let { "%.3f V".format(it) }, 0x42, live)
        Metric("Fuel level", live.fuelLevelPct?.let { "%.1f %%".format(it) }, 0x2F, live)
        Metric("Fuel rate", live.fuelRateLph?.let { "%.2f L/h".format(it) }, 0x5E, live)
        Metric("MAF", live.mafGps?.let { "%.2f g/s".format(it) }, 0x10, live)
        TwelveVoltCard(state)
    }
}

@Composable
private fun TwelveVoltCard(state: ObdUiState) {
    val trend = state.voltageTrend
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("12 V system trend", style = MaterialTheme.typography.titleSmall)
            Text(trend.summary())
            trend.sagV?.let { Text("Sag in this window: ${"%.2f".format(it)} V") }
            Text(VoltageTrendSnapshot.NOTE, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Metric(label: String, value: String?, pid: Int, live: Mode01DecoderLive) {
    val shown = value ?: if (pid in live.noResponse) "no response" else "—"
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(shown)
        }
    }
}

private typealias Mode01DecoderLive = dev.is300h.obd.pid.Mode01Decoder.LiveSample

@Composable
private fun OverviewScreen(state: ObdUiState) {
    val live = state.live
    val hybrid = state.hybrid
    val flow = PowerFlow.compute(live, hybrid)
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hybrid overview", style = MaterialTheme.typography.titleMedium)
        if (!state.profile.hybridSupported) {
            Text("Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h.")
            return
        }
        Text(
            "One-screen engine + hybrid view. Community PIDs, verify on the car.",
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(flow.summary)
        PowerFlowCanvas(flow)
        GaugeRow("ICE RPM", live.rpm?.let { "%.0f".format(it) } ?: "no response")
        GaugeRow("Speed", live.speedKmh?.let { "$it km/h" } ?: "—")
        GaugeRow("MG1 RPM / torque", "${num(hybrid.mg1Rpm, 0)} rpm · ${num(hybrid.mg1TorqueNm, 1)} Nm")
        GaugeRow("MG2 RPM / torque", "${num(hybrid.mg2Rpm, 0)} rpm · ${num(hybrid.mg2TorqueNm, 1)} Nm")
        GaugeRow("SOC", hybrid.socPercent?.let { "%.1f %% (%s)".format(it, hybrid.socSource ?: "?") } ?: "no response")
        GaugeRow("HV battery", "${num(hybrid.packVoltageV, 1)} V · ${num(hybrid.packCurrentA, 1)} A · ${num(hybrid.packPowerKw ?: flow.batteryKw, 2)} kW")
        GaugeRow("Charge / discharge limit", "${num(hybrid.chargeLimitKw, 1)} / ${num(hybrid.dischargeLimitKw, 1)} kW")
        Text(
            "Charge limit is negative in the Torque 2198 convention (byte/2 − 64 kW).",
            style = MaterialTheme.typography.bodySmall,
        )
        GaugeRow("MG1 / MG2 temp", "${num(hybrid.mg1TempC, 0)} / ${num(hybrid.mg2TempC, 0)} °C")
        GaugeRow("Inverter MG1 / MG2", "${num(hybrid.inverterMg1TempC, 0)} / ${num(hybrid.inverterMg2TempC, 0)} °C")
        GaugeRow("Inverter coolant", hybrid.inverterCoolantC?.let { "%.0f °C".format(it) } ?: "no response")
        GaugeRow("HV fan mode", hybrid.coolingFanMode?.toString() ?: "no response")
        VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
        if (hybrid.blockVolts.isNotEmpty()) {
            Text("Block voltages", style = MaterialTheme.typography.titleSmall)
            BlockChart(hybrid.blockVolts)
        }
        Text("Missing PIDs stay as no response. See PIDS.md.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GaugeRow(label: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(value)
        }
    }
}

@Composable
private fun VoltageDiffLamp(delta: Double?, diff: VoltageDiff.Result) {
    val band = VoltageDiff.bandFor(delta)
    val color = when (band) {
        VoltageDiff.Band.HEALTHY -> Color(0xFF2E7D32)
        VoltageDiff.Band.WATCH -> Color(0xFFF9A825)
        VoltageDiff.Band.HIGH -> Color(0xFFC62828)
        VoltageDiff.Band.UNKNOWN -> MaterialTheme.colorScheme.outline
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Voltage diff")
                Text(
                    "${delta?.let { "%.3f V".format(it) } ?: "—"} · ${VoltageDiff.label(band)}",
                    color = color,
                )
            }
            if (diff.mixedWidths) {
                Text(
                    "Mixed sense-block widths: pair Δ ${fmt(diff.pairDeltaV)}, raw Δ ${fmt(diff.rawDeltaV)}.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(VoltageDiff.GUIDANCE, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PowerFlowCanvas(flow: dev.is300h.obd.pid.PowerFlowState) {
    val active = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outline
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Text("Power flow · ${flow.mode.name.lowercase()}", style = MaterialTheme.typography.titleSmall)
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val w = size.width
                val h = size.height
                val engine = Offset(w * 0.18f, h * 0.28f)
                val mg1 = Offset(w * 0.50f, h * 0.28f)
                val battery = Offset(w * 0.82f, h * 0.28f)
                val mg2 = Offset(w * 0.50f, h * 0.72f)
                val wheels = Offset(w * 0.18f, h * 0.72f)
                fun node(center: Offset, title: String) {
                    drawCircle(color = idle, radius = 28f, center = center, style = Stroke(width = 3f))
                }
                fun arrow(from: Offset, to: Offset, on: Boolean) {
                    drawLine(if (on) active else idle, from, to, strokeWidth = if (on) 6f else 2f)
                }
                arrow(engine, mg1, flow.engineToMg1)
                arrow(mg1, battery, flow.mg1ToBattery)
                arrow(battery, mg2, flow.batteryToMg2)
                arrow(mg2, battery, flow.mg2ToBattery)
                arrow(mg2, wheels, flow.mg2ToWheels)
                arrow(wheels, mg2, flow.wheelsToMg2)
                arrow(engine, wheels, flow.engineToWheels)
                node(engine, "ICE")
                node(mg1, "MG1")
                node(battery, "HV")
                node(mg2, "MG2")
                node(wheels, "Wheels")
            }
            Text("ICE · MG1 · HV battery · MG2 · wheels. Arrows light when that path is active.", style = MaterialTheme.typography.bodySmall)
            Text(
                "Battery ${flow.batteryKw?.let { "%.2f kW".format(it) } ?: "—"} · MG2 ${flow.mg2Kw?.let { "%.2f kW".format(it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun HybridScreen(state: ObdUiState) {
    val hybrid = state.hybrid
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("HV battery", style = MaterialTheme.typography.titleMedium)
        if (!state.profile.hybridSupported) {
            Text("Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h.")
            return
        }
        Text("Community-sourced, verify on the car. Profile: ${state.profile.displayName}", color = MaterialTheme.colorScheme.tertiary)
        if (state.profile.hasCentralGateway) Text("CGW note: some TNGA addresses differ. Use Terminal or Explorer if a PID stays silent.")
        Text("SOC: ${hybrid.socPercent?.let { "%.1f %% (%s)".format(it, hybrid.socSource ?: "?") } ?: "no response"}")
        Text("Pack: ${num(hybrid.packVoltageV, 1)} V · ${num(hybrid.packCurrentA, 2)} A · ${num(hybrid.packPowerKw, 2)} kW")
        Text("Min / max / pair Δ: ${fmt(hybrid.minBlockV)} / ${fmt(hybrid.maxBlockV)} / ${fmt(hybrid.deltaBlockV)}")
        if (hybrid.mixedBlockWidths) {
            Text("Raw max−min ${fmt(hybrid.rawDeltaBlockV)} (mixed 16/32 V sense blocks).", style = MaterialTheme.typography.bodySmall)
        }
        VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
        hybrid.temperaturesC.forEach { Text("${it.name}: ${"%.1f".format(it.celsius)} °C") }
        if (hybrid.blockResistancesOhm.isNotEmpty()) {
            Text("Internal resistance (community 2195): ${hybrid.blockResistancesOhm.joinToString { "%.3f Ω".format(it) }}")
        }
        if (hybrid.blockVolts.isNotEmpty()) {
            BlockChart(hybrid.blockVolts)
            hybrid.blockVolts.forEachIndexed { i, v -> Text("${hybrid.blockLabel} ${i + 1}: ${"%.3f".format(v)} V") }
        } else {
            Text("No block voltages yet.")
        }
        hybrid.pidStatus.forEach { (pid, status) -> Text("$pid: $status", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun BlockChart(values: List<Double>) {
    val max = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
    val min = values.minOrNull() ?: 0.0
    val barColor = MaterialTheme.colorScheme.primary
    val lowColor = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val gap = 6f
        val barWidth = ((size.width - gap * (values.size + 1)) / values.size).coerceAtLeast(4f)
        values.forEachIndexed { i, v ->
            val h = (v / max * size.height).toFloat()
            val x = gap + i * (barWidth + gap)
            drawRect(
                color = if (v == min && values.size > 1) lowColor else barColor,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
            )
        }
    }
}

@Composable
private fun TripScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val live = state.tripLive
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Trip · EV-mode · fuel", style = MaterialTheme.typography.titleMedium)
        Text("EV mode = RPM ≈ 0 while speed > 0. Regen uses community pack current/voltage and is unverified.")
        if (live != null) {
            Text("Distance ${"%.2f".format(live.distanceKm)} km")
            Text("EV time ${"%.1f".format(live.evTimePct)}% · EV distance ${"%.1f".format(live.evDistancePct)}%")
            Text("Fuel ${"%.3f".format(live.fuelLiters)} L (${live.fuelSource})")
            Text("Cost ${live.fuelCostIls?.let { "₪${"%.2f".format(it)}" } ?: "—"}")
            Text(live.regenNote)
            live.regenWh?.let { Text("Regen estimate ${"%.1f".format(it)} Wh") }
        } else {
            Text("Connect to start a trip.")
        }
        Text(viewModel.monthFuelText())
        Text("Weekly EV trend", style = MaterialTheme.typography.titleSmall)
        Text(viewModel.weeklyTrendText())
        state.trips.takeLast(8).reversed().forEach { t ->
            Text("${t.profileId}: ${"%.1f".format(t.distanceKm)} km · EV ${"%.0f".format(t.evDistancePct)}% · ₪${t.fuelCostIls?.let { "%.2f".format(it) } ?: "—"}")
        }
    }
}

@Composable
private fun MoreScreen(viewModel: ObdViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tools", style = MaterialTheme.typography.titleMedium)
        listOf(
            AppScreen.HEALTH to "Battery health test",
            AppScreen.USEDCAR to "Used-car check",
            AppScreen.EXPLORER to "CAN / PID explorer",
            AppScreen.ALERTS to "Alerts",
            AppScreen.TERMINAL to "Raw terminal",
            AppScreen.LOG to "CSV session log",
            AppScreen.SETTINGS to "Settings (fuel price, thresholds)",
            AppScreen.AUDIO to "Car audio tuning",
        ).forEach { (screen, label) ->
            Button(onClick = { viewModel.setScreen(screen) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}

@Composable
private fun TerminalScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var input by remember { mutableStateOf("010C") }
    Column(Modifier.fillMaxSize()) {
        Text("Raw ELM327 terminal. Only AT commands and read services 01/02/03/05/06/07/09/0A/13/21/22 are allowed.")
        LazyColumn(Modifier.weight(1f)) {
            items(state.terminal) { line -> Text(line, style = MaterialTheme.typography.bodySmall) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("Command") })
            Button(onClick = { viewModel.sendTerminal(input) }) { Text("Send") }
        }
    }
}

@Composable
private fun LogScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("CSV session log", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startLogging, enabled = !state.logging && state.connectedName != null) { Text("Start") }
            Button(onClick = viewModel::stopLogging, enabled = state.logging) { Text("Stop") }
            Button(
                onClick = { viewModel.shareLogIntent()?.let { context.startActivity(Intent.createChooser(it, "Share file")) } },
                enabled = state.lastLog != null,
            ) { Text("Share") }
        }
        Button(onClick = {
            val file = viewModel.exportYearlyFuel()
            context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/csv"), "Share yearly fuel CSV"))
        }) { Text("Export yearly fuel CSV") }
        Text(if (state.logging) "Logging…" else "Idle")
        state.lastLog?.let { Text(it.absolutePath, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun HealthScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Battery health report", style = MaterialTheme.typography.titleMedium)
        Text("Guided rest → load → rest test. Drive only when it is safe.")
        Text(state.healthInstruction)
        Text("Phase: ${state.healthPhase}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startHealthTest, enabled = state.connectedName != null) { Text("Start") }
            Button(
                onClick = viewModel::advanceHealthTest,
                enabled = state.healthPhase != HealthPhase.IDLE && state.healthPhase != HealthPhase.DONE,
            ) { Text("Next phase") }
        }
        state.lastHealth?.let { r ->
            Text("Last score ${r.score ?: "—"}${if (r.demo) " (demo, not saved)" else ""} · rest Δ ${fmt(r.restDeltaV)} · load Δ ${fmt(r.loadDeltaV)}")
            r.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            if (r.score != null) Button(onClick = {
                viewModel.exportHealthCertificate()?.let { file ->
                    context.startActivity(Intent.createChooser(viewModel.shareFile(file, "application/pdf"), "Share certificate"))
                }
            }) { Text("Share test certificate") }
        }
        Text("Saved reports", style = MaterialTheme.typography.titleSmall)
        state.healthReports.reversed().forEach { r ->
            Text("${reportTime(r.timestampMs)} ${r.profileId} score ${r.score ?: "—"} restΔ ${fmt(r.restDeltaV)} loadΔ ${fmt(r.loadDeltaV)}")
        }
        if (state.healthReports.size >= 2) {
            val a = state.healthReports[state.healthReports.lastIndex - 1]
            val b = state.healthReports.last()
            Text(viewModel.compareHealth(a, b))
        }
        val otherProfile = state.healthReports.lastOrNull { it.profileId != state.profile.id }
        val same = state.healthReports.lastOrNull { it.profileId == state.profile.id }
        if (otherProfile != null && same != null) {
            Text("Cross-profile compare:")
            Text(viewModel.compareHealth(otherProfile, same))
        }
    }
}

@Composable
private fun UsedCarScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Used-car check", style = MaterialTheme.typography.titleMedium)
        Text("Reads stored/pending/permanent DTCs, readiness, MIL, distance since clear, and a hybrid snapshot. Codes are never cleared.")
        Button(onClick = viewModel::runUsedCarCheck, enabled = state.connectedName != null) { Text("Run check") }
        state.usedCar?.let { report ->
            Text(report.toText(reportTime(report.timestampMs)))
            state.usedCarFile?.let { file ->
                Button(onClick = {
                    val mime = if (file.extension == "pdf") "application/pdf" else "text/plain"
                    context.startActivity(Intent.createChooser(viewModel.shareFile(file, mime), "Share report"))
                }) { Text("Share PDF / text") }
            }
        }
    }
}

@Composable
private fun ExplorerScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var header by remember { mutableStateOf("7E2") }
    var request by remember { mutableStateOf("2181") }
    var scanTo by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("pressed brake") }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Text("CAN / PID explorer (read-only)", style = MaterialTheme.typography.titleMedium)
        Text(state.explorerMessage, color = MaterialTheme.colorScheme.tertiary)
        Text("Blocked: 2E, 2F, 31, 3B, 3D, 10 programming, 27 security, 14/04 clear.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(header, { header = it }, label = { Text("Header") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(request, { request = it }, label = { Text("Request") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(scanTo, { scanTo = it }, label = { Text("Scan to") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.startExplorer(header, request, scanTo.ifBlank { null }) }, enabled = state.connectedName != null && !state.explorerRunning) { Text("Poll") }
            Button(onClick = viewModel::stopExplorer, enabled = state.explorerRunning) { Text("Stop") }
            Button(onClick = {
                val file = viewModel.exportExplorer()
                context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/csv"), "Share explorer CSV"))
            }) { Text("Export") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(note, { note = it }, label = { Text("Annotation") }, modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = { viewModel.annotateExplorer(note) }) { Text("Tag") }
        }
        if (state.explorerChanges.isNotEmpty()) {
            Text("Changing bytes: ${state.explorerChanges.joinToString()}")
        }
        LazyColumn(Modifier.weight(1f)) {
            items(state.explorerSamples.reversed()) { s ->
                Text("${s.request} ${s.payloadHex} ${s.annotation}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AlertsScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var hv by remember { mutableStateOf(state.alertSettings.hvTempC.toString()) }
    var v12 by remember { mutableStateOf(state.alertSettings.twelveVoltLow.toString()) }
    var delta by remember { mutableStateOf(state.alertSettings.blockDeltaV.toString()) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Alerts", style = MaterialTheme.typography.titleMedium)
        Text("New DTCs are reported, never cleared. Hybrid thresholds use community PIDs.")
        NumberField(hv, { hv = it }, "HV temp °C")
        NumberField(v12, { v12 = it }, "12 V low")
        NumberField(delta, { delta = it }, "Block delta V")
        val hvTempC = NumberInput.positive(hv)
        val twelveVoltLow = NumberInput.positive(v12)
        val blockDeltaV = NumberInput.positive(delta)
        val settings = if (hvTempC != null && twelveVoltLow != null && blockDeltaV != null) {
            AlertSettings(hvTempC = hvTempC, twelveVoltLow = twelveVoltLow, blockDeltaV = blockDeltaV)
        } else {
            null
        }
        Button(onClick = { settings?.let(viewModel::saveAlerts) }, enabled = settings != null) { Text("Save thresholds") }
        Text("Last DTCs: ${state.lastDtcs.joinToString { it.code }.ifBlank { "none / not read yet" }}")
        if (state.dtcsIncomplete) {
            Text("The last code reply was incomplete. Codes may be missing.", color = MaterialTheme.colorScheme.error)
        }
        state.alerts.forEach { Text("${it.title}: ${it.message}") }
    }
}

@Composable
private fun SettingsScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var price by remember { mutableStateOf(state.fuelSettings.pricePerLiterIls.toString()) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Open on the dial")
                Text("Off opens the app on these classic screens.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = state.lfaCluster, onCheckedChange = viewModel::setLfaCluster)
        }
        EngineSoundPanel(state, viewModel)
        Text(FuelSettings.PLACEHOLDER_LABEL)
        if (state.fuelSettings.priceIsPlaceholder) {
            Text("Current value is still the editable placeholder, not a live official 95-octane price.")
        }
        NumberField(price, { price = it }, "Fuel price ₪ / L")
        val newPrice = NumberInput.positive(price)
        Button(onClick = { newPrice?.let(viewModel::saveFuelPrice) }, enabled = newPrice != null) { Text("Save price") }
        Text("Auto-start uses a connectedDevice foreground service and a notification while a trip is logged.")
        Text("Reverse-beep and cooling-fan force are write/customization commands on some Torque lists. This app stays read-only and does not send them.")
    }
}

@Composable
private fun AudioScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    var label by remember { mutableStateOf("after Helix + deadening") }
    var cal by remember(state.audioCalibration) { mutableStateOf(state.audioCalibration) }
    var pendingBalance by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf("tone") }
    var pendingPolarity by remember { mutableStateOf(PolarityConfig.A) }
    var volumeText by remember { mutableStateOf("20") }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            viewModel.noteAudioStatus("Microphone permission is required for a live measure. Demo still works.")
        } else when (pendingAction) {
            "polarity" -> viewModel.measurePolarity(pendingPolarity, demo = false)
            "volume" -> volumeText.toIntOrNull()?.let { viewModel.addVolumeStep(it, demo = false) }
            "rattle" -> viewModel.runRattleSweep(demo = false)
            else -> viewModel.measureAudio(pendingBalance)
        }
    }
    fun withMic(action: String, block: () -> Unit) {
        pendingAction = action
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) block() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun startMeasure(balance: Boolean) {
        pendingBalance = balance
        withMic("tone") { viewModel.measureAudio(balance) }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Car audio tuning", style = MaterialTheme.typography.titleMedium)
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
        Button(onClick = { startMeasure(false) }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.audioBusy) "Measuring…" else "Measure tone")
        }
        Button(onClick = { startMeasure(true) }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Measure tone and left/right balance")
        }
        Button(onClick = viewModel::runAudioDemo, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Demo measurement")
        }
        state.audioCurrent?.let { current ->
            if (state.audioDspMode) {
                Text("DSP filters", style = MaterialTheme.typography.titleSmall)
                Text(
                    state.audioDspText.ifBlank { "Measure or run demo to propose filters." },
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = {
                        viewModel.proposeAudioDsp()?.let { file ->
                            context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/plain"), "Share DSP proposal"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Export DSP filters") }
            } else {
                Text("Advice: ${current.tone.summary()}")
                current.balance?.let { Text(it.summary()) }
                Text(
                    "Bass error ${"%.1f".format(current.tone.bassErrorDb)} dB · " +
                        "mid ${"%.1f".format(current.tone.midErrorDb)} dB · " +
                        "treble ${"%.1f".format(current.tone.trebleErrorDb)} dB",
                )
            }
            RtaChart(current.bands, state.audioPrevious?.bands, TargetCurve.bands(current.target))
            if (state.audioPrevious != null) {
                Text("Grey bars are the previous measurement.", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(label, { label = it }, label = { Text("Session label") }, modifier = Modifier.fillMaxWidth())
            AudioSystemPresets.SESSION_LABELS.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { presetLabel ->
                        FilterChip(selected = label == presetLabel, onClick = { label = presetLabel }, label = { Text(presetLabel) })
                    }
                }
            }
            Button(onClick = { viewModel.saveAudioSession(label) }, modifier = Modifier.fillMaxWidth()) {
                Text("Save session for ${state.profile.displayName}")
            }
            Button(
                onClick = {
                    viewModel.exportAudioSession()?.let { file ->
                        context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/csv"), "Share audio CSV"))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Export CSV") }
            Button(
                onClick = {
                    viewModel.exportAudioRew()?.let { file ->
                        context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/plain"), "Share REW text"))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Export REW text") }
        }
        Text("Saved sessions", style = MaterialTheme.typography.titleSmall)
        val sessions = state.audioSessions.filter { it.profileId == state.profile.id }
        sessions.reversed().forEach { session ->
            Text("${session.label} · ${reportTime(session.timestampMs)}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { viewModel.selectAudioCompare(0, session.id) }) { Text("Compare A") }
                TextButton(onClick = { viewModel.selectAudioCompare(1, session.id) }) { Text("Compare B") }
                TextButton(
                    onClick = {
                        viewModel.exportAudioRew(session.id)?.let { file ->
                            context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/plain"), "Share REW text"))
                        }
                    },
                ) { Text("REW") }
                TextButton(
                    onClick = {
                        viewModel.exportAudioSession(session.id)?.let { file ->
                            context.startActivity(Intent.createChooser(viewModel.shareFile(file, "text/csv"), "Share audio CSV"))
                        }
                    },
                ) { Text("CSV") }
            }
        }
        val curveA = AudioCompare.find(sessions, state.audioCompareA)
        val curveB = AudioCompare.find(sessions, state.audioCompareB)
        if (curveA != null && curveB != null) {
            val overlay = AudioCompare.overlay(curveA, curveB)
            Text(overlay.summary())
            RtaChart(curveA.bands, curveB.bands, TargetCurve.bands(curveA.target))
        }
        Text("Polarity A/B", style = MaterialTheme.typography.titleSmall)
        Text(state.polarityAdvice.ifBlank { "Measure config A, flip door-woofer polarity, then measure config B." }, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.polarityKind == PolarityTestKind.DOOR_AB,
                onClick = { viewModel.setPolarityKind(PolarityTestKind.DOOR_AB) },
                label = { Text("Door to dash") },
            )
            FilterChip(
                selected = state.polarityKind == PolarityTestKind.LEFT_RIGHT,
                onClick = { viewModel.setPolarityKind(PolarityTestKind.LEFT_RIGHT) },
                label = { Text("Left/right bass") },
            )
        }
        Button(onClick = { pendingPolarity = PolarityConfig.A; withMic("polarity") { viewModel.measurePolarity(PolarityConfig.A, false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Measure polarity A")
        }
        Button(onClick = { pendingPolarity = PolarityConfig.B; withMic("polarity") { viewModel.measurePolarity(PolarityConfig.B, false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Measure polarity B")
        }
        Button(onClick = viewModel::demoPolarity, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) { Text("Demo polarity A/B") }

        Text("Max clean volume", style = MaterialTheme.typography.titleSmall)
        Text(CleanVolumeFinder.CAVEAT, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(volumeText, { volumeText = it }, label = { Text("Head-unit volume") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { withMic("volume") { volumeText.toIntOrNull()?.let { viewModel.addVolumeStep(it, false) } } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Measure this volume")
        }
        Button(onClick = { volumeText.toIntOrNull()?.let { viewModel.addVolumeStep(it, true) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Demo volume step")
        }
        state.volumeSteps.forEach { step ->
            Text("Vol ${step.huVolume}: THD ${"%.1f".format(step.thd * 100.0)}% · ${"%.1f".format(step.fundamentalDb)} dB")
        }
        Text(state.volumeSummary, style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = viewModel::clearVolumeSteps) { Text("Clear volume steps") }

        Text("Rattle finder", style = MaterialTheme.typography.titleSmall)
        Text("Slow 20–200 Hz sweep. Useful after door-card reinstall and after heat on the PVC covers.", style = MaterialTheme.typography.bodySmall)
        state.rattleHz?.let { Text("Sweep ${"%.0f".format(it)} Hz") }
        Button(onClick = { withMic("rattle") { viewModel.runRattleSweep(false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Start rattle sweep")
        }
        Button(onClick = { viewModel.runRattleSweep(true) }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Demo rattle sweep")
        }
        Button(onClick = viewModel::markRattleHeard, enabled = state.audioBusy, modifier = Modifier.fillMaxWidth()) {
            Text("Rattle heard")
        }
        if (state.rattleSummary.isNotBlank()) Text(state.rattleSummary, style = MaterialTheme.typography.bodySmall)

        Text("Stage 2 decision", style = MaterialTheme.typography.titleSmall)
        Button(onClick = viewModel::evaluateStage2, modifier = Modifier.fillMaxWidth()) { Text("Compare sub-50 Hz vs 60–100 Hz") }
        if (state.stage2Summary.isNotBlank()) Text(state.stage2Summary, style = MaterialTheme.typography.bodySmall)

        OutlinedTextField(
            cal,
            { cal = it },
            label = { Text("REW mic calibration (Hz dB)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        Button(onClick = { viewModel.saveAudioCalibration(cal) }) { Text("Save calibration") }
        Text(
            "RECORD_AUDIO is requested only when you start a live measure. Demo mode does not use the mic.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RtaChart(current: List<RtaBand>, previous: List<RtaBand>?, target: List<RtaBand>) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        if (current.isEmpty()) return@Canvas
        val minDb = -12.0
        val maxDb = 12.0
        val barW = size.width / current.size
        fun y(db: Double): Float {
            val t = ((db - minDb) / (maxDb - minDb)).coerceIn(0.0, 1.0)
            return size.height * (1f - t.toFloat())
        }
        previous?.forEachIndexed { index, band ->
            val top = y(band.db)
            drawRect(outline, Offset(index * barW + 1f, top), Size(barW - 2f, size.height - top))
        }
        current.forEachIndexed { index, band ->
            val top = y(band.db)
            drawRect(primary, Offset(index * barW + barW * 0.25f, top), Size(barW * 0.5f, size.height - top))
        }
        target.forEachIndexed { index, band ->
            if (index < current.size) {
                val yy = y(band.db)
                drawLine(tertiary, Offset(index * barW, yy), Offset((index + 1) * barW, yy), strokeWidth = 2f)
            }
        }
    }
}

private fun fmt(v: Double?): String = v?.let { "%.3f V".format(it) } ?: "—"

private fun num(v: Double?, decimals: Int): String =
    v?.let { "%.${decimals}f".format(it) } ?: "—"
