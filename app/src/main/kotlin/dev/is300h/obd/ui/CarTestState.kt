package dev.is300h.obd.ui

import dev.is300h.obd.cartest.CarTestStep
import dev.is300h.obd.cartest.ProbeResult
import dev.is300h.obd.store.SavedCarTest

/** What the "Test my car" page shows. */
data class CarTestState(
    val running: Boolean = false,
    val step: CarTestStep = CarTestStep.NO_CAR,
    /** The adapter is out of reach, and the app tries to get it back. */
    val linkLost: Boolean = false,
    val demo: Boolean = false,
    val carName: String = "",
    val startedMs: Long = 0,
    val elapsedMs: Long = 0,
    /** Questions that were not asked yet. */
    val left: Int = 0,
    /** The questions that are left need a faster adapter. */
    val tooSlow: Boolean = false,
    /** Replies with data in the recording. */
    val recorded: Int = 0,
    val results: List<ProbeResult> = emptyList(),
    /** Why the last test ended. */
    val ended: String? = null,
    val saved: List<SavedCarTest> = emptyList(),
)
