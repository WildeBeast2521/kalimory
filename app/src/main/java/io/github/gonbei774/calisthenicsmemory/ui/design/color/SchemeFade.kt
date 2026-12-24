package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** The scheme [t] of the way to [other], every role blended; for the change from one theme to another (docs/ux.md). */
internal fun ColorScheme.fadeTo(other: ColorScheme, t: Float): ColorScheme {
    fun role(of: ColorScheme.() -> Color): Color = lerp(of(), other.of(), t)
    return copy(
        primary = role { primary }, onPrimary = role { onPrimary }, primaryContainer = role { primaryContainer },
        onPrimaryContainer = role { onPrimaryContainer }, inversePrimary = role { inversePrimary }, secondary = role { secondary },
        onSecondary = role { onSecondary }, secondaryContainer = role { secondaryContainer }, onSecondaryContainer = role { onSecondaryContainer },
        tertiary = role { tertiary }, onTertiary = role { onTertiary }, tertiaryContainer = role { tertiaryContainer },
        onTertiaryContainer = role { onTertiaryContainer }, background = role { background }, onBackground = role { onBackground },
        surface = role { surface }, onSurface = role { onSurface }, surfaceVariant = role { surfaceVariant },
        onSurfaceVariant = role { onSurfaceVariant }, surfaceTint = role { surfaceTint }, inverseSurface = role { inverseSurface },
        inverseOnSurface = role { inverseOnSurface }, error = role { error }, onError = role { onError },
        errorContainer = role { errorContainer }, onErrorContainer = role { onErrorContainer }, outline = role { outline },
        outlineVariant = role { outlineVariant }, scrim = role { scrim }, surfaceBright = role { surfaceBright },
        surfaceDim = role { surfaceDim }, surfaceContainer = role { surfaceContainer }, surfaceContainerHigh = role { surfaceContainerHigh },
        surfaceContainerHighest = role { surfaceContainerHighest }, surfaceContainerLow = role { surfaceContainerLow }, surfaceContainerLowest = role { surfaceContainerLowest },
        primaryFixed = role { primaryFixed }, primaryFixedDim = role { primaryFixedDim }, onPrimaryFixed = role { onPrimaryFixed },
        onPrimaryFixedVariant = role { onPrimaryFixedVariant }, secondaryFixed = role { secondaryFixed }, secondaryFixedDim = role { secondaryFixedDim },
        onSecondaryFixed = role { onSecondaryFixed }, onSecondaryFixedVariant = role { onSecondaryFixedVariant }, tertiaryFixed = role { tertiaryFixed },
        tertiaryFixedDim = role { tertiaryFixedDim }, onTertiaryFixed = role { onTertiaryFixed }, onTertiaryFixedVariant = role { onTertiaryFixedVariant },
    )
}
