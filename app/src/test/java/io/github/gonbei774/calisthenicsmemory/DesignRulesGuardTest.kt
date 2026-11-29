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
        kotlin.filter { !(exceptTheme && rel(it).startsWith("ui/theme/")) && rule(it.readText()) }.map { rel(it) }.toSet()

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
            "ui/screens/RecordScreen.kt", "ui/screens/WorkoutScreen.kt", "ui/screens/WorkoutSetCard.kt", "ui/screens/view/ViewScreen.kt",
            "ui/components/program/ProgramEditLoopComponents.kt", "ui/components/program/ProgramNavigationSheet.kt",
            "ui/components/common/GroupBadge.kt", "ui/components/common/RepPaceIndicator.kt",
        ).associateWith { "Literal radii, moved to the theme's shape roles when this screen's slice lands (Phase 3)" },
    )

    @Test fun `a top bar is only CalmTopBar`() {
        val found = offenders({ Regex("""\b\w*TopAppBar\(""").containsMatchIn(it) })
        assertEquals(setOf("ui/components/common/CalmTopBar.kt"), found)
    }

    @Test fun `connected choices are only ConnectedChoices`() {
        val found = offenders({ Regex("""\bToggleButton\(""").containsMatchIn(it) })
        assertEquals(setOf("ui/components/common/ConnectedChoices.kt"), found)
    }

    @Test fun `the animator scale is read in one place`() = ratchet(
        "ANIMATOR_DURATION_SCALE",
        offenders({ "ANIMATOR_DURATION_SCALE" in it }),
        mapOf(
            "ui/screens/whatsnew/WhatsNewSheet.kt" to "Private copy of the animator-scale check; moves to theme/Motion.kt (Phase 1)",
            "ui/screens/WorkoutSetCard.kt" to "Private copy of the animator-scale check; moves to theme/Motion.kt (Phase 1)",
        ),
    )

    @Test fun `no colour is a hex literal outside the theme`() {
        val found = offenders({ Regex("""\bColor\(0x""").containsMatchIn(it) })
        assertEquals("Colours live in ui/theme", emptySet<String>(), found)
    }

    @Test fun `chart text is drawn through one helper`() = ratchet(
        "nativeCanvas",
        offenders({ "nativeCanvas" in it }),
        mapOf(
            "ui/screens/review/TrendView.kt" to "Android Paint at a fixed size, off the type scale; moves to the chart text helper (Phase 2)",
            "ui/screens/view/GraphView.kt" to "Android Paint at a fixed size, off the type scale; moves to the chart text helper (Phase 2)",
        ),
    )

    @Test fun `the wave means a clock is running`() = ratchet(
        "LinearWavyProgressIndicator",
        offenders({ "LinearWavyProgressIndicator" in it }),
        mapOf(
            "ui/screens/view/ProgressionsView.kt" to "Wave on a progress value, not a clock; replaced by Rungs (Phase 3)",
            "ui/screens/view/ViewScreen.kt" to "Wave on a progress value, not a clock; replaced by Rungs (Phase 3)",
            "ui/components/program/ProgramNavigationSheet.kt" to "Wave on a progress value, not a clock; replaced by Rungs (Phase 3)",
        ),
    )

    @Test fun `bottom sheets share one wrapper`() = ratchet(
        "ModalBottomSheet(",
        offenders({ Regex("""\bModalBottomSheet\(""").containsMatchIn(it) }),
        listOf(
            "ui/screens/WorkoutScreen.kt", "ui/screens/view/ViewScreen.kt", "ui/screens/catalogue/CatalogueScreens.kt", "ui/screens/whatsnew/WhatsNewSheet.kt",
        ).associateWith { "Direct ModalBottomSheet; moves to the AppSheet wrapper (Phase 2)" },
    )

    @Test fun `a dialog asks and a sheet collects input`() {
        val form = Regex("""\b(OutlinedTextField|TextField|BasicTextField|NumberStepper|MetricStepper|RadioButton|NumberStepButton|ConnectedChoices)\(""")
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
            listOf(
                "ui/screens/WorkoutScreen.kt", "ui/screens/CreateScreen.kt", "ui/screens/view/RecordListView.kt",
                "ui/screens/view/BodyWeightScreen.kt", "ui/components/program/ProgramEditDialogs.kt",
            ).associateWith { "A form in a dialog; becomes a sheet in the dialog-to-sheet migration (Phase 3)" },
        )
    }

    @Test fun `empty states do not tell people which button to tap`() {
        val strings = main.resolve("res/values/strings.xml").readText()
        val keys = Regex("""<string name="(\w+)"[^>]*>([^<]*)</string>""").findAll(strings)
            .filter { Regex("""(?i)tap [+＋]""").containsMatchIn(it.groupValues[2]) }.map { it.groupValues[1] }.toSet()
        assertEquals(
            "Say what is empty and offer the action as a button (docs/ux.md); the copy pass (Phase 0) removes these",
            setOf("todo_empty", "program_empty", "loop_empty"),
            keys,
        )
    }
}
