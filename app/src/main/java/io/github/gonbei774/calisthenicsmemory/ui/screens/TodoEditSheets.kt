@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.semantics.contentDescription
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import androidx.compose.foundation.layout.Box
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalInfoRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowMenu
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.aspectRatio
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.rememberToday

@Composable
internal fun RepeatDaysLabel(repeat: TodoRepeat) {
    if (repeat.days.isEmpty()) return
    val entry = TodoTask(referenceId = 0, sortOrder = 0, repeatDays = repeat.days, cycleLength = repeat.cycleLength, cycleStart = repeat.cycleStart)
    val dayNumbers = entry.getRepeatDayNumbers()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Text(
        text = if (entry.isCycle()) {
            pluralStringResource(R.plurals.todo_cycle_days, dayNumbers.size, dayNumbers.joinToString(", "), entry.cycleLength!!)
        } else {
            dayNumbers.joinToString(" ") { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.SHORT, locale) }
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 2.dp)
    )
    val today = rememberToday()
    val next = (1L..31L).map { today.plusDays(it) }.firstOrNull { entry.repeatsOn(it) } ?: return
    val format = java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMEd"), locale)
    Text(
        stringResource(R.string.todo_next_date, next.format(format)),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Seven equal circles that shrink to fit narrow screens instead of clipping the last day. */
@Composable
private fun RepeatDayPicker(selectedDays: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // In display order from the chosen first day; stored numbers stay ISO (Monday = 1).
        weekDaysFrom(firstDayOfWeek()).map { it.value }.forEach { dayNum ->
            val dayName = java.time.DayOfWeek.of(dayNum).getDisplayName(java.time.format.TextStyle.NARROW, locale)
            val fullName = java.time.DayOfWeek.of(dayNum).getDisplayName(java.time.format.TextStyle.FULL, locale)
            val isSelected = dayNum in selectedDays
            Surface(
                // One letter names several days: a screen reader hears the whole name.
                modifier = Modifier.weight(1f).aspectRatio(1f).semantics { contentDescription = fullName; role = Role.Checkbox },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                checked = isSelected,
                onCheckedChange = { onChange(if (it) selectedDays + dayNum else selectedDays - dayNum) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * What the repeat sheets edit: the weekdays, or days of a cycle of [length] days. Saving a cycle sets its start so
 * that today is day [todayDay]; the start is kept when neither the length nor that day was touched.
 */
@Stable
internal class RepeatDraft(initial: TodoRepeat, private val today: java.time.LocalDate) {
    private val probe = TodoTask(referenceId = 0, sortOrder = 0, repeatDays = initial.days, cycleLength = initial.cycleLength, cycleStart = initial.cycleStart)
    private val startDay = probe.cycleDayOn(today)
    var cycle by mutableStateOf(probe.isCycle())
    var length by mutableIntStateOf(if (probe.isCycle()) probe.cycleLength!! else 7)
    var todayDay by mutableIntStateOf(startDay ?: 1)
    var weekDays by mutableStateOf(if (probe.isCycle()) emptySet() else TodoTask.parseRepeatDays(initial.days).toSet())
    var cycleDays by mutableStateOf(if (probe.isCycle()) probe.getRepeatDayNumbers().toSet() else emptySet())

    /** A cycle with no day chosen: saving it would make the To Do a one-off without a word. */
    val needsDay get() = cycle && cycleDays.none { it <= length }

    fun toRepeat(): TodoRepeat {
        if (!cycle) return TodoRepeat(weekDays.sorted().joinToString(","))
        val days = cycleDays.filter { it <= length }.sorted().joinToString(",")
        if (days.isEmpty()) return TodoRepeat()
        val keep = probe.isCycle() && length == probe.cycleLength && todayDay == startDay
        return TodoRepeat(days, length, if (keep) probe.cycleStart else today.minusDays((todayDay - 1).toLong()).toString())
    }
}

/** Weekdays or a day cycle, with the controls for the one chosen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RepeatEditor(draft: RepeatDraft) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        KalConnectedChoice(
            options = listOf(false, true),
            selected = draft.cycle,
            onSelect = { it?.let { cycle -> draft.cycle = cycle } },
            label = { stringResource(if (it) R.string.todo_repeat_cycle else R.string.todo_repeat_weekly) },
                    )
        if (!draft.cycle) {
            RepeatDayPicker(draft.weekDays) { draft.weekDays = it }
        } else {
            LabelledNumberStepper(
                label = stringResource(R.string.todo_repeat_cycle_length),
                value = draft.length.toString(),
                onValueChange = { typed ->
                    typed.toIntOrNull()?.let {
                        draft.length = it
                        draft.todayDay = draft.todayDay.coerceAtMost(it)
                        draft.cycleDays = draft.cycleDays.filter { d -> d <= it }.toSet()
                    }
                },
                range = TodoTask.MIN_CYCLE_LENGTH..TodoTask.MAX_CYCLE_LENGTH,
                unit = stringResource(R.string.unit_days),
                            )
            Text(
                stringResource(R.string.todo_repeat_cycle_days),
                Modifier,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                (1..draft.length).forEach { day ->
                    FilterChip(
                        selected = day in draft.cycleDays,
                        onClick = { draft.cycleDays = if (day in draft.cycleDays) draft.cycleDays - day else draft.cycleDays + day },
                        label = { Text(day.toString()) },
                    )
                }
            }
            if (draft.needsDay) Text(stringResource(R.string.todo_repeat_needs_day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            LabelledNumberStepper(
                label = stringResource(R.string.todo_repeat_today_is),
                value = draft.todayDay.toString(),
                onValueChange = { typed -> typed.toIntOrNull()?.let { draft.todayDay = it.coerceIn(1, draft.length) } },
                range = 1..draft.length,
                unit = stringResource(R.string.todo_repeat_today_of, draft.length),
                            )
        }
    }
}

/** The days several To Dos repeat on at once; none selected makes them one-off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RepeatSheet(onSave: (TodoRepeat) -> Unit, onDismiss: () -> Unit, initial: TodoRepeat = TodoRepeat()) {
    val draft = remember { RepeatDraft(initial, AppClock.today()) }
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.todo_repeat_title)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            RepeatEditor(draft)
            KalButton(stringResource(R.string.todo_repeat_save), { onSave(draft.toRepeat()) }, modifier = Modifier.fillMaxWidth().padding(top = Spacing.l), enabled = !draft.needsDay)
        }
    }
}

/** Pick several To Dos, each on its own card, to set their days or delete them together. */
@Composable
internal fun SelectTodos(
    tasks: List<TodoTask>,
    nameOf: (TodoTask) -> String?,
    picked: Set<Long>,
    onToggle: (Long) -> Unit,
    onDone: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        KalTonalButton(stringResource(R.string.todo_select_done), onDone, modifier = Modifier.align(Alignment.End).padding(horizontal = Spacing.l))
        val rows = tasks.map { task ->
            val kind = when (task.type) {
                TodoTask.TYPE_GROUP -> R.string.todo_tab_groups
                TodoTask.TYPE_PROGRAM -> R.string.todo_tab_programs
                TodoTask.TYPE_INTERVAL -> R.string.todo_tab_intervals
                else -> R.string.todo_tab_exercises
            }
            val name = nameOf(task)
            Triple(task.id, name ?: stringResource(kind), if (name != null) stringResource(kind) else null)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { CheckList(rows, picked, onToggle) }
        if (picked.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                KalTonalButton(stringResource(R.string.todo_repeat_title), onRepeat, modifier = Modifier.weight(1f))
                KalDestructiveButton(
                    label = stringResource(R.string.delete),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    icon = AppIcons.Delete,
                )
            }
        }
    }
}

/** Edit a To Do: change the item it points at and the days it repeats. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditTaskSheet(
    kindLabel: String,
    currentName: String?,
    currentRepeat: TodoRepeat,
    currentId: Long,
    choices: List<Pair<Long, String>>,
    onSave: (Long, TodoRepeat) -> Unit,
    onDismiss: () -> Unit
) {
    val draft = remember(currentRepeat) { RepeatDraft(currentRepeat, AppClock.today()) }
    var itemId by remember(currentId) { mutableLongStateOf(currentId) }
    var changing by remember { mutableStateOf(false) }
    val itemName = choices.firstOrNull { it.first == itemId }?.second ?: currentName.takeIf { itemId == currentId }

    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.edit)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                val head = itemName ?: kindLabel
                val kind = if (itemName != null) kindLabel else null
                val shape = ListItemDefaults.segmentedShapes(0, if (changing) choices.size + 1 else 1)
                if (choices.isEmpty()) KalInfoRow(head, shape, supporting = kind)
                else KalListRow(head, shape, { changing = !changing }, supporting = kind, trailing = {
                    Icon(if (changing) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = stringResource(R.string.todo_change_item))
                })
                AnimatedVisibility(changing, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                        choices.forEachIndexed { index, (id, name) ->
                            KalListRow(
                                name, ListItemDefaults.segmentedShapes(index + 1, choices.size + 1), { itemId = id; changing = false },
                                modifier = Modifier.semantics { selected = id == itemId; role = Role.RadioButton },
                                trailing = { RadioButton(selected = id == itemId, onClick = null) },
                            )
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.todo_repeat_title),
                Modifier.padding(top = Spacing.m, bottom = Spacing.s),
                style = MaterialTheme.typography.titleMedium,
            )
            RepeatEditor(draft)
            KalButton(stringResource(R.string.todo_repeat_save), { onSave(itemId, draft.toRepeat()) }, modifier = Modifier.fillMaxWidth().padding(top = Spacing.l), enabled = !draft.needsDay)
        }
    }
}

/** A task's actions, visible on every card (long-press and swipe stay as shortcuts). */
@Composable
internal fun TaskMenu(onRepeat: () -> Unit, onDelete: () -> Unit) {
    RowMenu(
        listOf(
            RowAction(stringResource(R.string.edit), AppIcons.Edit, onRepeat),
            RowAction(stringResource(R.string.delete), AppIcons.Delete, onDelete, destructive = true),
        )
    )
}
