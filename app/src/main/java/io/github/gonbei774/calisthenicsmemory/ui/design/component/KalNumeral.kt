package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalType
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

enum class NumeralRole { Hero, Large, Medium, Stepper }

/**
 * A number in a workout numeral role (docs/ux.md). Hero and Large ignore the user's font
 * scale and shrink to fit instead; [spokenAs] is what a screen reader says, because a bare
 * number is never read alone.
 */
@Composable
internal fun KalNumeral(
    text: String,
    role: NumeralRole,
    spokenAs: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxSize: Dp? = null,
) {
    val style = role.style()
    val density = LocalDensity.current
    val fixed = role == NumeralRole.Hero || role == NumeralRole.Large
    val size = if (fixed) with(density) { (maxSize ?: style.fontSize.value.dp).toSp() } else style.fontSize * smallNumeralCap()
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics { contentDescription = spokenAs },
        color = color,
        style = style.copy(fontSize = size),
        maxLines = 1,
        softWrap = false,
        textAlign = TextAlign.Center,
        autoSize = if (fixed) TextAutoSize.StepBased(minFontSize = (size.value * 0.45f).sp, maxFontSize = size, stepSize = 4.sp) else null,
    )
}

/** The smaller numerals grow with the user's font size up to 1.5 times and no further. */
@Composable
private fun smallNumeralCap(): Float = LocalDensity.current.fontScale.let { minOf(it, 1.5f) / it }

internal fun NumeralRole.style(): TextStyle = when (this) {
    NumeralRole.Hero -> KalType.numeralHero
    NumeralRole.Large -> KalType.numeralLarge
    NumeralRole.Medium -> KalType.numeralMedium
    NumeralRole.Stepper -> KalType.numeralStepper
}

/**
 * A whole number whose changed digits roll (docs/ux.md); unchanged digits stay put. With
 * system animations off it just shows the new value.
 */
@Composable
fun KalRollingNumber(
    value: Int,
    role: NumeralRole,
    spokenAs: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    /** A rep was just counted by hand: the numeral flashes heavier and swells 6 %. */
    punch: Boolean = false,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    KalRollingText(value.toString(), role, spokenAs, modifier, color, punch, fontSize)
}

/** The same roll for any short text such as "0:54": each character that changes rolls, the rest stay put. [fontSize] overrides the role's size. */
@Composable
fun KalRollingText(
    digits: String,
    role: NumeralRole,
    spokenAs: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    punch: Boolean = false,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    // With motion off the same number is drawn, at the same size, without rolling or swelling.
    val motion = motionEnabled()
    val swell = remember { Animatable(1f) }
    var heavy by remember { mutableStateOf(false) }
    LaunchedEffect(digits) {
        if (!punch || !motion) return@LaunchedEffect
        heavy = true
        swell.snapTo(1.06f)
        swell.animateTo(1f, KalMotion.landing())
        heavy = false
    }
    val style = (if (heavy && role == NumeralRole.Hero) KalType.numeralHeroPunch else role.style()).let {
        if (fontSize.isSpecified) it.copy(fontSize = fontSize)
        else if (role == NumeralRole.Medium || role == NumeralRole.Stepper) it.copy(fontSize = it.fontSize * smallNumeralCap())
        else it
    }
    // A number reads left to right in every language; a Row would run right to left in Arabic.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(modifier.graphicsLayer { scaleX = swell.value; scaleY = swell.value }.clearAndSetSemantics { contentDescription = spokenAs }) {
        digits.forEachIndexed { index, _ ->
            val fromRight = digits.length - 1 - index
            AnimatedContent(
                targetState = digits[index],
                transitionSpec = {
                    if (!motion) return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
                    val up = targetState > initialState
                    (slideInVertically(tween(KalMotion.RollMillis, easing = KalMotion.EmphasizedDecelerate)) { if (up) it else -it } + fadeIn(tween(KalMotion.RollMillis / 2)))
                        .togetherWith(slideOutVertically(tween(KalMotion.RollMillis, easing = KalMotion.EmphasizedAccelerate)) { if (up) -it else it } + fadeOut(tween(KalMotion.RollMillis / 2)))
                },
                label = "digit$fromRight",
            ) { digit -> Text(digit.toString(), style = style, color = color, maxLines = 1) }
        }
    }
    }
}
