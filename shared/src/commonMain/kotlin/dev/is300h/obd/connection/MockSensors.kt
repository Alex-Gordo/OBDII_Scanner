package dev.is300h.obd.connection

/** The extra Mode 01 readings of the demo car. 1C is one that the app does not decode. */
internal fun MockCar.mockSensor(pid: Int): ByteArray? {
    val engineOn = drive.iceRpm >= 50
    return when (pid) {
        0x06 -> byteArrayOf((if (engineOn) 130 else 128).toByte())
        0x07 -> byteArrayOf(133.toByte())
        0x0B -> byteArrayOf(if (engineOn) 42 else 100)
        0x0E -> byteArrayOf((if (engineOn) 156 else 138).toByte())
        0x15 -> byteArrayOf((if (engineOn) 140 else 20).toByte(), 0xFF.toByte())
        0x1C -> byteArrayOf(0x06)
        0x1F -> words(120 + tick / 10)
        0x23 -> words(if (engineOn) 1200 else 400)
        0x2C, 0x2E -> byteArrayOf(if (engineOn) 26 else 0)
        0x33 -> byteArrayOf(100)
        0x34 -> words(32768, 32768)
        0x3C -> words(if (engineOn) 6400 else 4900)
        0x44 -> words(32768)
        0x46 -> byteArrayOf((24 + 40).toByte())
        0x5C -> byteArrayOf((86 + 40).toByte())
        else -> null
    }
}
