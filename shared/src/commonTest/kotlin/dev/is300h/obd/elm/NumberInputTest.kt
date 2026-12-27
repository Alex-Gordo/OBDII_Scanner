package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberInputTest {
    @Test
    fun acceptsAPointOrAComma() {
        assertEquals(7.45, NumberInput.positive("7.45"))
        assertEquals(7.45, NumberInput.positive(" 7,45 "))
        assertEquals(45.0, NumberInput.positive("45"))
    }

    @Test
    fun refusesWhatIsNotAPositiveNumber() {
        for (text in listOf("", " ", "abc", "0", "-3", "1,234.5", "NaN", "1e3", "2f")) {
            assertNull(NumberInput.positive(text), "\"$text\"")
        }
    }
}
