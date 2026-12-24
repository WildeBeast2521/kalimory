package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import io.github.gonbei774.calisthenicsmemory.data.StarterPrograms
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The starter list and each preview at 200 % text on a 360 dp phone, in English, German, Russian and Arabic (right to left). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StarterProgramsLargeTextTest(private val language: String, private val starterId: String?) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the sheet content fits at 200 percent text`() {
        RuntimeEnvironment.setQualifiers("$language-w360dp-h740dp-xhdpi")
        RuntimeEnvironment.setFontScale(2f)
        try {
            var density: Density? = null
            compose.setContent {
                CalisthenicsMemoryTheme {
                    density = LocalDensity.current
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        val starter = StarterPrograms.all.firstOrNull { it.id == starterId }
                        if (starter == null) StarterList(onPick = {}) else StarterPreview(starter, onAdd = { _, _, _ -> })
                    }
                }
            }
            compose.waitForIdle()
            val problems = textFitProblems(compose) + tapTargetProblems(compose, density!!)
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun cases() = listOf("en", "de", "ru", "ar").flatMap { lang ->
            (listOf<String?>(null) + StarterPrograms.all.map { it.id }).map { arrayOf<Any?>(lang, it) }
        }
    }
}
