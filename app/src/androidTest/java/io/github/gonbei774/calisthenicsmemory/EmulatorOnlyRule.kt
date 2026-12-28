package io.github.gonbei774.calisthenicsmemory

import android.os.Build
import org.junit.Assume.assumeTrue
import org.junit.rules.ExternalResource

/**
 * Skips a test that empties tables of the installed app, unless it runs on an emulator: a debug build has the
 * release application id, so on a phone those are someone's workouts. Give it the lowest order, so that nothing
 * of the test, its clean-up included, runs before the check.
 */
class EmulatorOnlyRule : ExternalResource() {
    override fun before() = assumeTrue(
        "Runs on an emulator only: it empties the app's own database",
        Build.HARDWARE in setOf("ranchu", "goldfish") || Build.FINGERPRINT.startsWith("generic"),
    )
}
