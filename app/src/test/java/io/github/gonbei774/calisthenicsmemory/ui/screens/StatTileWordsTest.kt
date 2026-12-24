package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.Statistics
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.StatisticsSummary
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The "last done" day count is whole in a third of a narrow phone, in every language. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class StatTileWordsTest(private val language: String, private val font: Float) {

    @get:Rule(order = 0)
    val phone = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers("$language-w360dp-h640dp-xhdpi")
            RuntimeEnvironment.setFontScale(font)
        }
        override fun after() = RuntimeEnvironment.setFontScale(1f)
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun wordsAreWhole() {
        var days by mutableStateOf(0)
        compose.setContent {
            val word = stringResource(R.string.days_ago_short, days.toString())
            CalisthenicsMemoryTheme {
                Row(Modifier.width(360.dp).padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    KalStatTile("A", "12", "12", Modifier.weight(1f))
                    KalStatTile("B", "34", "34", Modifier.weight(1f))
                    KalStatTile("C", word, word, Modifier.weight(1f))
                }
            }
        }
        val problems = listOf(0, 3, 365).flatMap { days = it; compose.waitForIdle(); textFitProblems(compose) }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun graphStatisticsAreWhole() {
        val statistics = Statistics(
            totalSets = 1234, average = 118f, max = 240, min = 60, weeklyChange = -112, averageLeft = 116f, maxLeft = 238, minLeft = 58,
            maxDailyVolume = 1234.5f, avgDailyVolume = 1100.5f, maxDailyVolumeLeft = 1200.5f, avgDailyVolumeLeft = 1050.5f,
            maxWeight = 102.5f, avgWeight = 82.5f, heaviestLoadPercent = 164,
        )
        val exercise = Exercise(id = 1, name = "Split squat", type = "Dynamic", laterality = "Unilateral", weightTrackingEnabled = true)
        compose.setContent {
            CalisthenicsMemoryTheme {
                Column(Modifier.width(360.dp).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l)) { StatisticsSummary(statistics, exercise) }
            }
        }
        assertEquals(emptyList<String>(), textFitProblems(compose))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, text {1}")
        fun cases(): List<Array<Any>> = listOf("en", "ar", "de", "es", "fa", "fr", "it", "ja", "ru", "uk", "zh-rCN")
            .flatMap { language -> listOf(1f, 1.3f).map { arrayOf<Any>(language, it) } }
    }
}
