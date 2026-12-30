package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.PastDates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalMenuEntry
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDropdownMenu
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday

@Composable
fun RecordListView(
    items: List<RecordItem>,
    exercises: List<Exercise>,
    selectedExerciseFilter: Exercise?,
    onExerciseClick: (Exercise) -> Unit,
    onSessionLongPress: (SessionInfo) -> Unit,
    onDeleteClick: (SessionInfo) -> Unit,
    onIntervalEditClick: (RecordItem.Interval) -> Unit,
    onIntervalDeleteClick: (RecordItem.Interval) -> Unit,
    // With [items] empty: there are records, only not in the chosen period.
    hasOutsidePeriod: Boolean = false,
    onShowAll: () -> Unit = {},
) {
    val firstDay = firstDayOfWeek()
    val today = rememberToday()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val rows = remember(items, firstDay) {
        // Newest first, so the weeks come in order; one header opens each week.
        val weeks = items.groupBy { item ->
            runCatching { java.time.LocalDate.parse(item.date) }.getOrNull()?.let { d ->
                d.minusDays(((d.dayOfWeek.value - firstDay.value + 7) % 7).toLong())
            }
        }
        buildList<Any> {
            weeks.forEach { (start, inWeek) ->
                val workouts = inWeek.groupBy { item ->
                    if (item is RecordItem.Session) Triple(item.date, item.session.records.firstOrNull()?.workoutSessionId, item.time) else item
                }
                add(WeekHeader(start, workouts.size, daySets(inWeek)))
                workouts.values.forEach { group ->
                    val first = group.first()
                    if (first is RecordItem.Session) add(Workout(group.map { (it as RecordItem.Session).session })) else add(first)
                }
            }
        }
    }

    if (items.isEmpty() && hasOutsidePeriod) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.no_records_in_period), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            KalTonalButton(stringResource(R.string.show_all), onShowAll)
        }
    } else if (items.isEmpty() && selectedExerciseFilter == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.no_records_yet),
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Padding in the list, not around it, so rows scroll to the navigation bar instead of ending above it.
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_records_for_exercise),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = rows,
                    key = { row ->
                        when (row) {
                            is WeekHeader -> "w-${row.start}"
                            is Workout -> row.sessions.first().let { "s-${it.exerciseId}-${it.date}-${it.time}-${it.records.first().workoutSessionId}" }
                            is RecordItem.Interval -> row.v2SessionId?.let { "iv-$it" } ?: "i-${row.record.id}"
                            else -> row.hashCode()
                        }
                    }
                ) { row ->
                    Column(Modifier.animateItem().enterStagger()) {
                        if (row is WeekHeader) {
                            WeekHeading(row, today, firstDay, locale)
                            return@Column
                        }
                        if (row is Workout) {
                            WorkoutEntry(row.sessions, exercises, selectedExerciseFilter, onExerciseClick, onSessionLongPress, onDeleteClick)
                            return@Column
                        }
                        when (val item = row as RecordItem) {
                            is RecordItem.Session -> Unit // grouped into a Workout above
                            is RecordItem.Interval -> {
                                IntervalRecordCard(
                                    record = item.record,
                                    onEditClick = { onIntervalEditClick(item) },
                                    onDeleteClick = { onIntervalDeleteClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Workout(val sessions: List<SessionInfo>)

/** One workout: its cairn, exercises, when, and set count. A tap opens the whole workout in the editor. */
@Composable
private fun WorkoutEntry(
    sessions: List<SessionInfo>,
    exercises: List<Exercise>,
    selected: Exercise?,
    onExerciseClick: (Exercise) -> Unit,
    onEdit: (SessionInfo) -> Unit,
    onDelete: (SessionInfo) -> Unit,
) {
    val unknown = stringResource(R.string.unknown_exercise)
    val named = sessions.map { session -> session to exercises.find { it.id == session.exerciseId } }
    val records = sessions.flatMap { it.records }
    val sets = records.count { it.countsAsWork }
    // Warm-ups and skipped sets keep their own stones.
    val stones = records.take(8).mapIndexed { i, r ->
        StoneSpec(i + 1L, if (r.countsAsWork) StoneKind.Work else StoneKind.WarmUp)
    }
    val comments = sessions.map { it.comment }.filter { it.isNotBlank() }.distinct()
    var menuExpanded by remember { mutableStateOf(false) }
    KalListGroup(count = 1) { _, shapes -> KalListRow(
        headline = named.joinToString(", ") { it.second?.name ?: unknown },
        supporting = (listOf(displayDateTime(sessions.first().date, sessions.first().time) + " · " + pluralStringResource(R.plurals.set_count, sets, sets)) + comments).joinToString("\n"),
        shapes = shapes,
        onClick = { onEdit(sessions.first()) },
        leading = { KalCairn(stones, description = "", cairnSize = CairnSize.Small, maxHeight = 56.dp) },
        trailing = {
            Box {
                IconButton(onClick = { menuExpanded = true }) { Icon(AppIcons.More, contentDescription = stringResource(R.string.menu)) }
                val only = stringResource(R.string.show_only_this_exercise)
                val delete = stringResource(R.string.delete)
                KalDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, entries = buildList {
                    val alone = named.singleOrNull()?.second
                    if (alone != null && selected == null) add(KalMenuEntry(only, AppIcons.Search, { onExerciseClick(alone) }))
                    add(KalMenuEntry(stringResource(R.string.edit), AppIcons.Edit, { onEdit(sessions.first()) }))
                    // Each exercise is still deleted by itself, so the menu names which one.
                    named.forEach { (session, exercise) ->
                        val label = if (named.size == 1) delete else "$delete: ${exercise?.name ?: unknown}"
                        add(KalMenuEntry(label, AppIcons.Delete, { onDelete(session) }, destructive = true))
                    }
                })
            }
        },
    ) }
}

@Composable
fun IntervalRecordCard(
    record: IntervalRecord,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var exercisesExpanded by remember { mutableStateOf(false) }

    val exercises = remember(record.exercisesJson) {
        try {
            val arr = JSONArray(record.exercisesJson)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) { emptyList() }
    }

    val isFullCompletion = record.completedRounds == record.rounds

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: program name + action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.programName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = displayDateTime(record.date, record.time),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            AppIcons.More,
                            contentDescription = stringResource(R.string.menu),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    KalDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, entries = listOf(
                            KalMenuEntry(stringResource(R.string.edit), AppIcons.Edit, { onEditClick() }),
                            KalMenuEntry(stringResource(R.string.delete), AppIcons.Delete, { onDeleteClick() }, destructive = true),
                        ))
                }
            }

            // Comment
            if (!record.comment.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(AppIcons.Comment, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(
                        text = record.comment!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            // Settings & completion
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = MaterialTheme.shapes.extraSmall
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Completion status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.interval_rounds_progress, record.rounds, record.completedRounds, record.rounds),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isFullCompletion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isFullCompletion) {
                            Text(
                                text = stringResource(R.string.interval_record_complete),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.interval_record_partial),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Settings summary
                    Text(
                        text = stringResource(
                            R.string.interval_record_settings_format,
                            record.workSeconds,
                            record.restSeconds,
                            record.roundRestSeconds
                        ),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable exercise list
            if (exercises.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    onClick = { exercisesExpanded = !exercisesExpanded },
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.exercise_count, exercises.size, exercises.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            if (exercisesExpanded) AppIcons.ExpandMore
                            else AppIcons.Forward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedVisibility(exercisesExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                    Column {
                        Column(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            exercises.forEachIndexed { index, name ->
                                val doneRounds = if (isFullCompletion) {
                                    record.rounds
                                } else if (index < record.completedExercisesInLastRound) {
                                    record.completedRounds + 1
                                } else {
                                    record.completedRounds
                                }
                                val isExerciseComplete = doneRounds == record.rounds

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        fontSize = 13.sp,
                                        color = if (isExerciseComplete) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$doneRounds/${record.rounds}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExerciseComplete) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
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

// ========================================
// Interval Record Edit Dialog
// ========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalRecordEditDialog(
    record: IntervalRecord,
    onDismiss: () -> Unit,
    onConfirm: (IntervalRecord) -> Unit
) {
    var editDate by rememberSaveable(record.id) { mutableStateOf(record.date) }
    var editTime by rememberSaveable(record.id) { mutableStateOf(record.time) }
    var editComment by rememberSaveable(record.id) { mutableStateOf(record.comment ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    // A form collects input, so it is a sheet (docs/ux.md); the pickers stay dialogs.
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.edit_session_info), scrolls = true) {
        Column(Modifier.keyboardInsets(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                KalOutlinedButton(stringResource(R.string.date_format, formatStoredDate(editDate, androidx.compose.ui.platform.LocalConfiguration.current.locales[0])), { showDatePicker = true }, modifier = Modifier.fillMaxWidth())

                KalOutlinedButton(stringResource(R.string.time_format, formatStoredTime(LocalContext.current, editTime)), { showTimePicker = true }, modifier = Modifier.fillMaxWidth())

                OutlinedTextField(
                    value = editComment,
                    onValueChange = { editComment = it },
                    label = { Text(stringResource(R.string.interval_comment_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                KalOutlinedButton(stringResource(R.string.cancel), onDismiss, modifier = Modifier.weight(1f))
                KalButton(stringResource(R.string.save), {
                        onConfirm(record.copy(date = editDate, time = editTime, comment = editComment.ifBlank { null }))
                    }, modifier = Modifier.weight(1f))
            }
        }
    }

    // Date Picker
    if (showDatePicker) {
        val currentDate = try {
            LocalDate.parse(editDate, dateFormatter)
        } catch (e: Exception) {
            AppClock.today()
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentDate.toEpochDay() * 86400000,
            selectableDates = PastDates(),
        )

        BlockFolderSyncWhile()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val newDate = LocalDate.ofEpochDay(millis / 86400000)
                        editDate = newDate.format(dateFormatter)
                        runCatching { LocalTime.parse(editTime, timeFormatter) }.getOrNull()?.let {
                            editTime = AppClock.notInFuture(newDate, it).format(timeFormatter)
                        }
                    }
                    showDatePicker = false
                })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), { showDatePicker = false })
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Picker
    if (showTimePicker) {
        val currentTime = try {
            LocalTime.parse(editTime, timeFormatter)
        } catch (e: Exception) {
            AppClock.timeNow()
        }

        val timePickerState = rememberTimePickerState(
            initialHour = currentTime.hour,
            initialMinute = currentTime.minute,
            is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
        )

        KalAlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    val newTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    val day = runCatching { LocalDate.parse(editDate, dateFormatter) }.getOrNull()
                    editTime = (if (day == null) newTime else AppClock.notInFuture(day, newTime)).format(timeFormatter)
                    showTimePicker = false
                })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), { showTimePicker = false })
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

private data class WeekHeader(val start: java.time.LocalDate?, val workouts: Int, val sets: Int)

/** "This week · 52 sets": a week's heading in the list, with what was trained in it. */
@Composable
private fun WeekHeading(week: WeekHeader, today: java.time.LocalDate, firstDay: java.time.DayOfWeek, locale: java.util.Locale) {
    val start = week.start ?: return
    val thisWeek = today.minusDays(((today.dayOfWeek.value - firstDay.value + 7) % 7).toLong())
    val name = when (start) {
        thisWeek -> stringResource(R.string.weekly_review_this_week)
        thisWeek.minusWeeks(1) -> stringResource(R.string.weekly_review_last_week)
        else -> stringResource(R.string.weekly_review_range, formatDate(start, locale), formatDate(start.plusDays(6), locale))
    }
    Text(
        name + " · " + androidx.compose.ui.res.pluralStringResource(R.plurals.workout_count, week.workouts, week.workouts) + " · " + androidx.compose.ui.res.pluralStringResource(R.plurals.set_count, week.sets, week.sets),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
    )
}
