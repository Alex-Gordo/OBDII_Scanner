package dev.is300h.obd.runtime

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.service.AutoStartReceiver
import dev.is300h.obd.ui.waitingForCar
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowPowerManager

/** A trip goes on with the screen off and after a short loss of the link, also with auto-start off. */
@RunWith(RobolectricTestRunner::class)
class TripKeeperTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private var refuse = false
    private val adapters = FakeAdapters { FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019), refuse = refuse) }
    private val runtime = ObdRuntime(app, adapters, ::simulatedNow).also {
        app.runtime = it
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
    }
    private val state get() = runtime.state.value
    private val awake get() = ShadowPowerManager.getLatestWakeLock()?.isHeld == true

    private fun starts() = generateSequence { shadowOf(app).nextStartedService }.count()
    private fun stops() = generateSequence { shadowOf(app).nextStoppedService }.count()

    private fun connect() {
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        startService()
        assertNotNull(state.connectedName)
    }

    private fun loseLink() {
        refuse = true
        adapters.created.last().breakLink()
        runFor(500)
    }

    @Test
    fun aConnectedAdapterKeepsThePhoneAwake() {
        connect()
        assertFalse(state.autoStart)
        assertEquals(1, starts())
        runFor(10 * 60_000)
        assertTrue(awake)
        stops()
        runtime.disconnect()
        runFor(1_000)
        assertEquals(1, stops())
        assertFalse(awake)
    }

    @Test
    fun aShortLossOfTheLinkIsRepaired() {
        connect()
        stops()
        loseLink()
        assertTrue(state.linkLost && state.reconnecting && state.waitingForCar)
        runFor(5 * 60_000)
        assertTrue(awake)
        refuse = false
        runFor(35_000)
        assertNotNull(state.connectedName)
        assertFalse(state.reconnecting)
        assertEquals(0, stops())
        // The next loss gets the whole time again.
        loseLink()
        runFor(12 * 60_000)
        assertTrue(state.reconnecting)
    }

    @Test
    fun anAdapterThatStaysAwayEndsTheWait() {
        connect()
        stops()
        loseLink()
        runFor(TripKeeper.PATIENCE_MS + 60_000)
        assertFalse(state.reconnecting || state.waitingForCar)
        assertEquals(1, stops())
        assertFalse(awake)
        val tries = adapters.created.size
        runFor(10 * 60_000)
        assertEquals(tries, adapters.created.size)
        assertNull(state.connectedName)
    }

    @Test
    fun withAutoStartItGoesOnTryingButLetsThePhoneSleep() {
        runtime.setAutoStart(true)
        connect()
        loseLink()
        runFor(TripKeeper.PATIENCE_MS + 60_000)
        assertFalse(awake)
        assertTrue(state.reconnecting)
        refuse = false
        runFor(35_000)
        assertNotNull(state.connectedName)
        assertTrue(awake)
    }

    @Test
    fun theLockEndsWhenTheCarStaysOff() {
        connect()
        adapters.created.single().car.unreachableCar = true
        runFor(60_000)
        assertTrue(state.carOff && awake)
        runFor(TripKeeper.PATIENCE_MS)
        assertFalse(awake)
        adapters.created.single().car.unreachableCar = false
        runFor(40_000)
        assertFalse(state.carOff)
        assertTrue(awake)
    }

    @Test
    fun theDemoNeedsNoService() {
        runtime.connectMock()
        runFor(60_000)
        assertEquals(0, starts())
        assertFalse(awake)
    }

    @Test
    fun switchingAutoStartOffLeavesTheTripAlone() {
        connect()
        runtime.setAutoStart(true)
        stops()
        runtime.setAutoStart(false)
        assertEquals(0, stops())
        assertTrue(awake)
    }

    @Test
    fun switchingAutoStartOffWhileTheLinkIsLostStopsTheAttempts() {
        runtime.setAutoStart(true)
        connect()
        loseLink()
        runtime.setAutoStart(false)
        assertEquals("Adapter link lost", state.status)
        assertFalse(state.reconnecting || awake)
    }

    @Test
    fun aBluetoothDropDoesNotEndTheServiceOfATrip() {
        runtime.setAutoStart(true)
        connect()
        stops()
        val gone = Intent(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        AutoStartReceiver().onReceive(app, gone)
        assertEquals(0, stops())
    }

    @Test
    fun codesAreReadOnceAMinute() {
        connect()
        runFor(60_000)
        val adapter = adapters.created.single()
        adapter.sent.clear()
        runFor(5 * 60_000)
        assertTrue("${adapter.sent.count { it == "03" }}", adapter.sent.count { it == "03" } in 4..5)
    }
}
