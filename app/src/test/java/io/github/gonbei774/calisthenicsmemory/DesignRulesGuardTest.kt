package io.github.gonbei774.calisthenicsmemory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The design rules of the overhaul (dev-docs/plans/2026-11-29-design-pass*.md), kept so that
 * inconsistency cannot grow back. Each rule lists the files that still break it, with the reason.
 * The lists may only shrink: a new offender fails the test, and so does an entry whose file no
 * longer breaks the rule, so a finished migration deletes its line. Unlike a lint baseline, every
 * entry says why it exists and which slice removes it.
 */
class DesignRulesGuardTest {
    private val main = File("src/main").let { if (it.exists()) it else File("app/src/main") }
    private val kotlin = main.resolve("java").walkTopDown().filter { it.extension == "kt" }.toList()
    private fun rel(file: File) = file.relativeTo(main.resolve("java/io/github/gonbei774/calisthenicsmemory")).path

    private fun offenders(rule: (String) -> Boolean, exceptTheme: Boolean = true) =
        kotlin.filter { !(exceptTheme && (rel(it).startsWith("ui/theme/") || rel(it).startsWith("ui/design/"))) && rule(it.readText()) }.map { rel(it) }.toSet()

    /** Fails on a new offender and on a stale entry; [allowed] maps file to reason. */
    private fun ratchet(rule: String, found: Set<String>, allowed: Map<String, String>) {
        assertTrue("Files must not exist twice here", allowed.size == allowed.keys.toSet().size)
        assertEquals("$rule: new offenders (fix them, do not add them to the list)", emptySet<String>(), found - allowed.keys)
        assertEquals("$rule: no longer offending, delete the entry", emptySet<String>(), allowed.keys - found)
    }

    @Test fun `corner radii come from the theme shapes`() = ratchet(
        "RoundedCornerShape(",
        offenders({ "RoundedCornerShape(" in it }),
        listOf(
            "ui/screens/view/ChallengeView.kt",
            "ui/components/program/ProgramEditLoopComponents.kt", "ui/components/program/ProgramNavigationSetParts.kt",
            "ui/components/program/ProgramNavigationRoundCard.kt", "ui/components/program/ProgramNavigationExerciseCard.kt",
            "ui/components/common/GroupBadge.kt",
        ).associateWith { "Literal radii, still to move to the theme's shape roles" },
    )

    @Test fun `a top bar is only from KalTopBar`() {
        val found = offenders({ Regex("""\b\w*TopAppBar\(""").containsMatchIn(it) })
        // The guard does not scan ui/design, where that file is.
        assertEquals(emptySet<String>(), found)
    }

    @Test fun `connected choices are only KalConnectedChoice`() {
        val found = offenders({ Regex("""\bToggleButton\(""").containsMatchIn(it) })
        assertEquals(emptySet<String>(), found) // the design folder is not scanned
    }

    @Test fun `blue means rest, so screens use no tertiary colour`() {
        // The tour draws a picture of a rest screen.
        val found = offenders({ Regex("""\b(cs|colorScheme|scheme)\.\w*[tT]ertiary""").containsMatchIn(it) }) - "ui/screens/onboarding/ReleaseTourScenes.kt"
        assertEquals(emptySet<String>(), found)
    }

    @Test fun `the animator scale is read in one place`() {
        val found = offenders({ "ANIMATOR_DURATION_SCALE" in it }, exceptTheme = false)
        assertEquals(setOf("ui/theme/Motion.kt"), found)
    }

    @Test fun `no colour is a hex literal outside the theme`() {
        val found = offenders({ Regex("""\bColor\(0x""").containsMatchIn(it) })
        assertEquals("Colours live in ui/theme and ui/design", emptySet<String>(), found)
    }

    @Test fun `chart text is drawn through one helper`() = ratchet(
        "nativeCanvas",
        offenders({ "nativeCanvas" in it }),
        emptyMap(),
    )

    @Test fun `the wave means a clock is running`() {
        val found = offenders({ "LinearWavyProgressIndicator" in it })
        assertEquals("A progress value is shown with Rungs, not a wave", emptySet<String>(), found)
    }

    @Test fun `bottom sheets share one wrapper`() {
        val found = offenders({ Regex("""\bModalBottomSheet\(""").containsMatchIn(it) })
        assertEquals("Use KalSheet", emptySet<String>(), found) // the design folder is not scanned
    }

    @Test fun `a dialog asks and a sheet collects input`() {
        val form = Regex("""\b(OutlinedTextField|TextField|BasicTextField|NumberStepper|MetricStepper|RadioButton|NumberStepButton|KalConnectedChoice)\(""")
        val found = kotlin.filter { file ->
            val text = file.readText()
            Regex("""\bAlertDialog\(""").findAll(text).any { m ->
                val open = m.range.last
                var depth = 0
                var end = text.length - 1
                for (i in open until text.length) {
                    if (text[i] == '(') depth++ else if (text[i] == ')' && --depth == 0) { end = i; break }
                }
                form.containsMatchIn(text.substring(open, end))
            }
        }.map { rel(it) }.toSet()
        ratchet(
            "AlertDialog with a form control",
            found,
            emptyMap(),
        )
    }

    @Test fun `empty states do not tell people which button to tap`() {
        val strings = main.resolve("res/values/strings.xml").readText()
        val keys = Regex("""<string name="(\w+)"[^>]*>([^<]*)</string>""").findAll(strings)
            .filter { Regex("""(?i)tap [+＋]""").containsMatchIn(it.groupValues[2]) }.map { it.groupValues[1] }.toSet()
        assertEquals(
            "Say what is empty and offer the action as a button (docs/ux.md), never which button to tap",
            emptySet<String>(),
            keys,
        )
    }
}
