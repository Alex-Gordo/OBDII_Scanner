package dev.is300h.obd.store

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.alerts.AlertSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** The keys and defaults here are on users' phones. Changing one loses a saved setting. */
@RunWith(RobolectricTestRunner::class)
class AndroidStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("obd", Context.MODE_PRIVATE)
    private val store = AndroidStore(context)

    @Test
    fun aNewInstallGetsTheDefaults() {
        prefs.edit().clear().commit()
        val flags = with(store) {
            listOf(autoStart, lfaCluster, lfaSport, engineSound, engineParkedOnly, engineAllowDriving, engineGears, engineSyncAuto)
        }
        assertEquals(listOf(false, true, false, false, false, true, true, true), flags)
        assertEquals(listOf(0.55f, 200f), listOf(store.engineVolume, store.engineSyncMs))
        assertEquals(-1, store.engineIndex)
        assertEquals(listOf("is300h_2019", "STAGE1_HU", ""), listOf(store.profileId, store.audioStage, store.audioCalibration))
        val adapter = with(store) { listOf(lastAdapterId, lastAdapterKind, lastAdapterAddress, lastAdapterName) }
        assertEquals(List(4) { null }, adapter)
        assertEquals(AlertSettings(45.0, 12.0, 0.3, true), store.alertSettings())
        assertTrue(store.fuelSettings().priceIsPlaceholder)
    }

    @Test
    fun anEngineSavedBeforeTheLfaStyleOneDoesNotHideIt() {
        prefs.edit().clear().putInt("engine_index", 2).commit()
        assertEquals(-1, store.engineIndex)
    }

    @Test
    fun settingsKeepTheirKeys() {
        prefs.edit().clear().commit()
        with(store) {
            profileId = "a"; autoStart = true; lfaCluster = false; lfaSport = true; dialInfo = "FUEL"
            engineSound = true; engineVolume = 0.1f; engineParkedOnly = false; engineAllowDriving = true
            engineGears = false; engineSyncAuto = false; engineSyncMs = 90f; engineIndex = 3
            lastAdapterId = "id"; lastAdapterKind = "BLE"; lastAdapterAddress = "addr"; lastAdapterName = "name"
            audioStage = "s"; audioCalibration = "c"
            saveAlertSettings(AlertSettings(50.0, 11.5, 0.4, false))
            saveFuelPrice(7.5)
        }
        val expected = mapOf(
            "profile" to "a", "autostart" to true, "open_on_dial" to false, "lfa_sport" to true, "dial_info" to "FUEL",
            "engine_sound" to true, "engine_volume" to 0.1f, "engine_parked_only" to false,
            "engine_allow_driving" to true, "engine_gears" to false, "engine_sync_auto" to false,
            "engine_sync_ms" to 90f, "engine_choice" to 3, "adapter_id" to "id", "adapter_kind" to "BLE",
            "adapter_address" to "addr", "adapter_name" to "name", "audio_stage" to "s", "audio_cal" to "c",
            "alert_hv" to 50f, "alert_12v" to 11.5f, "alert_delta" to 0.4f, "alert_dtc" to false,
            "fuel_price" to 7.5f, "fuel_placeholder" to false,
        )
        assertEquals(expected, prefs.all)
        store.lastAdapterId = null
        assertNull(store.lastAdapterId)
    }

    @Test
    fun exportsGoToTheLogsFolder() {
        val file = store.writeExport("log.txt", "body")
        assertEquals(File(context.filesDir, "logs/log.txt"), file)
        assertEquals("body", file.readText())
    }
}
