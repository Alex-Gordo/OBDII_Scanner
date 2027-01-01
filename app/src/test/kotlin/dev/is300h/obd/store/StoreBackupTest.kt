package dev.is300h.obd.store

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.audio.AudioSessionCodec
import dev.is300h.obd.backup.BackupFile
import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.health.HealthReportCodec
import dev.is300h.obd.stats.SampleTrips
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** A backup must bring everything back after an uninstall, and must not harm what a phone already has. */
@RunWith(RobolectricTestRunner::class)
class StoreBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("obd", Context.MODE_PRIVATE)
    private val store = AndroidStore(context)
    private val trips = SampleTrips.before(1_798_761_600_000, "is300h_2019")
    private val report = HealthReportCodec.decode("h1,5,is300h_2019,88,7.9,8.0,0.1,7.7,7.9,0.2,0.1,7.9;8.0,7.7;7.9,ok")!!

    private fun uninstall() {
        prefs.edit().clear().commit()
        context.filesDir.listFiles()!!.forEach { it.deleteRecursively() }
    }

    /** What a file with the backup would give back. */
    private fun backup() = BackupFile.parse(store.backup.read().text(1))!!

    @Test
    fun everythingComesBackAfterAnUninstall() {
        trips.forEach(store::saveTrip)
        store.saveHealth(report)
        store.saveResting(RestingVoltage(7, "is300h_2019", 12.5))
        store.saveAudio(AudioSessionCodec.decode("Seat; left,9,is300h_2019,CAR_HOUSE,100.0:-3.00;1000.0:0.00,0,0,0,,,0,0,")!!)
        store.saveAlertSettings(AlertSettings(50.0, 11.5, 0.4))
        store.saveFuelPrice(7.35)
        store.keepScreenOn = false
        store.audioCalibration = "20 -1.5\n40 0"
        val before = listOf(store.loadTrips(), store.loadHealth(), store.loadResting(), store.loadAudio(), prefs.all)
        val file = backup()
        uninstall()
        assertTrue(store.loadTrips().isEmpty())
        val added = store.backup.restore(file)
        assertEquals(before, listOf(store.loadTrips(), store.loadHealth(), store.loadResting(), store.loadAudio(), prefs.all))
        assertEquals(listOf("${trips.size} trips", "1 battery test", "1 12 V reading", "1 sound measurement"), added)
        assertEquals("a second time adds nothing", emptyList<String>(), store.backup.restore(file))
        assertEquals(trips.size, store.loadTrips().size)
    }

    @Test
    fun tripsOfThisPhoneStayAndTheOrderIsByTime() {
        trips.dropLast(1).forEach(store::saveTrip)
        val file = backup()
        uninstall()
        store.saveTrip(trips.last())
        store.backup.restore(file)
        assertEquals(trips.map { it.id }, store.loadTrips().map { it.id })
    }

    @Test
    fun brokenLinesAndValuesAreLeftOut() {
        store.saveTrip(trips.first())
        val good = store.backup.read().lists.getValue("trips").single()
        val cells = good.split(',').toMutableList().also { it[0] = "other"; it[5] = "NaN" }
        val settings = mapOf("engine_volume" to "7", "fuel_price" to "NaN", "profile" to "tesla", "lfa_sport" to "true", "adapter_address" to "x")
        store.engineVolume = 0.3f
        store.backup.restore(BackupFile(settings, mapOf("trips" to listOf("rubbish", cells.joinToString(","), good))))
        assertEquals(1, store.loadTrips().size)
        assertEquals(mapOf("engine_volume" to 0.3f, "lfa_sport" to true), prefs.all)
    }

    @Test
    fun aSettingThatWasNeverChangedGoesBackToItsDefault() {
        val file = backup()
        store.lfaSport = true
        store.lastAdapterAddress = "stays"
        store.backup.restore(file)
        assertFalse(store.lfaSport)
        assertEquals("stays", store.lastAdapterAddress)
    }

    /** A setting or list that is added later must not be forgotten here. */
    @Test
    fun everySettingAndListIsInTheBackup() {
        val source = File("src/main/kotlin/dev/is300h/obd/store/AndroidStore.kt").readText()
        val keys = Regex("""(?:prefs\.\w+|put(?:Float|Boolean))\("(\w+)"""").findAll(source).map { it.groupValues[1] }.toSet()
        val left = setOf("autostart", "adapter_id", "adapter_kind", "adapter_address", "adapter_name", "speaker_delay_output", "speaker_delay_ms")
        assertEquals(keys - left, store.backup.read().settings.keys)
        val files = Regex("""File\(root, "(\w+)\.csv"\)""").findAll(source).map { it.groupValues[1] }.toSet()
        assertEquals(files - "trip_running", store.backup.read().lists.keys)
    }
}
