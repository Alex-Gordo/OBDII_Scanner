package dev.is300h.obd.runtime

import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saved settings read back as typed and do not disturb a running session. */
@RunWith(RobolectricTestRunner::class)
class SettingsEffectTest {
    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()

    private fun runtime(car: MockObdTransport = MockObdTransport(VehicleProfiles.IS_300H_2019)) =
        ObdRuntime(app, FakeAdapters { FakeAdapter(car) }, ::simulatedNow)

    @Test
    fun changingAThresholdDoesNotRepeatOldCodes() {
        val runtime = runtime(MockObdTransport(VehicleProfiles.GENERIC, storedCodes = listOf(0x0420)))
        runtime.setProfile(VehicleProfiles.GENERIC.id)
        runtime.connectDevice(VEEPEAK)
        runFor(30_000)
        fun codeAlerts() = runtime.state.value.alerts.count { it.kind == AlertKind.NEW_DTC }
        assertEquals(1, codeAlerts())
        runtime.alerts.save(runtime.state.value.alertSettings.copy(twelveVoltLow = 11.5))
        runFor(30_000)
        assertEquals(1, codeAlerts())
    }

    @Test
    fun savedDecimalsReadBackAsTyped() {
        val store = runtime().store
        assertEquals(0.3, store.alertSettings().blockDeltaV, 0.0)
        store.saveFuelPrice(7.35)
        assertEquals(7.35, store.fuelSettings().pricePerLiterIls, 0.0)
        assertFalse(store.fuelSettings().priceIsPlaceholder)
    }

    /** The advice on screen has to follow the choice, not only the next measurement. */
    @Test
    fun anotherTargetSoundChangesTheAdviceOnScreen() {
        val runtime = runtime()
        runtime.setAudio(TargetCurveKind.ROCK_METAL)
        runtime.cabinAdvice.runAudioDemo()
        val rock = runtime.state.value.audioCurrent!!
        runtime.setAudio(TargetCurveKind.FLAT)
        val flat = runtime.state.value.audioCurrent!!
        assertEquals(TargetCurveKind.FLAT, flat.target)
        assertEquals(rock.bands, flat.bands)
        assertNotEquals(rock.tone, flat.tone)
        assertTrue(flat.tone.summary() in runtime.state.value.audioStatus)
    }

    @Test
    fun anotherTargetSoundChangesTheDspFilters() {
        val runtime = runtime()
        runtime.cabin.setAudioStage(AudioStage.STAGE3_DSP)
        runtime.cabin.setAudioDspMode(true)
        runtime.cabinAdvice.runAudioDemo()
        val rock = runtime.state.value.audioDspText
        runtime.setAudio(TargetCurveKind.FLAT)
        assertNotEquals(rock, runtime.state.value.audioDspText)
    }

    private fun ObdRuntime.setAudio(target: TargetCurveKind) = cabin.setAudioTarget(target)
}
