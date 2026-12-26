package io.github.gonbei774.calisthenicsmemory.ui.design.component

import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.navigation.WidthClass
import io.github.gonbei774.calisthenicsmemory.ui.navigation.rememberWidthClass

/** The large title for the tab roots and major pages; on scroll it shrinks to one `titleLarge` line. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalLargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String = stringResource(R.string.back),
    subtitle: String? = null,
    /** A shape glyph before the title (docs/ux.md). */
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val large = isLargeFontScale()
    LargeFlexibleTopAppBar(
    title = {
        // The bar draws the title twice; the collapsed copy arrives in the small style.
        val small = MaterialTheme.typography.titleLarge
        val collapsed = LocalTextStyle.current.fontSize <= small.fontSize
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KalSpace.s)) {
            // Collapsed, the title and subtitle need the room; the glyph would sit off their centre.
            if (!collapsed) leading?.invoke()
            // Collapsed: one line shrunk to fit; at large text two, so that no word is ever lost.
            if (collapsed) Text(
                title,
                style = small,
                maxLines = if (large) 2 else 1,
                autoSize = TextAutoSize.StepBased(minFontSize = small.fontSize * 0.5f, maxFontSize = small.fontSize),
                modifier = Modifier.semantics { heading() },
            )
            else Text(title, style = MaterialTheme.typography.headlineLargeEmphasized, modifier = Modifier.semantics { heading() })
        }
    },
    subtitle = subtitle?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
    modifier = modifier,
    navigationIcon = { if (onBack != null) KalIconButton(AppIcons.Back, backDescription, onBack) },
    actions = actions,
    colors = barColors(),
    collapsedHeight = if (large) KalSpace.barHeightLargeText else TopAppBarDefaults.LargeAppBarCollapsedHeight,
    scrollBehavior = scrollBehavior,
)
}

/** The small pinned bar for editors and the workout flows: the title wraps, never cut, beside its actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KalTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String = stringResource(R.string.back),
    // Full-screen editors close rather than go back.
    backIcon: ImageVector = AppIcons.Back,
    actions: @Composable RowScope.() -> Unit = {},
) = Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
    Row(Modifier.fillMaxWidth().heightIn(min = KalSpace.barHeight).padding(horizontal = KalSpace.xxs), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) KalIconButton(backIcon, backDescription, onBack) else Spacer(Modifier.width(KalSpace.l))
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = KalSpace.xs).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** A top bar's confirming action, such as Save, as a tonal button that squeezes when pressed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TopBarAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(end = KalSpace.xs)) {
        Text(text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun barColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.background,
    // Wider windows keep a page in a column, where a tinted bar would be a stray band.
    scrolledContainerColor = if (rememberWidthClass() == WidthClass.Compact) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background,
)
