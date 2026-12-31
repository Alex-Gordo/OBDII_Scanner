package dev.is300h.obd.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The parts of the app that each round of readings feeds or depends on. */
internal class PollParts(
    val engine: EngineSoundControl,
    val health: HealthTestControl,
    val trips: TripControl,
    val alerts: AlertControl,
    val log: SessionLog,
    val faults: FaultControl,
    val selfTests: SelfTestControl,
    val carTest: CarTestControl,
    val reports: ReportControl,
    val resting: RestingVoltageControl,
)

/** Reads the car over and over while an adapter is connected. */
internal class PollLoop(private val core: RuntimeCore, private val parts: PollParts) {
    private var job: Job? = null

    fun start() {
        stop()
        job = core.scope.launch {
            val session = core.link.session ?: return@launch
            val cycle = PollCycle(core, session, parts)
            while (isActive) {
                try {
                    cycle.read()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (t: Throwable) {
                    cycle.failed(t)
                }
                cycle.waitWhileCarIsOff()
                cycle.pause()
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
