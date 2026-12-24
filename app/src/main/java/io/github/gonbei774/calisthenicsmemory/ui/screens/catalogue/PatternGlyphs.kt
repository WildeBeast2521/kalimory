package io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue

import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.ui.design.component.PatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/** The glyph shape for a movement family (docs/ux.md). */
internal fun MovementFamily.glyph(): PatternGlyph = when (this) {
    MovementFamily.PUSH -> PatternGlyph.Push
    MovementFamily.PULL -> PatternGlyph.Pull
    MovementFamily.LEGS -> PatternGlyph.Legs
    MovementFamily.CORE -> PatternGlyph.Core
    MovementFamily.CONDITIONING -> PatternGlyph.Conditioning
    MovementFamily.MOBILITY -> PatternGlyph.Mobility
    MovementFamily.BALANCE -> PatternGlyph.Balance
}

/** The symbol inside a movement family's glyph. */
@androidx.compose.runtime.Composable
internal fun MovementFamily.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    MovementFamily.PUSH -> AppIcons.PatternPush
    MovementFamily.PULL -> AppIcons.PatternPull
    MovementFamily.LEGS -> AppIcons.PatternLegs
    MovementFamily.CORE -> AppIcons.PatternCore
    MovementFamily.CONDITIONING -> AppIcons.PatternConditioning
    MovementFamily.MOBILITY -> AppIcons.PatternMobility
    MovementFamily.BALANCE -> AppIcons.PatternBalance
}
