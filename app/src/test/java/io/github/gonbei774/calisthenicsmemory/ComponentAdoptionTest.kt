package io.github.gonbei774.calisthenicsmemory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A shared component that no screen uses is a promise nobody keeps: the screens keep their own
 * variants and the guide in docs/ux.md describes something that is not there. Every public
 * composable in ui/components/common must be called from another file.
 */
class ComponentAdoptionTest {
    private val main = File("src/main").let { if (it.exists()) it else File("app/src/main") }
    private val sources = main.resolve("java").walkTopDown().filter { it.extension == "kt" }.toList()
    private val common = sources.filter { it.path.replace('\\', '/').contains("/ui/components/common/") }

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
}
