package io.github.gonbei774.calisthenicsmemory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The printed page is safe, complete and mirrored for right-to-left. */
class ProgramSheetHtmlTest {
    private val strings = object : SheetStrings {
        override fun sets(count: Int) = "$count sets"
        override fun target(value: Int, isHold: Boolean) = "$value ${if (isHold) "sec" else "reps"}"
        override val perSide = "(per side)"
        override fun rest(seconds: Int) = "Rest $seconds s"
        override fun rounds(count: Int) = "$count rounds"
        override fun supersetSets(count: Int) = "Superset, $count sets"
        override fun loopRest(seconds: Int) = "Rest: ${seconds}s"
        override fun estimate(minutes: Int) = "About $minutes min"
        override fun printed(date: String) = "Printed $date"
    }

    private val row = SheetRow("Push-up", sets = 3, target = 10, isHold = false, oneSided = false, restSeconds = 60)

    private fun html(items: List<SheetItem>, rtl: Boolean = false, tag: String = "en") =
        programSheetHtml("Full body", items, strings, estimateMinutes = 20, dateText = "10 Dec 2026", rtl = rtl, languageTag = tag)

    private fun count(text: String, part: String) = Regex(Regex.escape(part)).findAll(text).count()

    @Test fun `one box for each set and each round`() {
        val page = html(
            listOf(
                SheetItem.Single(row),
                SheetItem.Loop(rounds = 4, restBetweenRounds = 90, superset = true, rows = listOf(row.copy(sets = 1), row.copy(name = "Row", sets = 1))),
            ),
        )
        assertEquals(3 + 4, count(page, "class=\"box\""))
        assertTrue(page.contains("Superset, 4 sets"))
        assertTrue(page.contains("Rest: 90s"))
    }

    @Test fun `a one-sided target says per side and no target shows nothing`() {
        val page = html(listOf(SheetItem.Single(row.copy(oneSided = true)), SheetItem.Single(row.copy(name = "Free", target = 0))))
        assertTrue(page.contains("10 reps (per side)"))
        assertFalse(page.contains(" 0 reps"))
    }

    @Test fun `names are escaped so nothing becomes markup`() {
        val page = html(listOf(SheetItem.Single(row.copy(name = "<script>alert(1)</script> & Co"))))
        assertFalse(page.contains("<script"))
        assertTrue(page.contains("&lt;script&gt;alert(1)&lt;/script&gt; &amp; Co"))
    }

    @Test fun `nothing is loaded from anywhere`() {
        val page = html(listOf(SheetItem.Single(row)))
        listOf("http", "src=", "url(", "<link", "<img", "<script").forEach { assertFalse("contains $it", page.contains(it)) }
    }

    @Test fun `right to left is set for the language`() {
        assertTrue(html(emptyList(), rtl = true, tag = "ar").contains("lang=\"ar\" dir=\"rtl\""))
        assertTrue(html(emptyList()).contains("lang=\"en\" dir=\"ltr\""))
    }

    @Test fun `the estimate and the date are on one line`() {
        assertTrue(html(emptyList()).contains("About 20 min · Printed 10 Dec 2026"))
    }
}
