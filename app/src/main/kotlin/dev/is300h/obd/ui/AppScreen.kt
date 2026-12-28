package dev.is300h.obd.ui

import dev.is300h.obd.lfa.LfaIcon

/** Every page besides the dial. The first six have a tab, the others are tools. */
enum class AppScreen(val title: String, val icon: LfaIcon) {
    CONNECT("Connect", LfaIcon.LINK),
    DASHBOARD("Live data", LfaIcon.GAUGE),
    OVERVIEW("Hybrid system", LfaIcon.HYBRID),
    HYBRID("Hybrid battery", LfaIcon.HV_BATTERY),
    TRIP("Trip and fuel", LfaIcon.TRIP),
    MORE("Tools", LfaIcon.TOOLS),
    TERMINAL("Raw terminal", LfaIcon.TERMINAL),
    LOG("CSV session log", LfaIcon.LOG),
    HEALTH("Battery health test", LfaIcon.HV_BATTERY),
    USEDCAR("Used-car check", LfaIcon.CAR),
    EXPLORER("CAN / PID explorer", LfaIcon.SEARCH),
    ALERTS("Alerts and thresholds", LfaIcon.ALERT),
    FAULTS("Why is the light on?", LfaIcon.ENGINE),
    BATTERY12V("12 V battery", LfaIcon.CAR_BATTERY),
    SELFTESTS("Early engine warnings", LfaIcon.PULSE),
    SETTINGS("Settings", LfaIcon.SETTINGS),
    AUDIO("Car audio tuning", LfaIcon.MUSIC),
    STATS("Statistics", LfaIcon.CHART),
    SENSORS("All sensors", LfaIcon.SENSORS),
    CARTEST("Test my car", LfaIcon.CHECKLIST),
    ;

    val isTool: Boolean get() = this >= TERMINAL
}
