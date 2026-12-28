package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.data.review.MuscleVolume
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListScope
import io.github.gonbei774.calisthenicsmemory.ui.navigation.ListPaneWidth
import java.util.Locale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalInfoRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import androidx.compose.foundation.selection.selectable
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.Row
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.data.v2.workIntervalsDone
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import org.json.JSONArray
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

@Composable
fun CalendarView(
    items: List<RecordItem>,
    exercises: List<Exercise>,
    onExerciseClick: (Exercise) -> Unit,
    focusDate: LocalDate? = null,
    onFocusShown: () -> Unit = {},
) {

    // Each day's sets (warm-ups left out, interval work counted) and what kinds of record it holds.
    val dayInfoMap = remember(items) {
        items.groupBy { it.date }.mapValues { (_, dayItems) ->
            DayInfo(
                sets = daySets(dayItems),
                items = dayItems
            )
        }
    }

    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    // The month a tap elsewhere (the year view, a week strip) asked for; the list scrolls to it.
    // A day kept when Android recreates the screen is one too, as its month loads after the first frame.
    var scrollTarget by remember { mutableStateOf(selectedDate) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // A day asked for elsewhere is scrolled into view, past the header and the month grid.
    var dayRequested by remember { mutableStateOf(false) }
    LaunchedEffect(focusDate) {
        if (focusDate != null) {
            dayRequested = true
            selectedDate = focusDate
            scrollTarget = focusDate
            onFocusShown()
        }
    }
    val today = rememberToday()
    val exerciseMap = remember(exercises) { exercises.associateBy { it.id } }

    // One month at a time, from the first month with a record to the current one.
    val months = remember(items, today) {
        val now = YearMonth.from(today)
        val data = items.mapNotNull { runCatching { YearMonth.from(LocalDate.parse(it.date)) }.getOrNull() }
            .filter { it.year in MuscleVolume.PLAUSIBLE_YEARS }
        val latest = maxOf(data.maxOrNull() ?: now, now)
        generateSequence(minOf(data.minOrNull() ?: now, now)) { it.plusMonths(1) }.takeWhile { it <= latest }.toList()
    }
    val pager = rememberPagerState(initialPage = months.lastIndex) { months.size }
    val scope = rememberCoroutineScope()
    // A day asked for elsewhere (the year view, Today's week) turns to its month.
    LaunchedEffect(months, scrollTarget) {
        val target = scrollTarget?.let { months.indexOf(YearMonth.from(it)) }?.takeIf { it >= 0 } ?: return@LaunchedEffect
        pager.scrollToPage(target)
        scrollTarget = null
    }
    // History loads after the first frame: stay on the newest month until the person turns the page.
    LaunchedEffect(months.size) { if (selectedDate == null) pager.scrollToPage(months.lastIndex) }
    LaunchedEffect(months) {
        snapshotFlow { pager.settledPage }.drop(1).collect { page ->
            val day = selectedDate
            if (scrollTarget == null && day != null && YearMonth.from(day) != months.getOrNull(page)) selectedDate = null
        }
    }
    val shown = months[pager.currentPage.coerceIn(months.indices)]
    val inShown = remember(items, shown) { items.filter { it.date.startsWith(shown.toString()) } }

    // Narrow sides keep seven day cells at 48 dp on a 360 dp phone.
    val listPadding = PaddingValues(horizontal = Spacing.m, vertical = Spacing.l)
    val listSpacing = Arrangement.spacedBy(Spacing.m)

    val month: LazyListScope.() -> Unit = {
        item(key = "month-header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedDate = null; scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, enabled = pager.currentPage > 0) {
                    Icon(AppIcons.Previous, contentDescription = stringResource(R.string.calendar_previous_month))
                }
                Text(
                    text = formatYearMonth(shown, LocalConfiguration.current.locales[0]),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = { selectedDate = null; scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, enabled = pager.currentPage < months.lastIndex) {
                    Icon(AppIcons.Forward, contentDescription = stringResource(R.string.calendar_next_month))
                }
            }
        }
        item(key = "month-grid") {
            HorizontalPager(state = pager, verticalAlignment = Alignment.Top) { page ->
                MonthGrid(
                    yearMonth = months[page],
                    today = today,
                    selectedDate = selectedDate,
                    dayInfoMap = dayInfoMap,
                    onDateClick = { date -> selectedDate = if (selectedDate == date) null else date },
                )
            }
        }
    }
    // The tapped day's workouts, else the whole month's, newest first.
    val dayList: LazyListScope.() -> Unit = {
        val days = selectedDate?.let { listOf(it.toString()) } ?: inShown.map { it.date }.distinct().sortedDescending()
        items(days, key = { "day-$it" }) { key ->
            val dayItems = dayInfoMap[key]?.items
            val date = runCatching { LocalDate.parse(key) }.getOrNull()
            // A chosen day with nothing on it still says which day it is.
            if (date != null && dayItems.isNullOrEmpty()) {
                SectionHeading(formatDate(date, LocalConfiguration.current.locales[0]))
            } else if (date != null && dayItems != null) {
                DayRecordSummary(date = date, items = dayItems, exerciseMap = exerciseMap, onExerciseClick = onExerciseClick)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // On a wide window the days stand beside the month (docs/ux.md).
        val sideBySide = maxWidth >= SideBySideMinWidth
        LaunchedEffect(dayRequested) {
            if (dayRequested) {
                // Beside the month the day already shows; in one column it is below the grid.
                listState.scrollToItem(if (sideBySide) 0 else 1)
                dayRequested = false
            }
        }
        if (sideBySide) {
            Row(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.width(ListPaneWidth).fillMaxHeight(), contentPadding = listPadding, verticalArrangement = listSpacing, content = month)
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = listState, contentPadding = listPadding, verticalArrangement = listSpacing, content = dayList)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = listPadding, verticalArrangement = listSpacing) {
                month()
                dayList()
            }
        }
    }
}

