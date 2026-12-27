package dev.is300h.obd.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun LfaHost(state: ObdUiState, viewModel: ObdViewModel) {
    var menu by rememberSaveable { mutableStateOf(ClusterMenu.DASHBOARD) }
    var previous by rememberSaveable { mutableStateOf(ClusterMenu.DASHBOARD) }
    var demoDrive by remember { mutableStateOf(state.connectedName == null) }
    var demoTick by remember { mutableFloatStateOf(0f) }
    val startup = remember { Animatable(if (viewModel.lfaStartupPlayed) 1f else 0f) }
    val slide = remember { Animatable(0f) }
    var blur by remember { mutableFloatStateOf(0f) }
    var needleRpm by remember { mutableFloatStateOf(0f) }
    var needleVel by remember { mutableFloatStateOf(0f) }
    var clock by remember { mutableStateOf(deviceClock()) }

    LaunchedEffect(state.connectedName) {
        if (state.connectedName != null) demoDrive = false
    }
    LaunchedEffect(Unit) {
        if (viewModel.lfaStartupPlayed) {
            startup.snapTo(1f)
            return@LaunchedEffect
        }
        startup.snapTo(0f)
        startup.animateTo(1f, tween(LfaMath.STARTUP_MS, easing = LinearEasing))
        viewModel.markLfaStartupPlayed()
    }
    LaunchedEffect(menu) {
        val from = slide.value
        val opening = menu != ClusterMenu.DASHBOARD
        if (!opening && from <= 0.001f) {
            slide.snapTo(0f)
            blur = 0f
            return@LaunchedEffect
        }
        if (opening && from > 0.98f) {
            slide.snapTo(1f)
            blur = 0f
            return@LaunchedEffect
        }
        val duration = LfaMath.slideSettledMs()
        val startNs = withFrameNanos { it }
        var last = from
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = ((now - startNs) / 1_000_000.0).toFloat()
            val next = if (opening) {
                LfaMath.slideOut(elapsed)
            } else {
                from + (0f - from) * (1f - LfaMath.slideBack(elapsed))
            }
            blur = (abs(next - last) * 8f).coerceIn(0f, 1f)
            last = next
            slide.snapTo(next)
            if (elapsed >= duration) break
        }
        slide.snapTo(if (opening) 1f else 0f)
        blur = 0f
    }
    LaunchedEffect(demoDrive) {
        if (!demoDrive) return@LaunchedEffect
        var last = 0L
        var t = 0f
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f)
            last = now
            t += dt
            demoTick = t
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            clock = deviceClock()
            delay(1_000)
        }
    }

    val offlineDemo = demoDrive || state.connectedName == null
    val baseReading = if (offlineDemo) demoReading(demoTick) else liveReading(state, clock)
    val reading = state.engineDemoRpm?.let { baseReading.copy(rpm = it) } ?: baseReading
    val needleTarget = if (startup.value < 1f) LfaMath.startupNeedleRpm(startup.value, reading.rpm) else reading.rpm
    val needleTargetState = rememberUpdatedState(needleTarget)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            snapshotFlow { needleTargetState.value }.first { target ->
                abs(target - needleRpm) > 0.5f || abs(needleVel) >= 1f
            }
            last = 0L
            while (true) {
                val now = withFrameNanos { it }
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f)
                last = now
                val target = needleTargetState.value
                val next = LfaMath.needleSpring(needleRpm, needleVel, target, dt)
                needleRpm = next.first
                needleVel = next.second
                if (abs(needleRpm - target) < 0.5f && abs(needleVel) < 1f) {
                    needleRpm = target
                    needleVel = 0f
                    break
                }
            }
        }
    }
    LaunchedEffect(
        reading.rpm,
        reading.speedKmh,
        reading.packKw,
        state.engineDemoRpm,
        state.live.throttlePct,
        state.live.acceleratorPedalPct,
        state.live.engineLoadPct,
        state.live.speedKmh,
        offlineDemo,
    ) {
        viewModel.updateEngineDrive(
            rpm = reading.rpm,
            speedKmh = if (offlineDemo) 0f else state.live.speedKmh?.toFloat(),
            roadSpeedKmh = if (offlineDemo) reading.speedKmh else state.live.speedKmh?.toFloat(),
            load = dev.is300h.obd.audio.EngineSoundPolicy.load(
                state.live.throttlePct?.toFloat(),
                state.live.engineLoadPct?.toFloat(),
                reading.packKw,
            ),
            powerKw = reading.packKw ?: 0f,
        )
    }
    var drag by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(menu) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val menus = ClusterMenu.entries
                        val index = menus.indexOf(menu)
                        if (drag < -70f && index < menus.lastIndex) {
                            previous = menu
                            menu = menus[index + 1]
                        } else if (drag > 70f && index > 0) {
                            previous = menu
                            menu = menus[index - 1]
                        }
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                    onHorizontalDrag = { _, amount -> drag += amount },
                )
            },
    ) {
        LfaCluster(
            reading = reading,
            pose = ClusterPose(
                startup = startup.value,
                slide = slide.value,
                menu = menu,
                previousMenu = previous,
                blur = blur,
                needleRpm = needleRpm,
                sport = state.lfaSport,
            ),
            onMenu = {
                previous = menu
                menu = it
            },
            onClassic = { viewModel.setLfaCluster(false) },
            onSport = { viewModel.setLfaSport(it) },
        )
        if (reading.demo && menu == ClusterMenu.DASHBOARD && slide.value < 0.04f) {
            DemoFaceSwitcher(
                sport = state.lfaSport,
                onSport = { viewModel.setLfaSport(it) },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
            )
        }
        if (menu == ClusterMenu.SETTINGS) {
            EngineSoundPanel(
                state = state,
                viewModel = viewModel,
                dark = true,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(0.62f)
                    .padding(start = 8.dp, end = 12.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun DemoFaceSwitcher(sport: Boolean, onSport: (Boolean) -> Unit, modifier: Modifier) {
    Row(
        modifier
            .background(Color(0xCC10161C), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FaceChip("Normal", selected = !sport) { onSport(false) }
        FaceChip("Sport", selected = sport) { onSport(true) }
    }
}

@Composable
private fun FaceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color(0xFF101820) else Color(0xFFE6EBEF),
        fontSize = 13.sp,
        modifier = Modifier
            .background(if (selected) Color(0xFFF4F7FA) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

private fun liveReading(state: ObdUiState, clock: String): ClusterReading {
    val live = state.live
    val hybrid = state.hybrid
    val rpm = live.rpm?.toFloat() ?: 0f
    val speed = live.speedKmh?.toFloat() ?: 0f
    return ClusterReading(
        rpm = rpm,
        speedKmh = speed,
        rpmKnown = live.rpm != null,
        speedKnown = live.speedKmh != null,
        coolantC = live.coolantC?.toFloat(),
        volts = live.controlModuleVoltage?.toFloat() ?: hybrid.auxBatteryV?.toFloat(),
        soc = hybrid.socPercent?.toFloat() ?: live.hybridSocPct?.toFloat(),
        packKw = hybrid.packPowerKw?.toFloat(),
        fuelRate = live.fuelRateLph?.toFloat(),
        evShare = state.tripLive?.evDistancePct?.toFloat(),
        mg1Rpm = hybrid.mg1Rpm?.toFloat(),
        mg2Rpm = hybrid.mg2Rpm?.toFloat(),
        mg2Torque = hybrid.mg2TorqueNm?.toFloat(),
        hvTempC = hybrid.temperaturesC.maxOfOrNull { it.celsius }?.toFloat(),
        blockMin = hybrid.minBlockV?.toFloat(),
        blockMax = hybrid.maxBlockV?.toFloat(),
        blockDelta = hybrid.deltaBlockV?.toFloat(),
        healthScore = state.lastHealth?.score,
        blocks = hybrid.blockVolts.map { it.toFloat() },
        tripKm = state.tripLive?.distanceKm?.toFloat(),
        tripMin = state.tripLive?.let { (it.durationMs / 60_000L).toInt() },
        consumption = state.tripLive?.let { trip ->
            if (trip.distanceKm > 0.2) (trip.fuelLiters / trip.distanceKm * 100.0).toFloat() else null
        },
        odometerKm = null,
        fuelPct = live.fuelLevelPct?.toFloat(),
        outsideC = null,
        inverterC = hybrid.inverterCoolantC?.toFloat(),
        clock = clock,
        gear = if (live.speedKmh == null) "—" else if (speed < 1f) "P" else "D",
        connected = true,
        demo = false,
        profile = state.profile.displayName,
        audioAdvice = "—",
        rtaDb = emptyList(),
        targetDb = emptyList(),
        alerts = state.alerts.map {
            val severity = when (it.kind) {
                dev.is300h.obd.alerts.AlertKind.HV_TEMP, dev.is300h.obd.alerts.AlertKind.NEW_DTC -> "HIGH"
                else -> "WATCH"
            }
            dev.is300h.obd.lfa.ClusterAlert(severity, it.title, it.message)
        },
        warnBattery = state.alerts.any { it.kind == dev.is300h.obd.alerts.AlertKind.TWELVE_VOLT } ||
            ((live.controlModuleVoltage ?: hybrid.auxBatteryV)?.let { it < 12.1 } == true),
        warnCheckEngine = state.alerts.any { it.kind == dev.is300h.obd.alerts.AlertKind.NEW_DTC },
        warnCoolant = (live.coolantC ?: 0) >= 105,
    )
}

private fun demoReading(t: Float): ClusterReading {
    val phase = t % 16f
    val rpm: Float
    val speed: Float
    val kw: Float
    when {
        phase < 3f -> {
            rpm = 0f
            speed = 0f
            kw = 0f
        }
        phase < 6f -> {
            rpm = 0f
            speed = 18f + phase
            kw = 8f
        }
        phase < 11f -> {
            val u = (phase - 6f) / 5f
            rpm = 900f + 5000f * sin(u * Math.PI).toFloat()
            speed = 36f + 50f * u
            kw = 4f + 18f * u
        }
        else -> {
            rpm = 1400f
            speed = 62f
            kw = -12f
        }
    }
    return ClusterReading(
        rpm = rpm,
        speedKmh = speed,
        packKw = kw,
        gear = if (speed < 1f) "P" else "D",
        connected = true,
        demo = true,
    )
}

private fun deviceClock(): String {
    val now = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%02d:%02d",
        now.get(Calendar.HOUR_OF_DAY),
        now.get(Calendar.MINUTE),
    )
}
