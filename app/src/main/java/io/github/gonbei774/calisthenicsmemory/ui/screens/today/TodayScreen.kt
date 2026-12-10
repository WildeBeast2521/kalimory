package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Rotation
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.data.progression.SuggestionReason
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.standardText
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.ui.screens.formatRecordsForClipboard
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.describe
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.rememberProgramSummaries
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.lastDoneText
import io.github.gonbei774.calisthenicsmemory.ui.theme.WorkoutNumerals
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.RollingNumber
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale

/**
 * Today (ADR 0004): the week at a glance, then the one thing to do next, then what else is
 * waiting, then what was done today. Only the next thing is loud; the rest stays quiet.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    viewModel: TrainingViewModel,
    onStartWorkout: () -> Unit,
    onStartProgram: () -> Unit,
    onStartInterval: () -> Unit,
    onLogPast: () -> Unit,
    onResume: (ResumableWorkout) -> Unit,
    onOpenTask: (TodoTask) -> Unit,
    onOpenToDo: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDay: (LocalDate) -> Unit = {},
    onStartExercise: (Long, Standard) -> Unit = { _, _ -> },
    onOpenChain: (String) -> Unit = {},
    onOpenWeeklyReview: () -> Unit = {},
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val exercises by viewModel.exercises.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val programs by viewModel.programs.collectAsState()
    val intervalPrograms by viewModel.intervalPrograms.collectAsState()
    val todoTasks by viewModel.todoTasks.collectAsState()
    val todoItems by viewModel.todoItems.collectAsState()
    val history by viewModel.history.collectAsState()
    val intervalHistory by viewModel.intervalHistory.collectAsState()
    val today = rememberToday()

    // Read each time Today is shown, so a workout finished or interrupted elsewhere is reflected.
    var resumeSources by remember { mutableStateOf<ResumeSources?>(null) }
    LaunchedEffect(Unit) {
        resumeSources = withContext(Dispatchers.IO) { ResumeSources.load(context) }
    }

    var showStartSheet by remember { mutableStateOf(false) }
    val startSheetLabel = stringResource(R.string.today_something_else)
    if (showStartSheet) {
        StartWorkoutSheet(
            onDismiss = { showStartSheet = false },
            onExercise = onStartWorkout,
            onProgram = onStartProgram,
            onInterval = onStartInterval,
            onLogPast = onLogPast,
        )
    }

    val exerciseNames = remember(exercises) { exercises.associate { it.id to it.name } }
    val groupNames = remember(groups) { groups.associate { it.id to it.name } }
    val programNames = remember(programs) { programs.associate { it.id to it.name } }
    val intervalNames = remember(intervalPrograms) { intervalPrograms.associate { it.id to it.name } }

    val resumable = remember(resumeSources, exerciseNames, programNames, intervalNames) {
        resumeSources?.let { resumableWorkouts(it, exerciseNames.keys, programNames.keys, intervalNames.keys) }.orEmpty()
    }
    val dueTasks = remember(todoTasks, today) { todoTasks.filter { it.isDueOn(today) } }

    val firstDay = firstDayOfWeek()
    val week = remember(today, firstDay) { weekOf(today, firstDay) }
    val trainedDays = remember(history, intervalHistory) {
        trainedDays(history.map { it.date } + intervalHistory.map { it.record.date })
    }
    val doneToday = remember(history, today) { TodayModel.doneOn(history, today) }
    val programSummaries = rememberProgramSummaries(viewModel, programs, exercises)
    val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
    val workoutLabel = stringResource(R.string.home_workout)
    val repsUnit = stringResource(R.string.unit_reps)
    val secondsUnit = stringResource(R.string.unit_seconds)
    // What a due exercise asks for (3 sets × 12 reps), when it has a target.
    @Composable
    fun exerciseDetail(exerciseId: Long): String {
        val exercise = exercisesById[exerciseId] ?: return workoutLabel
        val sets = exercise.targetSets ?: return workoutLabel
        val value = exercise.targetValue ?: return workoutLabel
        return targetText(sets, value, dynamic = exercise.type == "Dynamic", unilateral = exercise.laterality == "Unilateral")
    }
    val programLabel = stringResource(R.string.today_kind_program)
    val intervalLabel = stringResource(R.string.interval_kind)
    val groupLabel = stringResource(R.string.group)
    val savedForLater = stringResource(R.string.today_saved_for_later)
    // How big a program is (3 exercise(s) · ~13 min); "Program" until that is known.
    @Composable
    fun programDetail(programId: Long): String = programSummaries[programId].describe().ifEmpty { programLabel }

    val lastDone by viewModel.lastDone.collectAsState()
    data class Item(val icon: ImageVector, val name: String, val kind: String, val note: String? = null, val exercises: Int = 0, val open: () -> Unit)

    val resumeItems = resumable.map { workout ->
        when (workout) {
            is ResumableWorkout.Single ->
                Item(AppIcons.Workout, exerciseNames.getValue(workout.exerciseId), workoutLabel) { onResume(workout) }
            is ResumableWorkout.Program -> Item(
                AppIcons.Program,
                programNames.getValue(workout.programId),
                if (workout.savedByUser) "$programLabel · $savedForLater" else programLabel,
                exercises = programSummaries[workout.programId]?.exerciseCount ?: 0,
            ) { onResume(workout) }
            is ResumableWorkout.Interval ->
                Item(AppIcons.Interval, intervalNames.getValue(workout.programId), intervalLabel) { onResume(workout) }
        }
    }
    // The next program in the rotation, offered after what is due; nothing locks, and a day with a member done offers none.
    val rotationNote = stringResource(R.string.today_rotation_next)
    val rotationProgramId = remember(programs, lastDone, today) {
        Rotation.offer(Rotation.members(programs), lastDone.programStarts, today, java.time.ZoneId.systemDefault())
    }
    val rotationItems = listOfNotNull(
        rotationProgramId
            // A program already due as a To Do is shown there.
            ?.takeIf { id -> dueTasks.none { it.type == TodoTask.TYPE_PROGRAM && it.referenceId == id } }
            ?.let { id ->
                programNames[id]?.let { name ->
                    Item(AppIcons.Program, name, programDetail(id), rotationNote, exercises = programSummaries[id]?.exerciseCount ?: 0) {
                        onOpenTask(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = id, sortOrder = 0))
                    }
                }
            },
    )
    val dueItems = dueTasks.mapNotNull { task ->
        val (icon, name, kind) = when (task.type) {
            TodoTask.TYPE_EXERCISE -> Triple(AppIcons.Exercise, exerciseNames[task.referenceId], exerciseDetail(task.referenceId))
            TodoTask.TYPE_GROUP -> Triple(AppIcons.Group, groupNames[task.referenceId], groupLabel)
            TodoTask.TYPE_PROGRAM -> Triple(AppIcons.Program, programNames[task.referenceId], programDetail(task.referenceId))
            TodoTask.TYPE_INTERVAL -> Triple(AppIcons.Interval, intervalNames[task.referenceId], intervalLabel)
            // Tasks whose target is gone or whose type is unknown stay visible on the To Do screen.
            else -> return@mapNotNull null
        }
        // What is due is easier to judge knowing when it was last done.
        val note = when (task.type) {
            TodoTask.TYPE_EXERCISE -> lastDoneText(lastDone.exercises[task.referenceId])
            TodoTask.TYPE_PROGRAM -> lastDoneText(lastDone.programs[task.referenceId])
            TodoTask.TYPE_INTERVAL -> lastDoneText(lastDone.intervals[task.referenceId])
            else -> null
        }
        val items = todoItems[task.id].orEmpty()
        if (items.size > 1) {
            // An entry with several items opens the To Do list, where each item starts on its own.
            val done = items.count { if (task.isRepeating()) it.lastCompletedDate == today.toString() else it.lastCompletedDate != null }
            return@mapNotNull Item(
                AppIcons.Check, task.name ?: pluralStringResource(R.plurals.todo_first_and_more, items.size - 1, name ?: "", items.size - 1),
                pluralStringResource(R.plurals.todo_items_done, items.size, done, items.size), note = null, open = onOpenToDo,
            )
        }
        name?.let { Item(icon, it, kind, note, exercises = if (task.type == TodoTask.TYPE_PROGRAM) programSummaries[task.referenceId]?.exerciseCount ?: 0 else 0) { onOpenTask(task) } }
    } + rotationItems

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(Spacing.l)
            .padding(vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        // Date and title
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(PrimaryDestination.TODAY.label),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(AppIcons.Settings, contentDescription = stringResource(R.string.settings), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val trainedThisWeek = week.count { it in trainedDays }
        val goal = viewModel.weeklyGoal.collectAsState().value
        // With a weekly goal the week counts against it ("2 of 4"), else against its seven days.
        val weekSummary = when {
            goal == null -> stringResource(R.string.weekly_goal_days, trainedThisWeek)
            trainedThisWeek >= goal -> stringResource(R.string.today_week_goal_met, trainedThisWeek, goal)
            else -> stringResource(R.string.today_week_summary, trainedThisWeek, goal)
        }
        Column {
            // The week's work as one big number: the anchor of the page.
            // Interval work counts too: each work interval done is one set, as the summary counts it.
            val setsThisWeek = remember(history, intervalHistory, week) {
                TodayModel.setsInWeek(history, intervalHistory.map { it.record.date to it.completedSets }, week)
            }
            val setsLabel = pluralStringResource(R.plurals.today_week_sets, setsThisWeek)
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.clearAndSetSemantics { contentDescription = "$setsThisWeek $setsLabel" },
            ) {
                RollingNumber("$setsThisWeek", style = WorkoutNumerals.copy(fontSize = 64.sp, lineHeight = 68.sp), color = MaterialTheme.colorScheme.onBackground)
                Text(
                    setsLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.s, bottom = Spacing.m),
                )
            }
            Spacer(Modifier.height(Spacing.m))
            val plannedDays = remember(week, todoTasks) { TodayModel.plannedDays(week, todoTasks) }
            WeekStrip(week, trainedDays, today, locale, weekSummary, onDayClick = onOpenDay, planned = plannedDays)
            Spacer(Modifier.height(Spacing.s))
            val summaryText: @Composable (Modifier) -> Unit = { m ->
                Text(weekSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = m)
            }
            val reviewButton: @Composable () -> Unit = {
                FilledTonalButton(onClick = onOpenWeeklyReview) { Text(stringResource(R.string.weekly_review_open)) }
            }
            // With a large font the button takes its own line, so the summary keeps its width.
            if (isLargeFontScale()) {
                summaryText(Modifier)
                reviewButton()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    summaryText(Modifier.weight(1f))
                    reviewButton()
                }
            }
        }

        // The one thing to do next.
        val heroFromDue = resumeItems.isEmpty() && dueItems.isNotEmpty()
        when {
            resumeItems.isNotEmpty() -> resumeItems.first().let {
                HeroCard(
                    stringResource(R.string.today_resume_title), it.name, it.kind, stringResource(R.string.resume_button), it.icon, onClick = it.open,
                    rungs = it.exercises, secondaryLabel = startSheetLabel, onSecondary = { showStartSheet = true },
                )
            }
            heroFromDue -> dueItems.first().let {
                HeroCard(
                    stringResource(R.string.today_next_up), it.name, it.kind, stringResource(R.string.today_start), it.icon, onClick = it.open,
                    rungs = it.exercises, secondaryLabel = startSheetLabel, onSecondary = { showStartSheet = true },
                )
            }
            else -> HeroCard(
                stringResource(R.string.today_nothing_planned), stringResource(R.string.today_start_workout), stringResource(R.string.today_start_workout_detail),
                stringResource(R.string.today_start), AppIcons.Workout, onClick = { showStartSheet = true },
            )
        }
        if (resumeItems.size > 1) {
            RowGroup { resumeItems.drop(1).forEach { TodayRow(it.icon, it.name, it.kind, trailing = AppIcons.Play, onClick = it.open) } }
        }

        // What else is due; the hero already shows the first when nothing waits to be resumed.
        val otherDue = if (heroFromDue) dueItems.drop(1) else dueItems
        if (otherDue.isNotEmpty() || !heroFromDue) {
            Section(stringResource(R.string.today_due_title), onOpenToDo, stringResource(R.string.today_all_todos)) {
                if (otherDue.isEmpty()) {
                    Text(stringResource(R.string.today_due_none), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    RowGroup { otherDue.forEach { TodayRow(it.icon, it.name, it.kind, trailing = AppIcons.Play, note = it.note, onClick = it.open) } }
                }
            }
        }

        // What to train from the user's progressions (ADR 0005, decision 5): suggestions only.
        val showSuggestions by viewModel.showSuggestions.collectAsState()
        val dismissals by viewModel.dismissals.collectAsState()
        val unfollowed by viewModel.unfollowedChains.collectAsState()
        val ownedEquipment by viewModel.ownedEquipment.collectAsState()
        val suggestions = remember(exercises, history, today, dismissals, showSuggestions, unfollowed, ownedEquipment) {
            if (!showSuggestions) emptyList()
            else Suggestions.forDay(today, exercises, history, viewModel.dismissedChains(today), unfollowed, ownedEquipment)
        }
        if (suggestions.isNotEmpty()) Section(stringResource(R.string.today_suggested_title), null) {
            RowGroup {
                suggestions.forEach { suggestion ->
                    val exerciseId = suggestion.exercise?.id
                    SuggestionRow(
                        suggestion,
                        onStart = { if (exerciseId != null) onStartExercise(exerciseId, suggestion.target) else onOpenChain(suggestion.chain.id) },
                        onStartLighter = { standard -> if (exerciseId != null) onStartExercise(exerciseId, standard) },
                        onDismiss = { viewModel.dismissSuggestion(today, suggestion.chain.id) },
                    )
                }
            }
        }

        // What was done today, as chalk tallies.
        if (doneToday.isNotEmpty()) Section(stringResource(R.string.today_done_title), onOpenHistory, stringResource(R.string.today_see_progress)) {
            // Long-press copies a plain-text summary, as the old dashboard card did.
            val clipboard = LocalClipboardManager.current
            val resources = androidx.compose.ui.platform.LocalResources.current
            val summary = remember(doneToday, exercises, resources) {
                formatRecordsForClipboard(doneToday.flatMap { it.second }, exercises) { right, left ->
                    resources.getString(R.string.side_values_short, right, left)
                }
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .combinedClickable(onClick = onOpenHistory, onLongClick = {
                        clipboard.setText(AnnotatedString(summary))
                        viewModel.showSnackbar(UiMessage.CopiedToClipboard)
                    }),
            ) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    // Today's totals first: sets, then reps and time held where there are any. Warm-ups
                    // are listed below but not counted (ADR 0012).
                    val todaySets = doneToday.flatMap { it.second }.filter { it.countsAsWork }
                    val reps = todaySets.filter { exercisesById[it.exerciseId]?.type == "Dynamic" }.sumOf { it.valueRight + (it.valueLeft ?: 0) }
                    val held = todaySets.filter { exercisesById[it.exerciseId]?.type == "Isometric" }.sumOf { it.valueRight + (it.valueLeft ?: 0) }
                    val totals = buildList {
                        add(pluralStringResource(R.plurals.set_count, todaySets.size, todaySets.size))
                        if (reps > 0) add(stringResource(R.string.value_with_unit, reps, repsUnit))
                        if (held > 0) add(stringResource(R.string.value_with_unit, held, secondsUnit))
                    }
                    Text(totals.joinToString(", "), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    doneToday.forEach { (exerciseId, sets) ->
                        val name = exerciseNames[exerciseId] ?: return@forEach
                        val values = sets.map { set -> set.valueLeft?.let { stringResource(R.string.side_values_short, set.valueRight, it) } ?: set.valueRight.toString() }
                        DoneRow(name, values)
                    }
                }
            }
        }
    }
}

@Composable
private fun DoneRow(name: String, values: List<String>) {
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$name: ${values.joinToString(", ")}" }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            TallyMarks(values.size, MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(Spacing.s))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            values.forEach { value ->
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        value,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SuggestionRow(suggestion: Suggestion, onStart: () -> Unit, onDismiss: () -> Unit, onStartLighter: (Standard) -> Unit = {}) {
    val name = suggestion.exercise?.name ?: stringResource(suggestion.step.name)
    val target = stringResource(
        R.string.suggestion_target,
        stringResource(suggestion.chain.name),
        standardText(suggestion.target, suggestion.step.kind),
    )
    val note = suggestionWhy(suggestion)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TodayRow(
                    AppIcons.Exercise,
                    name,
                    target,
                    trailing = if (suggestion.exercise != null) AppIcons.Play else AppIcons.Forward,
                    note = note,
                    onClick = onStart,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(AppIcons.Close, contentDescription = stringResource(R.string.suggestion_dismiss), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val reason = suggestion.reason
        if (reason is SuggestionReason.Stalled && suggestion.exercise != null) {
            OutlinedButton(
                onClick = { onStartLighter(reason.lighter) },
                modifier = Modifier.padding(start = Spacing.m),
            ) { Text(stringResource(R.string.suggestion_lighter_session, standardText(reason.lighter, suggestion.step.kind))) }
        }
    }
}
