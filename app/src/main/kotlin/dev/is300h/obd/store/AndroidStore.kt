package dev.is300h.obd.store

import android.content.Context
import android.content.SharedPreferences
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioSessionCodec
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthReportCodec
import dev.is300h.obd.trip.TripCodec
import dev.is300h.obd.trip.TripSummary
import java.io.File

/** Local files + SharedPreferences. No cloud sync. */
class AndroidStore(context: Context) {
    private val prefs = context.getSharedPreferences("obd", Context.MODE_PRIVATE)
    private val root = context.filesDir

    var profileId: String
        get() = prefs.getString("profile", "is300h_2019") ?: "is300h_2019"
        set(value) { prefs.edit().putString("profile", value).apply() }

    var autoStart: Boolean
        get() = prefs.getBoolean("autostart", false)
        set(value) { prefs.edit().putBoolean("autostart", value).apply() }

    /** New key on purpose: an "off" saved for the old optional cluster must not hide the new dial. */
    var lfaCluster: Boolean
        get() = prefs.getBoolean("open_on_dial", true)
        set(value) { prefs.edit().putBoolean("open_on_dial", value).apply() }

    var lfaSport: Boolean
        get() = prefs.getBoolean("lfa_sport", false)
        set(value) { prefs.edit().putBoolean("lfa_sport", value).apply() }

    var engineSound: Boolean
        get() = prefs.getBoolean("engine_sound", false)
        set(value) { prefs.edit().putBoolean("engine_sound", value).apply() }

    var engineVolume: Float
        get() = prefs.getFloat("engine_volume", 0.55f)
        set(value) { prefs.edit().putFloat("engine_volume", value).apply() }

    var engineParkedOnly: Boolean
        get() = prefs.getBoolean("engine_parked_only", true)
        set(value) { prefs.edit().putBoolean("engine_parked_only", value).apply() }

    var engineAllowDriving: Boolean
        get() = prefs.getBoolean("engine_allow_driving", false)
        set(value) { prefs.edit().putBoolean("engine_allow_driving", value).apply() }

    var engineGears: Boolean
        get() = prefs.getBoolean("engine_gears", true)
        set(value) { prefs.edit().putBoolean("engine_gears", value).apply() }

    var engineSyncAuto: Boolean
        get() = prefs.getBoolean("engine_sync_auto", true)
        set(value) { prefs.edit().putBoolean("engine_sync_auto", value).apply() }

    var engineSyncMs: Float
        get() = prefs.getFloat("engine_sync_ms", 200f)
        set(value) { prefs.edit().putFloat("engine_sync_ms", value).apply() }

    var engineIndex: Int
        get() = prefs.getInt("engine_index", -1)
        set(value) { prefs.edit().putInt("engine_index", value).apply() }

    var lastAdapterId: String?
        get() = prefs.getString("adapter_id", null)
        set(value) { prefs.edit().putString("adapter_id", value).apply() }

    var lastAdapterKind: String?
        get() = prefs.getString("adapter_kind", null)
        set(value) { prefs.edit().putString("adapter_kind", value).apply() }

    var lastAdapterAddress: String?
        get() = prefs.getString("adapter_address", null)
        set(value) { prefs.edit().putString("adapter_address", value).apply() }

    var lastAdapterName: String?
        get() = prefs.getString("adapter_name", null)
        set(value) { prefs.edit().putString("adapter_name", value).apply() }

    fun alertSettings(): AlertSettings = AlertSettings(
        hvTempC = prefs.getDecimal("alert_hv", 45f),
        twelveVoltLow = prefs.getDecimal("alert_12v", 12.0f),
        blockDeltaV = prefs.getDecimal("alert_delta", 0.30f),
        notifyNewDtcs = prefs.getBoolean("alert_dtc", true),
    )

    fun saveAlertSettings(s: AlertSettings) {
        prefs.edit()
            .putFloat("alert_hv", s.hvTempC.toFloat())
            .putFloat("alert_12v", s.twelveVoltLow.toFloat())
            .putFloat("alert_delta", s.blockDeltaV.toFloat())
            .putBoolean("alert_dtc", s.notifyNewDtcs)
            .apply()
    }

    fun fuelSettings(): FuelSettings = FuelSettings(
        pricePerLiterIls = prefs.getDecimal("fuel_price", FuelSettings.PLACEHOLDER_PRICE_ILS.toFloat()),
        priceIsPlaceholder = prefs.getBoolean("fuel_placeholder", true),
    )

    fun saveFuelPrice(price: Double) {
        prefs.edit()
            .putFloat("fuel_price", price.toFloat())
            .putBoolean("fuel_placeholder", false)
            .apply()
    }

    fun saveHealth(report: BatteryHealthReport) {
        val file = File(root, "health.csv")
        if (!file.exists()) file.writeText(HealthReportCodec.header() + "\n")
        file.appendText(HealthReportCodec.encode(report) + "\n")
    }

    fun loadHealth(): List<BatteryHealthReport> {
        val file = File(root, "health.csv")
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).mapNotNull { HealthReportCodec.decode(it) }
    }

    fun saveTrip(trip: TripSummary) {
        val file = File(root, "trips.csv")
        if (!file.exists()) file.writeText(TripCodec.header() + "\n")
        file.appendText(TripCodec.encode(trip) + "\n")
    }

    fun loadTrips(): List<TripSummary> {
        val file = File(root, "trips.csv")
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).mapNotNull { TripCodec.decode(it) }
    }

    var audioStage: String
        get() = prefs.getString("audio_stage", "STAGE1_HU") ?: "STAGE1_HU"
        set(value) { prefs.edit().putString("audio_stage", value).apply() }

    var audioCalibration: String
        get() = prefs.getString("audio_cal", "") ?: ""
        set(value) { prefs.edit().putString("audio_cal", value).apply() }

    fun saveAudio(measurement: AudioMeasurement) {
        val file = File(root, "audio.csv")
        if (!file.exists()) file.writeText(AudioSessionCodec.header() + "\n")
        file.appendText(AudioSessionCodec.encode(measurement) + "\n")
    }

    fun loadAudio(): List<AudioMeasurement> {
        val file = File(root, "audio.csv")
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).mapNotNull { AudioSessionCodec.decode(it) }
    }

    fun writeExport(name: String, body: String): File {
        val dir = File(root, "logs").apply { mkdirs() }
        return File(dir, name).also { it.writeText(body) }
    }
}

/** Float to Double through text: 0.3f.toDouble() is 0.30000001192092896, which users saw in the text fields. */
private fun SharedPreferences.getDecimal(key: String, default: Float): Double =
    getFloat(key, default).toString().toDouble()
