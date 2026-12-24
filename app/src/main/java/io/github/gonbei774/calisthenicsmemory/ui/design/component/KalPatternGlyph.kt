package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The movement-pattern glyphs; each library shape has exactly one meaning (docs/ux.md). */
enum class PatternGlyph { Push, Pull, Legs, Core, Conditioning, Mobility, Balance, Own }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PatternGlyph.shape(): Shape = when (this) {
    PatternGlyph.Push -> MaterialShapes.Triangle.toShape()
    PatternGlyph.Pull -> MaterialShapes.Arch.toShape()
    PatternGlyph.Legs -> MaterialShapes.Pill.toShape()
    PatternGlyph.Core -> MaterialShapes.Gem.toShape()
    PatternGlyph.Conditioning -> MaterialShapes.Sunny.toShape()
    PatternGlyph.Mobility -> MaterialShapes.Flower.toShape()
    PatternGlyph.Balance -> MaterialShapes.PuffyDiamond.toShape()
    PatternGlyph.Own -> CircleShape
}

/**
 * The shape and icon that say which kind of movement an exercise is. The shape helps recognition;
 * the label beside it carries the meaning, so the glyph is decorative unless [description] is set.
 */
@Composable
fun KalPatternGlyph(
    pattern: PatternGlyph,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    description: String? = null,
) {
    Box(
        modifier
            .size(size)
            .background(MaterialTheme.colorScheme.secondaryContainer, pattern.shape())
            .clearAndSetSemantics { if (description != null) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(size * 0.6f))
    }
}
