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
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AlertNotificationTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    @Test
    fun aHotEngineReachesThePhoneWithWhatToDo() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationHelper(app).notifyAlert(AlertEvent(AlertKind.COOLANT, "Engine coolant hot", "Reading 108 °C.", 1L))
        val manager = app.getSystemService(NotificationManager::class.java)
        val shown = shadowOf(manager).allNotifications.single { it.channelId == NotificationHelper.CHANNEL_ALERTS }
        assertEquals("Engine coolant hot", shown.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(shown.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("stop somewhere safe"))
    }
}
