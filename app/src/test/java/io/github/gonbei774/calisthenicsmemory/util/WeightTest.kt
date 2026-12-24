package io.github.gonbei774.calisthenicsmemory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class WeightTest {
    @Test fun `a load is exact and uses the language's decimal sign with western digits`() {
        assertEquals("10", kgText(10_000, Locale.ENGLISH))
        assertEquals("12.5", kgText(12_500, Locale.ENGLISH))
        assertEquals("1,25", kgText(1_250, Locale.GERMANY))
        assertEquals("12.5", kgText(12_500, Locale("ar", "EG")))
    }

    @Test fun `what is written is read back to the same grams`() {
        listOf(Locale.ENGLISH, Locale.GERMANY, Locale("ar")).forEach { locale ->
            listOf(0, 500, 1_000, 1_250, 62_500, 1_005).forEach { grams ->
                assertEquals("$grams in $locale", grams, kgStringToG(kgText(grams, locale)))
                assertEquals(true, isKgText(kgText(grams, locale)))
            }
        }
    }

    @Test fun `typed text that is not a number is nothing`() {
        listOf("", " ", ".", ",", "kg").forEach { assertNull(it, kgStringToG(it)) }
        assertEquals(62_500, kgStringToG("６２,５"))
    }
}