private val SideBySideMinWidth = 600.dp

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    dayInfoMap: Map<String, DayInfo>,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDay = firstDayOfWeek()
    Column {
        // Weekday header.
        val locale = LocalConfiguration.current.locales[0]
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDaysFrom(firstDay).forEach { day ->
                FitText(
                    text = day.getDisplayName(if (isLargeFontScale()) TextStyle.NARROW_STANDALONE else TextStyle.SHORT, locale),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Day grid.
        val firstDayOfMonth = yearMonth.atDay(1)
        // Columns start on the chosen first day of the week.
        val startOffset = (firstDayOfMonth.dayOfWeek.value - firstDay.value + 7) % 7
        val daysInMonth = yearMonth.lengthOfMonth()
        val totalCells = startOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        val fullDateFormat = remember(locale) { java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL).withLocale(locale) }

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val dayOfMonth = cellIndex - startOffset + 1

                    if (dayOfMonth in 1..daysInMonth) {
                        val date = yearMonth.atDay(dayOfMonth)
                        val dateKey = date.toString()
                        val dayInfo = dayInfoMap[dateKey]
                        val isToday = date == today
                        val isSelected = date == selectedDate

                        val sets = dayInfo?.sets ?: 0
                        val fullDate = date.format(fullDateFormat)
                        DayCell(
                            dayOfMonth = dayOfMonth,
                            description = if (sets > 0) "$fullDate, ${pluralStringResource(R.plurals.set_count, sets, sets)}" else fullDate,
                            isToday = isToday,
                            isSelected = isSelected,
                            sets = dayInfo?.sets ?: 0,
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

private data class DayInfo(
    val sets: Int,
    val items: List<RecordItem>
)

@Composable
private fun DayCell(
    dayOfMonth: Int,
    /** The full date and what was done, for a screen reader: the cell shows bare numbers. */
    description: String,
    isToday: Boolean,
    isSelected: Boolean,
    sets: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .then(if (isSelected) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier)
            .then(if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Text(
            text = dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
        )
        // Up to three stones for the day's sets, and the count when there are more.
        if (sets > 0) DayStones(sets, Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
    }
}

@Composable
private fun DayRecordSummary(
    date: LocalDate,
    items: List<RecordItem>,
    exerciseMap: Map<Long, Exercise>,
    onExerciseClick: (Exercise) -> Unit
) {
    // One row per exercise with its sets together, then one per interval workout.
    val exercises = items.filterIsInstance<RecordItem.Session>()
        .groupBy { it.session.exerciseId }
        .map { (id, sessions) -> id to sessions.sumOf { item -> item.session.records.count { it.countsAsWork } } }
    val intervals = items.filterIsInstance<RecordItem.Interval>()
    KalListGroup(count = exercises.size + intervals.size, header = formatDate(date, LocalConfiguration.current.locales[0])) { i, shapes ->
        if (i < exercises.size) {
            val (id, sets) = exercises[i]
            val exercise = exerciseMap[id]
            KalListRow(
                headline = exercise?.name ?: "?",
                supporting = pluralStringResource(R.plurals.set_count, sets, sets),
                shapes = shapes,
                onClick = { exercise?.let(onExerciseClick) },
            )
        } else {
            val record = intervals[i - exercises.size].record
            val names = remember(record.exercisesJson) {
                runCatching { JSONArray(record.exercisesJson).let { arr -> List(arr.length()) { arr.getString(it) } } }.getOrDefault(emptyList())
            }
            KalInfoRow(
                headline = record.programName,
                supporting = names.joinToString(", ").ifEmpty { null },
                shapes = shapes,
                trailing = { Text(pluralStringResource(R.plurals.interval_rounds_progress, record.rounds, record.completedRounds, record.rounds), style = MaterialTheme.typography.labelLarge) },
            )
        }
    }
}

/** Sets done in these records: work sets of workouts (warm-ups left out) and the work intervals of interval workouts. */
internal fun daySets(items: List<RecordItem>): Int =
    items.sumOf { item ->
        when (item) {
            is RecordItem.Session -> item.session.records.count { it.countsAsWork }
            is RecordItem.Interval -> intervalWorkSets(item.record)
        }
    }

private fun intervalWorkSets(record: IntervalRecord): Int {
    val exerciseCount = try {
        JSONArray(record.exercisesJson).length()
    } catch (e: Exception) {
        0
    }
    return record.workIntervalsDone(exerciseCount)
}

/** A day's sets as a small cairn: three stones at most, then the count beside it. */
@Composable
private fun DayStones(sets: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        KalCairn(
            List(sets.coerceAtMost(3)) { StoneSpec(it + 1L, StoneKind.Work) },
            description = "",
            cairnSize = CairnSize.Mini,
        )
        if (sets > 3) Text(sets.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "November 2026", "2026年11月", "novembre 2026": the locale's own year and month order. */
internal fun formatYearMonth(yearMonth: YearMonth, locale: Locale = Locale.getDefault()): String {
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMM")
    return java.time.format.DateTimeFormatter.ofPattern(pattern, locale).format(yearMonth)
}
