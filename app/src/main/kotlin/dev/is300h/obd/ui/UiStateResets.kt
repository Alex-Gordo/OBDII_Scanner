package dev.is300h.obd.ui

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/** Drop readings that are only true while the adapter is answering. */
internal fun ObdUiState.withoutLiveReadings(): ObdUiState = copy(
    live = Mode01Decoder.LiveSample(),
    hybrid = HybridSnapshot(),
    carOff = false,
    checks = checks.copy(sensors = checks.sensors.withoutValues()),
)

/** The first screen after a car is connected. */
internal fun ObdUiState.homeScreen(): AppScreen = if (profile.hybridSupported) AppScreen.OVERVIEW else AppScreen.SENSORS

/** Start a connection clean, so demo or previous-car data cannot carry over. */
internal fun ObdUiState.forNewConnection(): ObdUiState = withoutLiveReadings().copy(
    lastHealth = lastHealth?.takeUnless { it.demo },
    usedCar = usedCar?.takeUnless { it.demo },
    lastDtcs = emptyList(),
    dtcsIncomplete = false,
    alerts = emptyList(),
    checks = CarChecks(resting = checks.resting, carTest = checks.carTest),
    tripLive = null,
    voltageTrend = dev.is300h.obd.pid.VoltageTrendSnapshot(emptyList(), null, null, null, null),
)
