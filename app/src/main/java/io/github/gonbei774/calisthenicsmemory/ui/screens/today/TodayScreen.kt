package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.data.v2.setsPerDate
import io.github.gonbei774.calisthenicsmemory.data.canStart
import io.github.gonbei774.calisthenicsmemory.ui.navigation.MenuScrim
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalMenuScrim
import androidx.compose.ui.platform.testTag
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.data.review.family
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSettingLink
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalProgressBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStartFab
import io.github.gonbei774.calisthenicsmemory.ui.navigation.WidthClass
import io.github.gonbei774.calisthenicsmemory.ui.navigation.rememberWidthClass
import io.github.gonbei774.calisthenicsmemory.ui.navigation.startActions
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
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec

/**
 * Today: the week at a glance, then the one thing to do next, then what else is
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
    val intervalsToday = remember(intervalHistory, today) { intervalHistory.filter { it.record.date == today.toString() }.sortedBy { it.record.time } }
    val setsByDate = remember(history, intervalHistory) { setsPerDate(history, intervalHistory) }
    val setsToday = setsByDate[today.toString()] ?: 0
    // With the exercises deleted since, whose sets today still count.
    val historyExercises by viewModel.historyExercises.collectAsState()
    val programSummaries = rememberProgramSummaries(viewModel, programs, exercises)
    val exercisesById = remember(historyExercises) { historyExercises.associateBy { it.id } }
    val workoutLabel = stringResource(R.string.home_workout)
    val repsUnit = stringResource(R.string.unit_reps)
    val repUnit = stringResource(R.string.unit_rep)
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
    val rotationProgramId = remember(programs, programSummaries, lastDone, today) {
        // A program with no exercises cannot be started, so it takes no turn here.
        val startable = programs.filter { (programSummaries[it.id]?.exerciseCount ?: 0) > 0 }
        Rotation.offer(Rotation.members(startable), lastDone.programStarts, today, java.time.ZoneId.systemDefault())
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
        if (!canStart(task.type, task.referenceId) { programSummaries[it]?.exerciseCount ?: 0 }) return@mapNotNull null
        name?.let { Item(icon, it, kind, note, exercises = if (task.type == TodoTask.TYPE_PROGRAM) programSummaries[task.referenceId]?.exerciseCount ?: 0 else 0) { onOpenTask(task) } }
    } + rotationItems

    // The one thing to do next is the hero's, so what else is due leaves its card.
    val heroFromDue = resumeItems.isEmpty() && dueItems.isNotEmpty()
    val widthClass = rememberWidthClass()
    // The week and the hero on one side, what else is waiting on the other (docs/ux.md).
    val startPane: @Composable ColumnScope.() -> Unit = {
        val trainedThisWeek = week.count { it in trainedDays }
        val goal = viewModel.weeklyGoal.collectAsState().value
        // With a weekly goal the week counts against it ("2 of 4"), else against its seven days.
        val weekSummary = weekSummaryText(trainedThisWeek, goal)
        Column {
            val plannedDays = remember(week, todoTasks) { TodayModel.plannedDays(week, todoTasks) }
            val setsPerDay = remember(setsByDate, week) { week.associateWith { setsByDate[it.toString()] ?: 0 } }
            WeekStrip(week, trainedDays, today, locale, weekSummary, onDayClick = onOpenDay, planned = plannedDays, sets = setsPerDay)
            Spacer(Modifier.height(Spacing.s))
            val reached = goal != null && trainedThisWeek >= goal
            val bar: @Composable (Modifier) -> Unit = { m ->
                if (goal != null) KalProgressBar({ (trainedThisWeek.toFloat() / goal).coerceIn(0f, 1f) }, m)
            }
            // The goal's words sit beside its bar; large text gives each its own line.
            if (goal == null || isLargeFontScale()) {
                bar(Modifier.fillMaxWidth())
                WeekGoalLine(weekSummary, reached)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    bar(Modifier.weight(1f))
                    WeekGoalLine(weekSummary, reached)
                }
            }
        }

        // The one thing to do next.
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
            (doneToday.isNotEmpty() || intervalsToday.isNotEmpty()) && rotationItems.isEmpty() ->
                AllDoneCard(setsToday, pluralStringResource(R.plurals.set_count, setsToday, setsToday))
            else -> HeroCard(
                stringResource(R.string.today_nothing_planned), stringResource(R.string.today_start_workout), stringResource(R.string.today_start_workout_detail),
                stringResource(R.string.today_start), AppIcons.Workout, onClick = { showStartSheet = true },
            )
        }
        if (resumeItems.size > 1) {
            RowGroup { resumeItems.drop(1).forEach { TodayRow(it.icon, it.name, it.kind, trailing = AppIcons.Play, onClick = it.open) } }
        }
    }
    val endPane: @Composable ColumnScope.() -> Unit = {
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

        // What to train from the user's progressions: suggestions only.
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
        if (doneToday.isNotEmpty() || intervalsToday.isNotEmpty()) Section(stringResource(R.string.today_done_title), onOpenHistory, stringResource(R.string.today_see_progress)) {
            // Long-press copies a plain-text summary, as the old dashboard card did.
            val clipboard = LocalClipboardManager.current
            val resources = androidx.compose.ui.platform.LocalResources.current
            val summary = remember(doneToday, intervalsToday, historyExercises, resources) {
                val workouts = formatRecordsForClipboard(
                    doneToday.flatMap { it.second }, historyExercises,
                    rightShort = resources.getString(R.string.right_short), secondsShort = resources.getString(R.string.unit_seconds_short),
                    leftShort = resources.getString(R.string.left_short),
                ) { right, left -> resources.getString(R.string.side_values_short, right, left) }
                val intervals = intervalsToday.map { "${it.record.programName}: " + resources.getQuantityString(R.plurals.set_count, it.completedSets, it.completedSets) }
                (listOf(workouts).filter { it.isNotEmpty() } + intervals).joinToString(", ")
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
                    // are listed below but not counted.
                    val todaySets = doneToday.flatMap { it.second }.filter { it.countsAsWork }
                    val reps = todaySets.filter { exercisesById[it.exerciseId]?.type == "Dynamic" }.sumOf { it.valueRight + (it.valueLeft ?: 0) }
                    val held = todaySets.filter { exercisesById[it.exerciseId]?.type == "Isometric" }.sumOf { it.valueRight + (it.valueLeft ?: 0) }
                    val totals = buildList {
                        add(pluralStringResource(R.plurals.set_count, setsToday, setsToday))
                        if (reps > 0) add(stringResource(R.string.value_with_unit, reps, if (reps == 1) repUnit else repsUnit))
                        if (held > 0) add(stringResource(R.string.value_with_unit, held, secondsUnit))
                    }
                    Text(totals.joinToString(", "), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    doneToday.forEach { (exerciseId, sets) ->
                        val exercise = exercisesById[exerciseId] ?: return@forEach
                        DoneRow(exercise.name, exercise, sets.map { it.countsAsWork })
                    }
                    intervalsToday.forEach { DoneRow(it.record.programName, exercise = null, List(it.completedSets) { true }) }
                }
            }
        }

        // Mondays it is promoted by sitting first; here it is the last row.
        KalListGroup(count = 1) { _, shapes ->
            KalSettingLink(stringResource(R.string.weekly_review_open), shapes, onOpenWeeklyReview)
        }
    }
    val spacing = Arrangement.spacedBy(Spacing.xl)
    val showFab = widthClass == WidthClass.Compact
    var fabOpen by remember { mutableStateOf(false) }
    val topBar = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val dateText = today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    val pageScroll = rememberScrollState()
    val fabVisible = rememberHiddenOnScrollDown(pageScroll)
    val menuScrim = LocalMenuScrim.current
    androidx.compose.runtime.DisposableEffect(showFab && fabOpen) {
        menuScrim.value = if (showFab && fabOpen) ({ fabOpen = false }) else null
        onDispose { menuScrim.value = null }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(topBar.nestedScrollConnection)) {
    KalLargeTopBar(
        title = stringResource(PrimaryDestination.TODAY.label),
        scrollBehavior = topBar,
        subtitle = dateText,
        actions = { KalIconButton(AppIcons.Settings, stringResource(R.string.settings), onOpenSettings) },
    )
    Box(Modifier.weight(1f).fillMaxWidth()) {
        if (widthClass >= WidthClass.Expanded) {
            Row(Modifier.fillMaxSize().padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.l), verticalArrangement = spacing, content = startPane)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.l), verticalArrangement = spacing, content = endPane)
            }
        } else {
            Column(Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(pageScroll)
                        .padding(Spacing.l).padding(top = Spacing.s, bottom = if (showFab) FAB_CLEARANCE else Spacing.s),
                    verticalArrangement = spacing,
                ) { startPane(); endPane() }
            }
        }
    }
    }
        // Over the whole page, top bar included, so the menu's items never sit on top of readable text.
        if (showFab && fabOpen) MenuScrim({ fabOpen = false }, Modifier.matchParentSize())
        if (showFab) {
            KalStartFab(
                startActions(onStartWorkout, onStartProgram, onStartInterval, onLogPast),
                fabOpen, { fabOpen = it }, stringResource(R.string.today_start),
                Modifier.align(Alignment.BottomEnd).padding(Spacing.l),
                visible = fabVisible,
            )
        }
    }
}

/** True until the page is scrolled down; scrolling back up, or reaching the top, brings it back. */
@Composable
private fun rememberHiddenOnScrollDown(scroll: androidx.compose.foundation.ScrollState): Boolean {
    var visible by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(scroll) {
        var last = scroll.value
        androidx.compose.runtime.snapshotFlow { scroll.value }.collect {
            if (it != last) visible = it < last || it == 0
            last = it
        }
    }
    return visible
}

