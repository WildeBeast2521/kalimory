package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalType
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalTypography

/** One type family everywhere (docs/ux.md): the theme's scale and numerals are Roboto Flex. */
val Typography = KalTypography

/**
 * The one bold element: workout counts and times, heavy and with
 * tabular figures so the digits do not shift as they change.
 */
val WorkoutNumerals = KalType.numeralLarge.copy(lineHeight = 104.sp, fontFeatureSettings = "tnum")

/**
 * The number voices (one numeral style per job, one loud number per screen). Weight and tracking
 * come from here, never from a screen. The unit beside a numeral is always titleMedium in
 * onSurfaceVariant, set on the numeral's baseline.
 */
object Numerals {
    /** The workout clock and rep counter: heavy, with tabular digits so they do not shift as they change. */
    val timer = WorkoutNumerals

    /** A statistic in a tile. */
    val stat = KalType.numeralStepper.copy(lineHeight = 36.sp)

    /** The value between a stepper's buttons; tabular so it does not jump as it changes. */
    val stepper = KalType.numeralStepper.copy(fontSize = 28.sp, lineHeight = 36.sp, fontFeatureSettings = "tnum")

    /** A number inside a line of text or a row. */
    val inline = KalTypography.titleMedium
}
