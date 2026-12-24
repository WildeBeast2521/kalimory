package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayDatesTest {
    /** One way to write a date: the locale's medium form, and unreadable text left alone. */
    @Test fun `a stored date is written in the locale's medium form`() {
        assertEquals("Dec 22, 2026", formatStoredDate("2026-12-22", Locale.US))
        assertEquals("22.12.2026", formatStoredDate("2026-12-22", Locale.GERMANY))
        assertEquals("not a date", formatStoredDate("not a date", Locale.US))
        // Arabic keeps the parts in order with right-to-left marks.
        val arabic = formatStoredDate("2026-12-22", Locale.forLanguageTag("ar"))
        assertEquals(arabic, true, '\u200f' in arabic)
    }
}
