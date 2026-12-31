package dev.is300h.obd.runtime

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.stats.SampleTrips
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saving to a file that the user picked, and restoring from it, as the buttons in Settings do. */
@RunWith(RobolectricTestRunner::class)
class BackupControlTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private fun start() = ObdRuntime(app, FakeAdapters(), ::simulatedNow).also { app.runtime = it }
    private var runtime = start()
    private val state get() = runtime.state.value
    private val file = File(app.cacheDir, "backup.txt")
    private val trips = SampleTrips.before(1_798_761_600_000, "is300h_2019")

    /** The file is read and written on another thread, so real time has to pass too. */
    private fun note(work: () -> Unit): String {
        work()
        repeat(300) {
            if (state.backupNote != "Working…") return state.backupNote!!
            Thread.sleep(10)
            runFor(1)
        }
        throw AssertionError("Still working")
    }

    private fun save() = note { runtime.backup.save(Uri.fromFile(file)) }
    private fun restore() = note { runtime.backup.restore(Uri.fromFile(file)) }

    private fun fillAndSave() {
        trips.forEach(runtime.store::saveTrip)
        runtime.setProfile(VehicleProfiles.ES_300H_2019.id)
        runtime.display.setLfaSport(true)
        runtime.engineSettings.setEngineAllowDriving(false)
        assertEquals("Backup saved: ${trips.size} trips and your settings.", save())
    }

    private fun reinstall() {
        app.getSharedPreferences("obd", 0).edit().clear().commit()
        app.filesDir.listFiles()!!.forEach { it.deleteRecursively() }
        runtime = start()
        assertTrue(state.trips.isEmpty() && !state.lfaSport)
    }

    @Test
    fun aNewInstallShowsTheOldTripsAndSettingsAtOnce() {
        file.writeText("x".repeat(200_000)) // A longer file that is written over must not leave its end.
        fillAndSave()
        assertTrue(file.readText().endsWith("[end]\n"))
        reinstall()
        assertEquals("Restored ${trips.size} trips and your settings.", restore())
        assertEquals(trips.map { it.id }, state.trips.map { it.id })
        assertEquals(VehicleProfiles.ES_300H_2019, state.profile)
        assertTrue(state.lfaSport && state.engineParkedOnly && !state.engineAllowDriving)
        assertTrue("already here" in restore())
        assertEquals(trips.size, state.trips.size)
    }

    @Test
    fun nothingIsRestoredWhileAnAdapterIsConnected() {
        fillAndSave()
        reinstall()
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        assertTrue("Disconnect" in restore())
        assertTrue(state.trips.isEmpty())
        assertFalse(state.lfaSport)
        runtime.disconnect()
        runFor(1_000)
        assertTrue("Restored" in restore())
    }

    @Test
    fun aWrongACutOffAndAMissingFileAreExplained() {
        file.writeText("Buy milk")
        assertEquals("This file is not a backup of this app.", restore())
        fillAndSave()
        file.writeText(file.readText().dropLast(200))
        reinstall()
        assertTrue("The end of the file is missing" in restore())
        assertTrue(state.trips.size in 1 until trips.size)
        file.writeText("OBDII Scanner backup 9\n")
        assertTrue("newer version" in restore())
        file.delete()
        assertTrue(restore().startsWith("The backup could not be restored"))
        assertTrue(note { runtime.backup.save(Uri.fromFile(File(app.cacheDir, "no/such/folder.txt"))) }.startsWith("The backup could not be saved"))
    }
}
