package io.github.gonbei774.calisthenicsmemory.util

/** The words of a printed program, already in the app's language, so the page can be built and tested without Android. */
interface SheetStrings {
    fun sets(count: Int): String
    fun target(value: Int, isHold: Boolean): String
    val perSide: String
    fun rest(seconds: Int): String
    fun rounds(count: Int): String
    fun supersetSets(count: Int): String
    fun loopRest(seconds: Int): String
    fun estimate(minutes: Int): String
    fun printed(date: String): String
}

/** Escapes text for HTML: names can come from a shared file, so none of it may become markup. */
fun htmlEscape(text: String): String = buildString {
    text.forEach {
        when (it) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(it)
        }
    }
}

/**
 * The page the phone prints for a program: black on white, one block for each exercise or loop, and an
 * empty box to tick for each set or round. It loads nothing from anywhere: no script, link or image.
 * A block is never split across two pages. [rtl] mirrors it for a right-to-left language.
 */
fun programSheetHtml(
    title: String,
    items: List<SheetItem>,
    strings: SheetStrings,
    estimateMinutes: Int?,
    dateText: String,
    rtl: Boolean,
    languageTag: String,
): String {
    fun boxes(count: Int) = "<span class=\"boxes\">" + "<span class=\"box\"></span>".repeat(count) + "</span>"

    fun detail(row: SheetRow, showSets: Boolean): String {
        val parts = mutableListOf<String>()
        if (showSets) parts += strings.sets(row.sets)
        if (row.target > 0) {
            val target = strings.target(row.target, row.isHold)
            parts += if (row.oneSided) "$target ${strings.perSide}" else target
        }
        if (row.restSeconds > 0) parts += strings.rest(row.restSeconds)
        return parts.joinToString(" · ")
    }

    val body = StringBuilder()
    items.forEach { item ->
        when (item) {
            is SheetItem.Single -> body.append(
                "<div class=\"item\"><div class=\"text\"><div class=\"name\">${htmlEscape(item.row.name)}</div>" +
                    "<div class=\"detail\">${htmlEscape(detail(item.row, showSets = true))}</div></div>${boxes(item.boxes)}</div>\n",
            )
            is SheetItem.Loop -> {
                val head = if (item.superset) strings.supersetSets(item.rounds) else strings.rounds(item.rounds)
                val rest = if (item.restBetweenRounds > 0) " · ${strings.loopRest(item.restBetweenRounds)}" else ""
                body.append("<div class=\"item loop\"><div class=\"loophead\"><div class=\"name\">${htmlEscape(head + rest)}</div>${boxes(item.boxes)}</div>\n")
                item.rows.forEach { row ->
                    body.append(
                        "<div class=\"member\"><div class=\"name\">${htmlEscape(row.name)}</div>" +
                            "<div class=\"detail\">${htmlEscape(detail(row, showSets = !item.superset))}</div></div>\n",
                    )
                }
                body.append("</div>\n")
            }
        }
    }

    val meta = listOfNotNull(estimateMinutes?.let(strings::estimate), strings.printed(dateText)).joinToString(" · ")
    return """<!DOCTYPE html>
<html lang="${htmlEscape(languageTag)}" dir="${if (rtl) "rtl" else "ltr"}">
<head><meta charset="utf-8"><title>${htmlEscape(title)}</title>
<style>
body { font-family: sans-serif; color: #000; background: #fff; font-size: 12pt; }
h1 { font-size: 20pt; margin: 0 0 4pt; }
.meta { font-size: 10pt; margin: 0 0 14pt; }
.item { display: flex; justify-content: space-between; align-items: center; border-top: 0.5pt solid #000; padding: 8pt 0; break-inside: avoid; }
.loop { display: block; border: 1pt solid #000; border-radius: 4pt; padding: 8pt; margin: 8pt 0; }
.loophead { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6pt; }
.member { padding: 3pt 0 3pt 10pt; }
.name { font-weight: bold; }
.detail { font-size: 10pt; }
.boxes { white-space: nowrap; }
.box { display: inline-block; width: 12pt; height: 12pt; border: 1pt solid #000; margin: 0 2pt; }
</style></head>
<body>
<h1>${htmlEscape(title)}</h1>
<p class="meta">${htmlEscape(meta)}</p>
$body</body></html>
"""
}
