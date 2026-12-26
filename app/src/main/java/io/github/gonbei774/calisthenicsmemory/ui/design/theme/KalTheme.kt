package io.github.gonbei774.calisthenicsmemory.ui.design.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import io.github.gonbei774.calisthenicsmemory.ui.design.color.KalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.color.fadeTo
import io.github.gonbei774.calisthenicsmemory.ui.design.color.withContrast
import io.github.gonbei774.calisthenicsmemory.ui.design.color.withReadableColors
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.design.shape.KalShapes
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalTypography
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalTypographyDark
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import io.github.gonbei774.calisthenicsmemory.ui.theme.trueBlack

/**
 * Where the keyboard is (docs/ux.md): 3 dp in `secondary`, with 2 dp of `onSecondary` inside
 * it so the ring also shows on a filled button. Every Material component and `clickable` draws it.
 */
private val FocusRing = RippleThemeConfiguration(
    RippleThemeConfiguration.Focus.InsetRing(outerStrokeInset = 0.dp, outerStrokeWidth = 3.dp, innerStrokeInset = 2.dp, innerStrokeWidth = 3.dp),
)

private fun brandScheme(dark: Boolean, contrast: ContrastLevel): ColorScheme = when (contrast) {
    ContrastLevel.Standard -> if (dark) BrandSchemes.dark else BrandSchemes.light
    ContrastLevel.Medium -> if (dark) BrandSchemes.darkMedium else BrandSchemes.lightMedium
    ContrastLevel.High -> if (dark) BrandSchemes.darkHigh else BrandSchemes.lightHigh
}

/** The scheme of these settings. */
private fun resolveScheme(context: Context, dark: Boolean, dynamicColor: Boolean, trueBlack: Boolean, contrast: ContrastLevel): ColorScheme {
    val wallpaper = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    val base = wallpaper?.withReadableColors()?.withContrast(contrast) ?: brandScheme(dark, contrast)
    return when {
        !dark || !trueBlack -> base
        // The raised-contrast lines are brighter than the ones made for black.
        contrast != ContrastLevel.Standard -> base.trueBlack(lines = base.outlineVariant)
        wallpaper != null -> base.trueBlack(lines = base.outline)
        else -> base.trueBlack()
    }
}

/** [target], reached over 300 ms when it changes; the first one shows at once, as does every one with motion off. */
@Composable
private fun animatedScheme(target: ColorScheme): ColorScheme {
    var shown by remember { mutableStateOf(target) }
    val motion = motionEnabled()
    LaunchedEffect(target) {
        val from = shown
        if (motion && from !== target) animate(0f, 1f, animationSpec = tween(KalMotion.ThemeMillis)) { t, _ -> shown = from.fadeTo(target, t) }
        shown = target
    }
    return shown
}

/**
 * The Kalimory theme (docs/ux.md): the Ember, Glacier and Chalk brand scheme on Material 3
 * Expressive, with expressive motion and pebble-soft shapes. With [dynamicColor] on Android 12+
 * the wallpaper colours replace the brand scheme, with any that cannot be read put right;
 * the workout phase colours in [KalColors] always stay the brand's.
 *
 * Type is Roboto Flex everywhere (docs/ux.md).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    // Dark with true black behind everything (the AMOLED theme); ignored in light mode.
    trueBlack: Boolean = false,
    contrast: ContrastLevel = rememberContrastLevel(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Remembered, because wallpaper and true black schemes are new objects on every call and would restart the fade.
    val colorScheme = animatedScheme(
        remember(context, darkTheme, dynamicColor, trueBlack, contrast) { resolveScheme(context, darkTheme, dynamicColor, trueBlack, contrast) },
    )
    CompositionLocalProvider(
        LocalKalColors provides KalColors.from(colorScheme, darkTheme, trueBlack, contrast),
        LocalRippleThemeConfiguration provides FocusRing,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = if (darkTheme) KalTypographyDark else KalTypography,
            shapes = KalShapes,
            content = content,
        )
    }
}
