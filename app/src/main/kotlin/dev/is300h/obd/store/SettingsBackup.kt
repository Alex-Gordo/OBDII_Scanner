package dev.is300h.obd.store

import android.content.SharedPreferences
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.EngineSoundSync
import dev.is300h.obd.audio.NativeEngineSound
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.vehicle.VehicleProfiles

/**
 * The settings that go into a backup file. Each rule reads a saved text back, and gives null for a value that this app
 * cannot use. The adapter and auto-start stay out: they belong to one phone, and a new install first needs its permissions.
 * So does the delay of the car speakers, which the speaker check measures anew.
 */
internal class SettingsBackup(private val prefs: SharedPreferences) {
    private val flag: (String) -> Any? = String::toBooleanStrictOrNull
    private val positive = number { it > 0 }

    private val rules: Map<String, (String) -> Any?> = mapOf(
        "profile" to { id -> id.takeIf { VehicleProfiles.ALL.any { it.id == id } } },
        "open_on_dial" to flag,
        "keep_screen_on" to flag,
        "lfa_sport" to flag,
        "dial_info" to { name -> name.takeIf { InfoPage.entries.any { it.name == name } } },
        "engine_sound" to flag,
        "engine_volume" to number { it in 0f..1f },
        "engine_allow_driving" to flag,
        "engine_gears" to flag,
        "engine_sync_auto" to flag,
        "engine_sync_ms" to number { it in 0f..EngineSoundSync.MAX_LATENCY_MS },
        "engine_choice" to { text -> text.toIntOrNull()?.takeIf { it in NativeEngineSound.engineNames.indices } },
        "audio_stage" to { name -> name.takeIf { AudioStage.entries.any { it.name == name } } },
        "audio_cal" to { it },
        "alert_hv" to positive,
        "alert_12v" to positive,
        "alert_delta" to positive,
        "fuel_price" to positive,
        "fuel_placeholder" to flag,
    )

    fun read(): Map<String, String?> = rules.keys.associateWith { prefs.all[it]?.toString() }

    /** A setting that is missing in [saved], or that this app cannot use, stays as it is on this phone. */
    fun write(saved: Map<String, String?>) {
        val edit = prefs.edit()
        for ((key, rule) in rules) {
            if (key !in saved) continue
            when (val value = saved[key]?.let { rule(it) ?: continue }) {
                null -> edit.remove(key)
                is Boolean -> edit.putBoolean(key, value)
                is Float -> edit.putFloat(key, value)
                is Int -> edit.putInt(key, value)
                is String -> edit.putString(key, value)
            }
        }
        edit.apply()
    }

    private fun number(fits: (Float) -> Boolean): (String) -> Any? = { text -> text.toFloatOrNull()?.takeIf { it.isFinite() && fits(it) } }
}
