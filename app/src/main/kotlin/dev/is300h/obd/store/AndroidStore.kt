package dev.is300h.obd.store

import android.content.Context
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioSessionCodec
import dev.is300h.obd.audio.SpeakerDelay
import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.battery.RestingVoltageCodec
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

    var profileId by prefs.string("profile", "is300h_2019")
    var autoStart by prefs.boolean("autostart", false)

    /** New key on purpose: an "off" saved for the old optional cluster must not hide the new dial. */
    var lfaCluster by prefs.boolean("open_on_dial", true)
    var keepScreenOn by prefs.boolean("keep_screen_on", true)
    var lfaSport by prefs.boolean("lfa_sport", false)
    var dialInfo by prefs.string("dial_info", "TRIP")

    var engineSound by prefs.boolean("engine_sound", false)
    var engineVolume by prefs.float("engine_volume", 0.55f)
    var engineParkedOnly by prefs.boolean("engine_parked_only", false)
    var engineAllowDriving by prefs.boolean("engine_allow_driving", true)
    var engineGears by prefs.boolean("engine_gears", true)
    var engineSyncAuto by prefs.boolean("engine_sync_auto", true)
    var engineSyncMs by prefs.float("engine_sync_ms", 200f)
    var engineIndex by prefs.int("engine_choice", -1) // New key: an engine saved before the LFA-style V10 must not hide it.

    private var speakerDelayOutput by prefs.optionalString("speaker_delay_output")
    private var speakerDelayMs by prefs.float("speaker_delay_ms", 0f)

    /** From the speaker check, for the one Bluetooth output it was measured on. */
    var speakerDelay: SpeakerDelay?
        get() = speakerDelayOutput?.let { SpeakerDelay(it, speakerDelayMs) }
        set(value) {
            speakerDelayOutput = value?.output
            speakerDelayMs = value?.ms ?: 0f
        }

    var lastAdapterId by prefs.optionalString("adapter_id")
    var lastAdapterKind by prefs.optionalString("adapter_kind")
    var lastAdapterAddress by prefs.optionalString("adapter_address")
    var lastAdapterName by prefs.optionalString("adapter_name")

    var audioStage by prefs.string("audio_stage", "STAGE1_HU")
    var audioCalibration by prefs.string("audio_cal", "")

    private val health = CsvFile(
        File(root, "health.csv"), HealthReportCodec::header, HealthReportCodec::encode, HealthReportCodec::decode,
    )
    private val trips = CsvFile(File(root, "trips.csv"), TripCodec::header, TripCodec::encode, TripCodec::decode)
    private val running = RunningTrip(File(root, "trip_running.csv"), trips)
    private val audio = CsvFile(
        File(root, "audio.csv"), AudioSessionCodec::header, AudioSessionCodec::encode, AudioSessionCodec::decode,
    )
    private val resting = CsvFile(
        File(root, "battery12v.csv"), RestingVoltageCodec::header, RestingVoltageCodec::encode, RestingVoltageCodec::decode,
    )

    internal val backup = StoreBackup(
        SettingsBackup(prefs),
        listOf(
            BackupList("trips", "trip", "trips", trips, { it.startedMs }, { it.id }),
            BackupList("health", "battery test", "battery tests", health, { it.timestampMs }, { it.id }),
            BackupList("battery12v", "12 V reading", "12 V readings", resting, { it.timestampMs }, { it.timestampMs to it.profileId }),
            BackupList("audio", "sound measurement", "sound measurements", audio, { it.timestampMs }, { it.id }),
        ),
    )

    fun saveResting(reading: RestingVoltage) = resting.append(reading)
    fun loadResting(): List<RestingVoltage> = resting.load()
    fun saveHealth(report: BatteryHealthReport) = health.append(report)
    fun loadHealth(): List<BatteryHealthReport> = health.load()
    fun saveTrip(trip: TripSummary) = running.finish(trip)
    fun saveRunningTrip(trip: TripSummary) = running.save(trip)
    fun dropRunningTrip() = running.drop()
    fun recoverTrip() = running.recover()
    fun loadTrips(): List<TripSummary> = trips.load()
    fun saveAudio(measurement: AudioMeasurement) = audio.append(measurement)
    fun loadAudio(): List<AudioMeasurement> = audio.load()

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

    fun writeExport(name: String, body: String): File {
        val dir = File(root, "logs").apply { mkdirs() }
        return File(dir, name).also { it.writeText(body) }
    }
}