/** Room under the last row so the Start button never covers it. */
private val FAB_CLEARANCE = 96.dp

/** One exercise done today: its movement glyph, name, a small cairn and the count of working sets. */
@Composable
private fun DoneRow(name: String, exercise: Exercise?, sets: List<Boolean>) {
    val working = sets.count { it }
    val count = pluralStringResource(R.plurals.set_count, working, working)
    val family = exercise?.catalogId?.let { Catalogue.step(it) }
        ?.let { Catalogue.chain(it.chainId) }?.pattern?.family()
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$name: $count" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (family != null) KalPatternGlyph(family.glyph(), family.icon(), size = 32.dp)
        Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        KalCairn(
            sets.mapIndexed { i, work -> StoneSpec(i + 1L, if (work) StoneKind.Work else StoneKind.WarmUp) },
            description = "",
            cairnSize = CairnSize.Small,
            maxHeight = 40.dp,
        )
        Text(count, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    glyph = suggestion.chain.pattern.family().let { family ->
                        { KalPatternGlyph(family.glyph(), family.icon()) }
                    },
                    onClick = onStart,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(AppIcons.Close, contentDescription = stringResource(R.string.suggestion_dismiss), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val reason = suggestion.reason
        if (reason is SuggestionReason.Stalled && suggestion.exercise != null) {
            KalOutlinedButton(stringResource(R.string.suggestion_lighter_session, standardText(reason.lighter, suggestion.step.kind)), { onStartLighter(reason.lighter) }, modifier = Modifier.padding(start = Spacing.m))
        }
    }
}

/** The week in words; a goal reached says so with a check as well. */
@androidx.compose.runtime.Composable
internal fun WeekGoalLine(summary: String, reached: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (reached) Icon(AppIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("goalReached"))
        Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "2 of 4" against a weekly goal, else the days trained; Today and the summary say it the same way. */
@androidx.compose.runtime.Composable
fun weekSummaryText(trained: Int, goal: Int?): String = when {
    goal == null -> stringResource(R.string.weekly_goal_days, trained)
    trained >= goal -> stringResource(R.string.today_week_goal_met, trained, goal)
    else -> stringResource(R.string.today_week_summary, trained, goal)
}
