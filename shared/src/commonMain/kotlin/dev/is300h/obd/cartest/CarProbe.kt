package dev.is300h.obd.cartest

/** Who "Test my car" asks. All addresses pass the safety filter. */
enum class CarUnit(val title: String, val requestId: String, val replyId: String) {
    /** Asked at the address that every control unit hears. The engine answers most of these, but any unit may. */
    STANDARD("Standard readings", "7DF", "7E8"),
    CONTROL("Hybrid control", "7E2", "7EA"),
    MOTORS("Motors and inverter", "7D2", "7DA"),
    BATTERY("Hybrid battery", "747", "74F"),
    ENGINE("Engine, extra Lexus readings", "700", "708"),
}

/** One read request, and what it should return according to public lists. */
data class CarProbe(val unit: CarUnit, val request: String, val name: String)
