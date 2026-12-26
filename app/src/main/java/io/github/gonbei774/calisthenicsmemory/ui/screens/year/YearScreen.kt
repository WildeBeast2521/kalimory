package io.github.gonbei774.calisthenicsmemory.ui.screens.year

import androidx.compose.foundation.layout.BoxWithConstraints
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatYearMonth
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.border
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalInfoRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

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
    // The same data as the squares, week by week, for anyone the squares do not serve (docs/ux.md).
    var asList by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { KalLargeTopBar(title = stringResource(R.string.year_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            item { Text(stringResource(R.string.year_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                KalConnectedChoice(
                    options = listOf(stringResource(R.string.tab_calendar), stringResource(R.string.tab_list)),
                    selected = if (asList) 1 else 0,
                    onSelect = { asList = it == 1 },
                )
            }
            if (asList) item { Weeks(heat, locale) } else {
                item { Grid(heat, locale) }
                item { Legend(heat) }
            }
            if (heat.months.isNotEmpty()) item {
                KalListGroup(heat.months.size) { index, shapes ->
                    val m = heat.months[index]
                    val key = m.month.toString()
                    val expanded = (index == 0) != (key in flipped)
                    val state = stringResource(if (expanded) R.string.whats_new_expanded else R.string.whats_new_collapsed)
                    // One column, so the group's gap does not jump while the days open and close.
                    Column {
                        KalListRow(
                            formatYearMonth(m.month, locale),
                            shapes,
                            onClick = { flipped = if (key in flipped) flipped - key else flipped + key },
                            modifier = Modifier.semantics { heading(); stateDescription = state },
                            supporting = pluralStringResource(R.plurals.weekly_review_days, m.days, m.days) + " · " + pluralStringResource(R.plurals.set_count, m.sets, m.sets),
                            trailing = { Icon(if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        )
                        AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                            val format = remember(locale) {
                                DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMEEEEd"), locale)
                            }
                            KalListGroup(m.trainedDays.size, Modifier.padding(start = Spacing.l, top = SegmentGap)) { i, dayShapes ->
                                val day = m.trainedDays[i]
                                KalListRow(
                                    day.date.format(format),
                                    dayShapes,
                                    onClick = { onOpenDay(day.date) },
                                    supporting = pluralStringResource(R.plurals.set_count, day.sets, day.sets),
                                    leading = { Square(day.level, Spacing.m) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A key to the squares: no training, then four steps with the set counts each covers. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Legend(heat: YearHeat) {
    val busiest = heat.weeks.maxOf { week -> week.maxOf { it?.sets ?: 0 } }
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        @Composable
        fun entry(level: Int, label: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Square(level, 14.dp)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        entry(0, stringResource(R.string.year_no_training))
        (1..4).forEach { level ->
            val range = YearHeatmap.setsFor(level, busiest)
            if (!range.isEmpty()) {
                val count = if (range.first == range.last) "${range.first}" else "${range.first}–${range.last}"
                entry(level, pluralStringResource(R.plurals.year_legend_sets, range.last, count))
            }
        }
    }
}

/** The squares as a list: every week with training, newest first. */
@Composable
private fun Weeks(heat: YearHeat, locale: java.util.Locale) {
    val format = remember(locale) { DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd"), locale) }
    val trainedWeeks = heat.weeks.asReversed().mapNotNull { week ->
        val trained = week.filterNotNull().filter { it.sets > 0 }
        if (trained.isEmpty()) null else week to trained
    }
    KalListGroup(trainedWeeks.size) { index, shapes ->
        val (week, trained) = trainedWeeks[index]
        val sets = trained.sumOf { it.sets }
        KalInfoRow(
            stringResource(R.string.year_week_of, week.first()!!.date.format(format)),
            shapes,
            supporting = pluralStringResource(R.plurals.weekly_review_days, trained.size, trained.size) + " · " + pluralStringResource(R.plurals.set_count, sets, sets),
        )
    }
}

private fun heatColor(level: Int, rest: Color, ramp: List<Color>): Color = if (level == 0) rest else ramp[level]

/** One day's square outside the grid; bordered because the low steps are faint on a surface. */
@Composable
private fun Square(level: Int, size: Dp) = Box(
    Modifier.size(size)
        .background(heatColor(level, MaterialTheme.colorScheme.surfaceContainerHigh, LocalKalColors.current.heat), MaterialTheme.shapes.extraSmall)
        .border(1.dp, LocalKalColors.current.border, MaterialTheme.shapes.extraSmall),
)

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
    val kal = LocalKalColors.current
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
            // Shown in whole weeks, so that the oldest column on screen is never cut in half.
            BoxWithConstraints(Modifier.weight(1f)) {
                val shown = with(density) { (kotlin.math.floor(maxWidth.toPx() / slot) * slot).toDp() }
                Box(Modifier.width(shown).horizontalScroll(scroll)) {
                    Canvas(
                        Modifier
                            .width(with(density) { widthPx.toDp() }).height(with(density) { heightPx.toDp() })
                            .semantics { contentDescription = summary },
                    ) {
                        // Mirrored in right-to-left, so the oldest week is still at the start edge.
                        fun slotX(week: Int) = if (rtl) widthPx - (week + 1) * slot else week * slot
                        heat.weeks.forEachIndexed { w, week ->
                            week.forEachIndexed { d, day ->
                                if (day != null) {
                                    val x = slotX(w) + if (rtl) gap else 0f
                                    val y = top + d * slot
                                    drawRoundRect(heatColor(day.level, rest, kal.heat), Offset(x, y), Size(cell, cell), CornerRadius(cell / 4))
                                    // Inset by half its width, so the outline stays out of the gap.
                                    val line = 1.dp.toPx()
                                    drawRoundRect(kal.border, Offset(x + line / 2, y + line / 2), Size(cell - line, cell - line), CornerRadius(cell / 4), style = Stroke(line))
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
    }
}
