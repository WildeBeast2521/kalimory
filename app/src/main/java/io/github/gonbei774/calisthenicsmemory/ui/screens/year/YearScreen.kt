package io.github.gonbei774.calisthenicsmemory.ui.screens.year

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import java.time.format.TextStyle

/**
 * The last year as one square per day, shaded by sets, so a streak or a gap shows at a glance. A tap
 * on a square opens that day in the calendar. The squares are small, so the months below are the way in
 * for screen readers and for a thumb: each opens the calendar at its first trained day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit, onOpenDay: (LocalDate) -> Unit) {
    val history by viewModel.history.collectAsState()
    val intervalHistory by viewModel.intervalHistory.collectAsState()
    val today = rememberToday()
    val firstDay = firstDayOfWeek()
    val locale = LocalConfiguration.current.locales[0]
    val heat = remember(history, intervalHistory, today, firstDay) {
        YearHeatmap.of(today, firstDay, history, intervalHistory.map { it.record.date to it.completedSets })
    }
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CalmTopBar(title = stringResource(R.string.year_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            item { Text(stringResource(R.string.year_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { Grid(heat, onOpenDay) }
            if (heat.months.isNotEmpty()) item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(vertical = Spacing.s)) {
                        heat.months.forEach { m ->
                            ListRow(
                                title = m.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + m.month.year,
                                supporting = pluralStringResource(R.plurals.weekly_review_days, m.days, m.days) + " · " + pluralStringResource(R.plurals.set_count, m.sets, m.sets),
                                leadingSize = Spacing.xs,
                                onClick = { onOpenDay(m.first) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The squares, oldest week on the left, scrolled to today. Drawn on one canvas: 371 tappable nodes would be 371 things to read. */
@Composable
private fun Grid(heat: YearHeat, onOpenDay: (LocalDate) -> Unit) {
    val density = LocalDensity.current
    val cell = with(density) { Spacing.m.toPx() }
    val gap = with(density) { Spacing.xs.toPx() }
    val rest = MaterialTheme.colorScheme.surfaceContainerHigh
    val busy = MaterialTheme.colorScheme.primary
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val summary = pluralStringResource(R.plurals.weekly_review_days, heat.daysTrained, heat.daysTrained)
    val width = with(density) { ((cell + gap) * heat.weeks.size).toDp() }
    val height = with(density) { ((cell + gap) * 7).toDp() }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Canvas(
            Modifier
                .horizontalScroll(scroll)
                .padding(Spacing.l)
                .width(width).height(height)
                .semantics { contentDescription = summary }
                .pointerInput(heat) {
                    detectTapGestures { at ->
                        val week = (at.x / (cell + gap)).toInt()
                        val day = (at.y / (cell + gap)).toInt()
                        heat.weeks.getOrNull(week)?.getOrNull(day)?.let { onOpenDay(it.date) }
                    }
                },
        ) {
            heat.weeks.forEachIndexed { w, week ->
                week.forEachIndexed { d, day ->
                    if (day != null) {
                        drawRoundRect(
                            color = if (day.level == 0) rest else lerp(rest, busy, 0.25f + 0.25f * day.level),
                            topLeft = Offset(w * (cell + gap), d * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell / 4),
                        )
                    }
                }
            }
        }
    }
}
