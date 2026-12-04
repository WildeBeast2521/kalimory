package io.github.gonbei774.calisthenicsmemory.ui.screens.year

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import java.time.format.TextStyle

/**
 * The last year as one square per day, shaded by sets, so a streak or a gap shows at a glance. The
 * squares are an overview, not buttons: they are too small to hit one by one. The months below open
 * to list their trained days, and a day opens in the calendar.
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
    // The newest month starts open and the rest closed; this keeps the months the person flipped, since the
    // history may still be loading when the screen first appears.
    var flipped by rememberSaveable { mutableStateOf(listOf<String>()) }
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
            item { Grid(heat, locale) }
            if (heat.months.isNotEmpty()) item {
                RowGroup {
                    heat.months.forEach { m ->
                        val key = m.month.toString()
                        val expanded = (m === heat.months.first()) != (key in flipped)
                        val state = stringResource(if (expanded) R.string.whats_new_expanded else R.string.whats_new_collapsed)
                        ListRow(
                            title = m.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + m.month.year,
                            supporting = pluralStringResource(R.plurals.weekly_review_days, m.days, m.days) + " · " + pluralStringResource(R.plurals.set_count, m.sets, m.sets),
                            modifier = Modifier.semantics { heading(); stateDescription = state },
                            onClick = { flipped = if (key in flipped) flipped - key else flipped + key },
                            trailing = { Icon(if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        )
                        AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                            Column {
                                val format = remember(locale) {
                                    DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMEEEEd"), locale)
                                }
                                val rest = MaterialTheme.colorScheme.surfaceContainerHigh
                                val busy = MaterialTheme.colorScheme.primary
                                m.trainedDays.forEach { day ->
                                    ListRow(
                                        title = day.date.format(format),
                                        supporting = pluralStringResource(R.plurals.set_count, day.sets, day.sets),
                                        modifier = Modifier.padding(start = Spacing.l),
                                        leading = { Box(Modifier.size(Spacing.m).background(heatColor(day.level, rest, busy), MaterialTheme.shapes.extraSmall)) },
                                        onClick = { onOpenDay(day.date) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun heatColor(level: Int, rest: Color, busy: Color): Color = if (level == 0) rest else lerp(rest, busy, 0.25f + 0.25f * level)

/**
 * The squares: a column a week, read top to bottom from the first day of the week, oldest week at the
 * start edge and today at the end, scrolled to today. Month names sit over the week that holds the 1st
 * and weekday names stay beside the squares. Drawn on one canvas: 371 nodes would be 371 things to read.
 */
@Composable
private fun Grid(heat: YearHeat, locale: java.util.Locale) {
    val density = LocalDensity.current
    val cell = with(density) { Spacing.m.toPx() }
    val gap = with(density) { Spacing.xs.toPx() }
    val rest = MaterialTheme.colorScheme.surfaceContainerHigh
    val busy = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val summary = pluralStringResource(R.plurals.weekly_review_days, heat.daysTrained, heat.daysTrained)

    val monthLabels = remember(heat, locale, labelStyle) {
        heat.monthStarts.map { (week, month) -> week to measurer.measure(month.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale), labelStyle) }
    }
    val rows = remember(heat, locale, labelStyle) {
        listOf(0, 3, 6).map { r -> r to measurer.measure(heat.weeks.first()[r]!!.date.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale), labelStyle) }
    }
    val labelHeight = remember(labelStyle) { measurer.measure("Mg", labelStyle).size.height.toFloat() }
    val sideWidth = (rows.maxOf { it.second.size.width }) + gap * 2
    val slot = cell + gap
    val widthPx = slot * heat.weeks.size
    val top = labelHeight + gap
    val heightPx = top + slot * 7
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(Spacing.l)) {
            Canvas(Modifier.width(with(density) { sideWidth.toDp() }).height(with(density) { heightPx.toDp() }).clearAndSetSemantics {}) {
                rows.forEach { (r, layout) ->
                    drawText(layout, topLeft = Offset(0f, top + r * slot + (cell - layout.size.height) / 2))
                }
            }
            Canvas(
                Modifier
                    .horizontalScroll(scroll)
                    .width(with(density) { widthPx.toDp() }).height(with(density) { heightPx.toDp() })
                    .semantics { contentDescription = summary },
            ) {
                // Mirrored in right-to-left, so the oldest week is still at the start edge.
                fun slotX(week: Int) = if (rtl) widthPx - (week + 1) * slot else week * slot
                heat.weeks.forEachIndexed { w, week ->
                    week.forEachIndexed { d, day ->
                        if (day != null) {
                            drawRoundRect(
                                color = heatColor(day.level, rest, busy),
                                topLeft = Offset(slotX(w) + if (rtl) gap else 0f, top + d * slot),
                                size = Size(cell, cell),
                                cornerRadius = CornerRadius(cell / 4),
                            )
                        }
                    }
                }
                // A name that would touch the one before it, or run off the end, is left out.
                var lastEnd = Float.NEGATIVE_INFINITY
                monthLabels.forEach { (w, layout) ->
                    val start = w * slot
                    val end = start + layout.size.width
                    if (start >= lastEnd + gap && end <= widthPx) {
                        drawText(layout, topLeft = Offset(if (rtl) widthPx - end else start, 0f))
                        lastEnd = end
                    }
                }
            }
        }
    }
}
