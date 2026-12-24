package io.github.gonbei774.calisthenicsmemory.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class KgRoundedTextTest {
    @Test fun `computed weights are written like typed ones`() {
        assertEquals("10", kgRoundedText(10f, Locale.ENGLISH))
        assertEquals("12.3", kgRoundedText(12.34f, Locale.ENGLISH))
        assertEquals("12,3", kgRoundedText(12.34f, Locale.GERMAN))
    }
}
