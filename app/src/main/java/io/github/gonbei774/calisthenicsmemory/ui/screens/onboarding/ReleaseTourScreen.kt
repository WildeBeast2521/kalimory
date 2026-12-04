package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.TourEntry
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LOOP_MS = 2600
private const val PAUSE_MS = 900L

/**
 * A full-screen tour of what a release adds: one page per feature with a small moving picture, what
 * it is, how it works and how to use it. Shown after an update that has pages, and again from the
 * What's new sheet. It asks for nothing, Skip is always there, and the picture stands still when
 * the system's animations are off. [animate] lets tests hold the pictures still.
 */
@Composable
fun ReleaseTourScreen(
    pages: List<TourEntry>,
    onClose: () -> Unit,
    onAllChanges: () -> Unit,
    animate: Boolean = motionEnabled(),
) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.size - 1
    BackHandler {
        if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onClose()
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) OutlinedButton(onClick = onClose) { Text(stringResource(R.string.guide_skip)) }
            else Spacer(Modifier.height(Spacing.xxxl))
        }
        Box(Modifier.weight(1f)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
                val position = stringResource(R.string.guide_page_position, index + 1, pages.size)
                val visible = pager.currentPage == index
                GuidePage(visible = visible, position = position) { TourPage(pages[index], visible && animate, animate) }
            }
            // A page that scrolls fades out at the bottom instead of being cut through a line of text.
            Spacer(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(Spacing.xl)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))),
            )
        }
        Spacer(Modifier.height(Spacing.s))
        PageDots(pager.currentPage, pages.size)
        Spacer(Modifier.height(Spacing.l))
        if (last) {
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl + Spacing.s)) {
                Text(stringResource(R.string.tour_done), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(Spacing.s))
            OutlinedButton(onClick = onAllChanges, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl + Spacing.s)) {
                Text(stringResource(R.string.tour_all_changes), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Button(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl + Spacing.s),
            ) {
                Text(stringResource(R.string.guide_next), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun TourPage(entry: TourEntry, playing: Boolean, animate: Boolean) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(playing, animate) {
        if (!playing) { progress.snapTo(1f); return@LaunchedEffect }
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(LOOP_MS, easing = LinearEasing))
            delay(PAUSE_MS)
        }
    }
    TourScene(entry.visual, progress.value)
    Text(
        stringResource(R.string.tour_title_fmt, entry.milestone),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Title(stringResource(entry.title))
    TourPart(R.string.tour_what_label, entry.what)
    TourPart(R.string.tour_how_label, entry.how)
    TourPart(R.string.tour_use_label, entry.use)
}

@Composable
private fun TourPart(label: Int, text: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
        Body(stringResource(text))
    }
}
