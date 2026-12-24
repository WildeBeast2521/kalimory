package io.github.gonbei774.calisthenicsmemory

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The forbidden patterns (docs/ux.md, one behaviour everywhere), outside ui/design, ui/theme and ui/icons.
 * `design-guard.txt` lists what is still old, per rule and file. A count may only fall: new code
 * starts clean. A line that must stay carries `// design-guard: allow <rule> because <reason>`.
 * After removing uses, run with KALIMORY_RATCHET_UPDATE=1 and check every changed number went down.
 */
class DesignSystemGuardTest {
    private val main = File("src/main").let { if (it.exists()) it else File("app/src/main") }
    private val root = main.resolve("java/io/github/gonbei774/calisthenicsmemory/ui")
    private val list = File("src/test/resources/design-guard.txt").let { if (it.parentFile!!.exists()) it else File("app/src/test/resources/design-guard.txt") }

    private val components = "Button|TextButton|OutlinedButton|FilledTonalButton|Card|ElevatedCard|OutlinedCard|ListItem|TopAppBar|" +
        "NavigationBar|AlertDialog|Switch|Checkbox|RadioButton|FilterChip|AssistChip|FloatingActionButton|ExtendedFloatingActionButton|" +
        "IconButton|TextField|OutlinedTextField|DropdownMenu|ModalBottomSheet|Slider|LinearProgressIndicator|CircularProgressIndicator"

    private val rules = mapOf(
        // Written with its full package name or imported; a trailing lambda counts too.
        "material3" to Regex("""(?:\bandroidx\.compose\.material3\.|(?<![\w.]))($components)\s*[({]"""),
        "opt-in" to Regex("""Experimental(Material3Expressive|FoundationStyle)Api::class"""),
        "shape" to Regex("""\b(RoundedCornerShape\(|CircleShape\b|MaterialShapes\.)"""),
        "motion" to Regex("""(?<![\w.])(spring|tween|keyframes)\b\s*(<[^>]*>)?\s*[({]"""),
        "haptics" to Regex("""\b(Vibrator|LocalHapticFeedback)\b"""),
        "icons" to Regex("""\b(Icons\.|R\.drawable\.ms_)"""),
        "outlineVariant" to Regex("""^(?!.*Divider).*\boutlineVariant\b"""),
    )

    /** "rule<tab>file" to the line numbers that break it. */
    private fun found(): Map<String, List<Int>> {
        val result = sortedMapOf<String, MutableList<Int>>()
        root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val path = file.relativeTo(root).invariantSeparatorsPath
            if (listOf("design/", "theme/", "icons/").any { path.startsWith(it) }) return@forEach
            file.readLines().forEachIndexed { i, line ->
                if (line.startsWith("import ")) return@forEachIndexed
                rules.forEach { (rule, regex) ->
                    val count = if ("design-guard: allow $rule because " in line) 0 else regex.findAll(line.substringBefore("//")).count()
                    repeat(count) { result.getOrPut("$rule\t$path") { mutableListOf() }.add(i + 1) }
                }
            }
        }
        return result
    }

    @Test
    fun forbiddenPatternsOnlyGoDown() {
        val found = found()
        if (System.getenv("KALIMORY_RATCHET_UPDATE") == "1") {
            list.writeText(found.entries.joinToString("") { "${it.key}\t${it.value.size}\n" })
        }
        val allowed = list.readLines().filter { it.isNotBlank() }.associate { it.substringBeforeLast('\t') to it.substringAfterLast('\t').toInt() }
        val problems = (found.keys + allowed.keys).mapNotNull { key ->
            val now = found[key].orEmpty()
            val before = allowed[key] ?: 0
            when {
                now.size > before -> "$key: ${now.size} uses, $before allowed (lines ${now.joinToString()}); use the Kal component or theme token (docs/ux.md)"
                now.size < before -> "$key: now ${now.size}, list says $before; record the lower count"
                else -> null
            }
        }
        assertTrue(problems.sorted().joinToString("\n"), problems.isEmpty())
    }
}
