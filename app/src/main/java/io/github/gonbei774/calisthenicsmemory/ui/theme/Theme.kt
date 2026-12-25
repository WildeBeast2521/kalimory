package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.ContrastLevel
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.KalTheme
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.rememberContrastLevel

/**
 * Kept as the entry point the app and the tests already call; the theme itself is [KalTheme]
 * (docs/ux.md). The name goes when the compatibility layer is removed in the last phase.
 */
@Composable
fun CalisthenicsMemoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    // Dark with true black behind everything (the AMOLED theme); ignored in light mode.
    trueBlack: Boolean = false,
    contrast: ContrastLevel = rememberContrastLevel(),
    content: @Composable () -> Unit
) = KalTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, trueBlack = trueBlack, contrast = contrast, content = content)

// Hairlines and rings are 3:1 on black; the Dark value is 2.3:1 and nearly vanishes.
private val TrueBlackLines = Color(0xFF7D695E)

/**
 * The AMOLED theme: the dark scheme with true black behind everything, so unlit pixels stay off.
 * Containers keep the Dark theme's tones, so both themes look the same apart from the page behind them.
 * [lines] are the hairlines, for a scheme whose own are not the brand's standard ones.
 */
internal fun ColorScheme.trueBlack(lines: Color = TrueBlackLines): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    outlineVariant = lines,
)
