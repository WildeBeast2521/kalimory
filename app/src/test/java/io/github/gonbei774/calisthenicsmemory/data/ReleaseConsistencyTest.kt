package io.github.gonbei774.calisthenicsmemory.data

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the app shows after an update (the What's new sheet and its store summary) must exist for the version the
 * build says it is. The release script checks the same before it tags; this fails the pull request that bumps the
 * version instead.
 */
class ReleaseConsistencyTest {
    private fun file(path: String) = File("../$path").let { if (it.exists()) it else File(path) }
    private val gradle = file("app/build.gradle.kts").readText()
    private val name = Regex("versionName = \"([^\"]+)\"").find(gradle)!!.groupValues[1]
    private val code = Regex("versionCode = (\\d+)").find(gradle)!!.groupValues[1]

    @Test fun `the changelog has a dated section for the version being built`() {
        val heading = Regex("^## \\[" + Regex.escape(name) + "\\] - \\d{4}-\\d{2}-\\d{2}", RegexOption.MULTILINE)
        assertTrue("CHANGELOG.md needs '## [$name] - YYYY-MM-DD' for versionName $name", heading.containsMatchIn(file("CHANGELOG.md").readText()))
    }

    @Test fun `the store summary for the version code exists and fits`() {
        val summary = file("fastlane/metadata/android/en-US/changelogs/$code.txt")
        assertTrue("${summary.path} is missing", summary.exists())
        assertTrue("${summary.path} is over 500 characters", summary.readText().length <= 500)
    }
}
