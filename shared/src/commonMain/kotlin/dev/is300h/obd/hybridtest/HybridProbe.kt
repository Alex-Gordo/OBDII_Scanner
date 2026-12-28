package dev.is300h.obd.hybridtest

/** The control units that the hybrid sensor test asks. Their addresses pass the safety filter. */
enum class HybridUnit(val title: String, val requestId: String, val replyId: String) {
    CONTROL("Hybrid control", "7E2", "7EA"),
    MOTORS("Motors and inverter", "7D2", "7DA"),
    BATTERY("Hybrid battery", "747", "74F"),
}

/** One read request, and what it should return according to public lists. */
data class HybridProbe(val unit: HybridUnit, val request: String, val name: String)
