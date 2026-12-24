package io.github.gonbei774.calisthenicsmemory.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSetSegments
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.KalTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio
import io.github.gonbei774.calisthenicsmemory.ui.theme.muscleShade
import io.github.gonbei774.calisthenicsmemory.ui.theme.trueBlack
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The meaning of the workout's marks and the body map survives without colour (docs/ux.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h731dp-xhdpi")
class GreyscaleTest {
    @get:Rule val compose = createComposeRule()

    private enum class Look(val dark: Boolean, val trueBlack: Boolean) { Light(false, false), Dark(true, false), Amoled(true, true) }

    // A skipped set is drawn like the next one; its place in the pile and the text tell them apart.
    private val kinds = listOf(StoneKind.Work, StoneKind.WarmUp, StoneKind.PersonalBest, StoneKind.Next)

    @Test fun `stones and set segments differ in grey`() {
        compose.setContent {
            Column {
                Look.entries.forEach { look ->
                    KalTheme(darkTheme = look.dark, trueBlack = look.trueBlack) {
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Column {
                                Row { kinds.forEach { kind -> Box(Modifier.testTag("$look $kind")) { KalCairn(listOf(StoneSpec(1, kind)), "") } } }
                                Box(Modifier.testTag("$look segments")) { KalSetSegments(total = 3, done = 1, description = "") }
                            }
                        }
                    }
                }
            }
        }
        val same = Look.entries.flatMap { look ->
            val stones = kinds.associateWith { grey(picture("$look $it")) }
            val pairs = kinds.flatMapIndexed { i, a -> kinds.drop(i + 1).map { b -> "$look $a and $b" to difference(stones.getValue(a), stones.getValue(b)) } }
            val row = picture("$look segments")
            val third = row.width / 3
            val (done, current, ahead) = (0..2).map { grey(row, it * third, third) }
            pairs + listOf("$look done and current" to difference(done, current), "$look current and ahead" to difference(current, ahead), "$look done and ahead" to difference(done, ahead))
        }.filter { it.second < 0.02f }
        assertEquals("Looks the same in grey", emptyList<Pair<String, Float>>(), same)
    }

    @Test fun `the body map's shades are steps of lightness`() {
        for (scheme in listOf(BrandSchemes.light, BrandSchemes.dark, BrandSchemes.dark.trueBlack())) {
            val steps = (0..3).map { scheme.muscleShade(it) }.zipWithNext { a, b -> contrastRatio(a, b) }
            assertTrue("$steps", steps.all { it >= 1.3 })
        }
    }

    private fun picture(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** The picture without its colour, from 0 (black) to 1. */
    private fun grey(map: PixelMap, left: Int = 0, width: Int = map.width): List<Float> =
        (0 until map.height).flatMap { y -> (left until left + width).map { x -> map[x, y].run { 0.2126f * red + 0.7152f * green + 0.0722f * blue } } }

    /** The share of pixels that are clearly lighter or darker in one than in the other. */
    private fun difference(a: List<Float>, b: List<Float>) = a.indices.count { abs(a[it] - b[it]) > 0.1f } / a.size.toFloat()
}
