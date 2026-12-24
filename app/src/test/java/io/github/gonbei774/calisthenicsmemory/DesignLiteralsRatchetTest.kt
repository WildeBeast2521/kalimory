package io.github.gonbei774.calisthenicsmemory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Hard-coded styling in screens and components (font sizes and weights, fixed heights and widths,
 * padding in dp, alpha on colours, screen-local row/card/header/button composables) is what made the
 * screens drift apart. The per-file counts in design-literals.txt may only go down: a count that
 * rises fails, and so does a count that fell without the file being updated, so progress is kept.
 * New styling goes through the theme (Typography, Numerals, Spacing, Sizes, shapes) and the shared
 * components. To update the file after removing literals, run the test with KALIMORY_RATCHET_UPDATE=1
 * and review the diff: every changed number must go down.
 */
class DesignLiteralsRatchetTest {
    private val main = File("src/main").let { if (it.exists()) it else File("app/src/main") }
    private val root = main.resolve("java/io/github/gonbei774/calisthenicsmemory")
    private val recorded = File("src/test/resources/design-literals.txt").let { if (it.exists()) it else File("app/src/test/resources/design-literals.txt") }

    private val rules = linkedMapOf(
        "fontSize" to Regex("""\bfontSize\s*=\s*\d+(\.\d+)?\.sp"""),
        "fontWeight" to Regex("""\bfontWeight\s*=(?!=)"""),
        "fixedHeight" to Regex("""\.height\(\s*\d+(\.\d+)?\.dp\s*\)"""),
        "fixedWidth" to Regex("""\.width\(\s*\d+(\.\d+)?\.dp\s*\)"""),
        "paddingDp" to Regex("""\.padding\([^)\n]*\d+(\.\d+)?\.dp"""),
        "alpha" to Regex("""\.copy\(alpha\s*="""),
        "localComposable" to Regex("""(?:private|internal) fun \w*(Row|Card|Header|Button)\("""),
    )

    private fun counts(): Map<String, Int> = buildMap {
        root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val path = file.relativeTo(root).path
            if (!(path.startsWith("ui/screens/") || path.startsWith("ui/components/"))) return@forEach
            val text = file.readText()
            for ((rule, pattern) in rules) {
                val n = pattern.findAll(text).count()
                if (n > 0) put("$rule\t$path", n)
            }
        }
    }

    private fun render(map: Map<String, Int>) = map.toSortedMap().entries.joinToString("\n", postfix = "\n") { "${it.key}\t${it.value}" }

    @Test fun `styling literals only go down`() {
        val now = counts()
        assertTrue("The ratchet reads no sources", now.size > 50)
        if (System.getenv("KALIMORY_RATCHET_UPDATE") == "1") {
            recorded.writeText(render(now))
            return
        }
        val before = recorded.readLines().filter { it.isNotBlank() }.associate {
            val (rule, path, n) = it.split('\t')
            "$rule\t$path" to n.toInt()
        }
        val more = now.filter { (key, n) -> n > (before[key] ?: 0) }.map { (key, n) -> "$key: ${before[key] ?: 0} -> $n" }
        assertEquals("New literals (use the theme and shared components, see docs/ux.md):\n" + more.joinToString("\n"), emptyList<String>(), more)
        val fewer = before.filter { (key, n) -> (now[key] ?: 0) < n }.map { (key, n) -> "$key: $n -> ${now[key] ?: 0}" }
        assertEquals(
            "Literals were removed: record the lower counts (KALIMORY_RATCHET_UPDATE=1) so they stay removed:\n" + fewer.joinToString("\n"),
            emptyList<String>(),
            fewer,
        )
    }
}
