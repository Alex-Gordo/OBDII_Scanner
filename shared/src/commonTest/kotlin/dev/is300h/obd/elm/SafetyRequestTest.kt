package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** One request of UDS 19 passes. The rest of that service, and clearing, stay blocked. */
class SafetyRequestTest {
    @Test
    fun onlyTheCodeListRequestPasses() {
        for (ok in listOf("19020D", "19 02 0D", "19020d")) assertTrue(SafetyFilter.check(ok).allowed, ok)
        val blocked = listOf(
            "19", "1902", "1902FF", "19020", "19020D0", "19020D04", "190A", "1906C1241601", "19820D", "19030D",
            "14FFFFFF", "1003", "04", "19020D\r04",
        )
        for (command in blocked) assertFalse(SafetyFilter.check(command).allowed, command)
    }

    @Test
    fun theExplorerStillCannotSendIt() = assertFalse(SafetyFilter.checkExplorer("19020D").allowed)
}
