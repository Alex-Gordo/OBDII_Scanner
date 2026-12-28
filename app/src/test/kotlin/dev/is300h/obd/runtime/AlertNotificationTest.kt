package dev.is300h.obd.runtime

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AlertNotificationTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private val manager = app.getSystemService(NotificationManager::class.java)

    private fun shown(): List<Notification> {
        return shadowOf(manager).allNotifications.filter { it.channelId in ALERT_CHANNELS }
    }

    @Test
    fun theDemoCarsCodeSaysItIsADemo() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val runtime = ObdRuntime(app)
        runtime.connectMock()
        runFor(30_000)
        val code = shown().single { "P0420" in it.extras.getString(Notification.EXTRA_TITLE).orEmpty() }
        assertTrue(code.extras.getString(Notification.EXTRA_TITLE)!!.startsWith("DEMO: "))
        assertTrue(code.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("not your car"))
        assertTrue(shown().all { it.extras.getString(Notification.EXTRA_TITLE)!!.startsWith("DEMO: ") })
        runtime.disconnect()
    }

    private fun shown(event: AlertEvent, helper: NotificationHelper): Notification {
        helper.notifyAlert(event)
        return shadowOf(manager).allNotifications.last { it.extras.getString(Notification.EXTRA_TITLE) == event.title }
    }

    private fun silent(notification: Notification) = notification.groupAlertBehavior != Notification.GROUP_ALERT_ALL

    @Test
    fun urgentProblemsPopUpAndRemindEveryFiveMinutes() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val helper = NotificationHelper(app)
        fun hot(ms: Long) = AlertEvent(AlertKind.HV_TEMP, "Hybrid battery overheating", "$ms", ms, urgent = true)
        val first = shown(hot(0), helper)
        assertEquals(NotificationHelper.CHANNEL_URGENT, first.channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel(first.channelId).importance)
        assertFalse(silent(first))
        assertTrue(silent(shown(hot(60_000), helper)))
        assertFalse(silent(shown(hot(5 * 60_000), helper)))
        helper.reset()
        assertFalse("a new connection starts over", silent(shown(hot(5 * 60_000 + 1), helper)))
    }

    @Test
    fun aHotEngineReachesThePhoneWithWhatToDo() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationHelper(app).notifyAlert(AlertEvent(AlertKind.COOLANT, "Engine coolant hot", "Reading 108 °C.", 1L))
        val shown = shown().single()
        assertEquals("Engine coolant hot", shown.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(shown.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("stop somewhere safe"))
    }

    private companion object {
        val ALERT_CHANNELS = setOf(NotificationHelper.CHANNEL_ALERTS, NotificationHelper.CHANNEL_URGENT)
    }
}
