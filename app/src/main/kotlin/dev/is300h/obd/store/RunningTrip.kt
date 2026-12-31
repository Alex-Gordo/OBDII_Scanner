package dev.is300h.obd.store

import android.util.AtomicFile
import dev.is300h.obd.trip.TripCodec
import dev.is300h.obd.trip.TripSummary
import java.io.File

/**
 * The trip that is still going on, saved again and again. Android can end the app at any moment
 * without telling it, and the trip would be lost otherwise.
 */
internal class RunningTrip(file: File, private val trips: CsvFile<TripSummary>) {
    private val file = AtomicFile(file)

    /** Replaces the last copy in one step, so a crash in the middle leaves that one intact. */
    fun save(trip: TripSummary) {
        val out = file.startWrite()
        try {
            out.write(TripCodec.encode(trip).encodeToByteArray())
            file.finishWrite(out)
        } catch (t: Throwable) {
            file.failWrite(out)
            throw t
        }
    }

    fun finish(trip: TripSummary) {
        trips.append(trip)
        file.delete()
    }

    fun drop() = file.delete()

    /** Move a trip that never ended to the saved ones. The app can also end right after [finish] saved it. */
    fun recover() {
        val trip = runCatching { TripCodec.decode(file.readFully().decodeToString()) }.getOrNull()
        if (trip != null && trips.load().none { it.id == trip.id }) trips.append(trip)
        file.delete()
    }
}
