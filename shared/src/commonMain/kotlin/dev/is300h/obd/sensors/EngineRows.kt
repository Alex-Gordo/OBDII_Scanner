package dev.is300h.obd.sensors

/** The extra engine values of this car, also before they were read. They get no verdict, because no limits are published. */
internal fun engineRows(reads: List<EngineRead>, scan: SensorScan): List<SensorRow> = reads.flatMap { read ->
    val values = scan.engine[read.request]
    read.values.mapIndexed { i, value ->
        SensorRow(value.name, values?.let { value.text(it[i]) }, silent = read.request in scan.engine)
    }
}
