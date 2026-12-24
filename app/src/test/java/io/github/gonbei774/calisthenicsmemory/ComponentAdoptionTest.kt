package io.github.gonbei774.calisthenicsmemory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A shared component that no screen uses is a promise nobody keeps: the screens keep their own
 * variants and the guide describes something that is not there. Every public composable in
 * ui/components/common must be called from another file, and every public one in ui/design/component
 * from outside that folder.
 */
class ComponentAdoptionTest {
    private val main = File("src/main").let { if (it.exists()) it else File("app/src/main") }
    private val sources = main.resolve("java").walkTopDown().filter { it.extension == "kt" }.toList()
    private val common = sources.filter { it.path.replace('\\', '/').contains("/ui/components/common/") }

    private val design = sources.filter { it.path.replace('\\', '/').contains("/ui/design/component/") }

    /** Components waiting for the screen that uses them, each with the reason. Empty is the goal. */
    private val waiting = emptyMap<String, String>()

    @Test fun `the guard can see the components`() {
        assertTrue("Found ${common.size} shared component files", common.size > 20)
    }

    @Test fun `every shared component is used outside its own file`() {
        val unused = common.flatMap { file ->
            val text = file.readText()
            Regex("""@Composable\s*\n(?:\s*@[^\n]+\n)*\s*fun (\w+)\(""").findAll(text).map { it.groupValues[1] to file }.toList()
        }.filter { (name, file) ->
            val call = Regex("""\b$name\b""")
            sources.none { it != file && call.containsMatchIn(it.readText()) }
        }.map { it.first }.filter { it !in waiting }
        assertEquals("Use these components on a screen, or delete them; do not keep them unused", emptyList<String>(), unused)
    }

    @Test fun `every design component is used`() {
        val screens = (sources - design.toSet()).map { it.readText() }
        // Public ones only: an internal one is a part of another component.
        val unused = design.flatMap { file ->
            Regex("""(?m)^@Composable\s*\n(?:@[^\n]+\n)*fun (?:<[^>]+> )?(?:[\w.]+\.)?(Kal\w+)""").findAll(file.readText()).map { it.groupValues[1] }.toList()
        }.distinct().filter { name ->
            val call = Regex("""\b$name\s*[({<]""")
            screens.none { call.containsMatchIn(it) }
        }
        assertEquals("Use these components on a screen, or delete them; do not keep them unused", emptyList<String>(), unused)
    }
}
