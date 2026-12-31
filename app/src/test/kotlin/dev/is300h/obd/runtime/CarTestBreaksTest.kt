package dev.is300h.obd.runtime

import android.bluetooth.BluetoothDevice
import android.content.Intent
import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.service.AutoStartReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowBluetoothDevice

/** A recording while the link breaks, the car sleeps, or the demo takes over. */
@RunWith(RobolectricTestRunner::class)
internal class CarTestBreaksTest : CarTestRig() {
    @Test
    fun aLongAbsenceOfTheAdapterIsNotTheSilenceOfTheCar() {
        record()
        refuse = true
        asleep = true
        adapters.created[0].breakLink()
        runFor(CarTestControl.PATIENCE_MS - 40_000)
        refuse = false
        runFor(35_000)
        assertFalse(test.linkLost)
        runFor(120_000)
        assertTrue(test.running)
        adapters.created.last().breakLink()
        runFor(CarTestControl.PATIENCE_MS)
        assertEquals("a second break gives no new five minutes", CarTestEnd.QUIET.text, test.ended)
    }

    @Test
    fun aTestThatBeginsWhileTheDemoTakesOverHoldsNoDemoData() {
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        runtime.connectMock()
        runtime.carTest.start()
        runFor(20_000)
        assertFalse(test.running)
        assertFalse(test.saved.any { !it.demo && "010D" in it.file.readText() })
    }

    @Test
    fun aLostAdapterStopsTheServiceOnlyWithoutARecordingOrATrip() {
        runtime.setAutoStart(true)
        record()
        startService()
        val lost = Intent(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            .putExtra(BluetoothDevice.EXTRA_DEVICE, ShadowBluetoothDevice.newInstance(VEEPEAK.address))
        AutoStartReceiver().onReceive(app, lost)
        assertNull(shadowOf(app).nextStoppedService)
        runtime.carTest.stop()
        AutoStartReceiver().onReceive(app, lost)
        assertNull("the trip goes on", shadowOf(app).nextStoppedService)
        runtime.disconnect()
        generateSequence { shadowOf(app).nextStoppedService }.count()
        AutoStartReceiver().onReceive(app, lost)
        assertTrue(shadowOf(app).nextStoppedService != null)
    }

    @Test
    fun theNotificationSaysToDriveOnlyWhenTheCarAnswers() {
        asleep = true
        runtime.connectDevice(VEEPEAK)
        runFor(5_000)
        runtime.carTest.start()
        runFor(3_000)
        assertEquals("No answer from the car. Is it in READY?", runtime.carTest.notice)
        adapters.created[0].car.unreachableCar = false
        runFor(20_000)
        assertEquals("Recording the car test.", runtime.carTest.notice)
        adapters.created[0].breakLink()
        runFor(100)
        assertTrue("out of reach" in runtime.carTest.notice!!)
    }
}
