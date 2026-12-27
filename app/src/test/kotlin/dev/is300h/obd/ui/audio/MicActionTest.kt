package dev.is300h.obd.ui.audio

import android.Manifest
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** A live measurement starts only with the microphone permission, and it is the one that was asked for. */
@RunWith(RobolectricTestRunner::class)
class MicActionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    /** Answers each permission request with [granted]. */
    private fun micAction(granted: Boolean): (() -> Unit) -> Unit {
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    events += "asked"
                    dispatchResult(requestCode, granted)
                }
            }
        }
        lateinit var withMic: (() -> Unit) -> Unit
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                withMic = rememberMicAction { events += "denied" }
            }
        }
        compose.waitForIdle()
        return { action -> compose.runOnIdle { withMic(action) } }
    }

    @Test
    fun runsTheRequestedActionOnceThePermissionIsGiven() {
        val withMic = micAction(granted = true)
        withMic { events += "polarity" }
        withMic { events += "rattle" }
        assertEquals(listOf("asked", "polarity", "asked", "rattle"), events)
    }

    @Test
    fun doesNotRunTheActionWhenThePermissionIsRefused() {
        micAction(granted = false).invoke { events += "tone" }
        assertEquals(listOf("asked", "denied"), events)
    }

    @Test
    fun doesNotAskAgainWithThePermission() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        micAction(granted = false).invoke { events += "tone" }
        assertEquals(listOf("tone"), events)
    }
}
