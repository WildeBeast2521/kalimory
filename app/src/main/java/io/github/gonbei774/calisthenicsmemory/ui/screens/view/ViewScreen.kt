package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.fillMaxWidth
import io.github.gonbei774.calisthenicsmemory.ui.components.common.fadingHorizontalScroll
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PageMaxWidth
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.compose.animation.AnimatedVisibility
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import java.time.LocalDate
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.foundation.layout.Arrangement
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutRef
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.ButtonSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton

// ViewMode enum
enum class ViewMode {
    Calendar,
    List,
    Graph,
    Challenge
}

data class SessionInfo(
    val exerciseId: Long,
    val date: String,
    val time: String,
    val comment: String,
    val records: List<HistorySet>,
    val source: HistorySource = HistorySource.LEGACY
)

// One list of both kinds of record.
sealed class RecordItem(val date: String, val time: String) {
    data class Session(val session: SessionInfo) : RecordItem(session.date, session.time)
    // v2SessionId is set for a v2 interval workout; edits and deletes then go to that session.
    data class Interval(val record: IntervalRecord, val v2SessionId: Long? = null) : RecordItem(record.date, record.time)
}

/** The saved workout a card belongs to: its v2 session, or the legacy save its first record came from. */
internal fun SessionInfo.workoutRef(): WorkoutRef? {
    val first = records.firstOrNull() ?: return null
    return if (source == HistorySource.V2) first.workoutSessionId?.let(WorkoutRef::V2)
    else WorkoutRef.Legacy(first.date, first.time, first.comment)
}

/**
 * History's cards, newest first: one per exercise and saved minute, and for v2 sets also per
 * workout, so two workouts saved in the same minute never share a card.
 */
internal fun historyCards(records: List<HistorySet>): List<SessionInfo> =
    records
        .groupBy { listOf(it.source, it.exerciseId, it.date, it.time, it.workoutSessionId) }
        .map { (_, sessionRecords) ->
            val first = sessionRecords.first()
            SessionInfo(
                exerciseId = first.exerciseId,
                date = first.date,
                time = first.time,
                comment = first.comment,
                records = sessionRecords.sortedBy { it.setNumber },
                source = first.source
            )
        }
        .sortedWith(
            compareByDescending<SessionInfo> { it.date }
                .thenByDescending { it.time }
        )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ViewScreen(
    viewModel: TrainingViewModel,
    // A day to show on the calendar, as when Today's week strip is tapped; cleared once shown.
    focusDate: LocalDate? = null,
    onFocusShown: () -> Unit = {},
    page: Int = 0,
    onPageChange: (Int) -> Unit = {},
    // An exercise to show on the graph, as when Climb's targets are tapped; cleared once shown.
    focusExerciseId: Long? = null,
    onFocusExerciseShown: () -> Unit = {},
    onOpenBodyMap: () -> Unit = {},
    onOpenBodyWeight: () -> Unit = {},
    onOpenWeeklyReview: () -> Unit = {},
    onOpenYear: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenExercise: (Long) -> Unit = {},
) {
    val firstDay = firstDayOfWeek()
    // With the deleted exercises that past workouts still name.
    val exercises by viewModel.historyExercises.collectAsState()
    val records by viewModel.history.collectAsState()
    val intervalRecords by viewModel.intervalHistory.collectAsState()
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()

    val pagerState = rememberPagerState(initialPage = page, pageCount = { 3 })
    LaunchedEffect(pagerState.currentPage) { onPageChange(pagerState.currentPage) }
    LaunchedEffect(focusDate) {
        if (focusDate != null) pagerState.scrollToPage(0)
    }
    val coroutineScope = rememberCoroutineScope()

    // By id, so it survives a recreation; the exercise itself follows once the list has loaded.
    var filterId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedExerciseFilter = exercises.firstOrNull { it.id == filterId }
    var selectedPeriod by rememberSaveable { mutableStateOf<Period?>(Period.OneWeek) }
    // The week suits the calendar; the graph starts on a month unless the person has picked a period.
    var periodChosen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) {
        if (!periodChosen && pagerState.currentPage == 2) selectedPeriod = Period.OneMonth
    }
    // A day from before the chosen period would not be on the calendar: show every month instead.
    LaunchedEffect(focusDate) {
        val period = selectedPeriod
        if (focusDate != null && period != null && focusDate < period.startDate(AppClock.today(), firstDay)) {
            selectedPeriod = null
            periodChosen = true
        }
    }
    var showFilterBottomSheet by remember { mutableStateOf(false) }
    LaunchedEffect(focusExerciseId, exercises) {
        if (focusExerciseId != null) {
            exercises.firstOrNull { it.id == focusExerciseId }?.let {
                filterId = it.id
                onFocusExerciseShown()
            }
        }
    }

    var showDeleteDialog by remember { mutableStateOf<SessionInfo?>(null) }
    var editingWorkout by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<WorkoutRef?>(null) }
    BlockFolderSyncWhile { editingWorkout != null }
    var showIntervalDeleteDialog by remember { mutableStateOf<RecordItem.Interval?>(null) }
    // The record being edited, by store and id, so the dialog and what was typed in it survive a recreation.
    var editedInterval by rememberSaveable { mutableStateOf<String?>(null) }
    fun key(v2SessionId: Long?, recordId: Long) = v2SessionId?.let { "v$it" } ?: "l$recordId"

    val sessions = remember(records, exercises) { historyCards(records) }

    // Sessions filtered by exercise and period.
    val filteredSessions = remember(sessions, selectedExerciseFilter, selectedPeriod) {
        var filtered = sessions

        if (selectedExerciseFilter != null) {
            filtered = filtered.filter { it.exerciseId == selectedExerciseFilter!!.id }
        }

        if (selectedPeriod != null) {
            val today = AppClock.today()
            val cutoffDate = selectedPeriod!!.startDate(today, firstDay)

            filtered = filtered.filter { session ->
                try {
                    val sessionDate = java.time.LocalDate.parse(session.date)
                    sessionDate >= cutoffDate && sessionDate <= today
                } catch (e: Exception) {
                    false
                }
            }
        }

        filtered
    }

    // Interval records are filtered by period only and hidden under an exercise filter.
    val filteredIntervalRecords = remember(intervalRecords, selectedExerciseFilter, selectedPeriod) {
        if (selectedExerciseFilter != null) {
            emptyList()
        } else if (selectedPeriod != null) {
            val today = AppClock.today()
            val cutoffDate = selectedPeriod!!.startDate(today, firstDay)
            intervalRecords.filter { item ->
                try {
                    val recordDate = java.time.LocalDate.parse(item.record.date)
                    recordDate >= cutoffDate && recordDate <= today
                } catch (e: Exception) { false }
            }
        } else {
            intervalRecords
        }
    }

    // Sessions and interval records in one list, by date.
    val filteredItems = remember(filteredSessions, filteredIntervalRecords) {
        val sessionItems = filteredSessions.map { RecordItem.Session(it) }
        val intervalItems = filteredIntervalRecords.map { RecordItem.Interval(it.record, it.v2SessionId) }
        (sessionItems + intervalItems).sortedWith(
            compareByDescending<RecordItem> { it.date }
                .thenByDescending { it.time }
        )
    }

    // The calendar pages through months itself and has no picker, so it shows everything.
    val calendarItems = remember(sessions, intervalRecords) {
        (sessions.map { RecordItem.Session(it) } + intervalRecords.map { RecordItem.Interval(it.record, it.v2SessionId) })
            .sortedWith(compareByDescending<RecordItem> { it.date }.thenByDescending { it.time })
    }

    val topBarScroll = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        // The navigation bar below this screen already clears the system bar.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            // The large title collapses on scroll; the four shortcuts to other views of the same data sit
            // under it in a row that scrolls sideways, so a long translation never clips.
            Column {
                KalLargeTopBar(stringResource(R.string.nav_progress), topBarScroll)
                // They leave as the title collapses, so what was trained gets the room.
                val collapsed by remember { derivedStateOf { topBarScroll.state.collapsedFraction > 0.5f } }
                AnimatedVisibility(visible = !collapsed) {
                val chips: @Composable () -> Unit = {
                    ShortcutChip(stringResource(R.string.weekly_review_open), AppIcons.Chart, onOpenWeeklyReview)
                    ShortcutChip(stringResource(R.string.year_title), AppIcons.Today, onOpenYear)
                    ShortcutChip(stringResource(R.string.body_map_open), AppIcons.BodyMap, onOpenBodyMap)
                    ShortcutChip(stringResource(R.string.body_weight_title), AppIcons.BodyWeight, onOpenBodyWeight)
                }
                // One sideways row at normal text (docs/ux.md); at large text the chips wrap so none is out of reach.
                if (isLargeFontScale()) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) { chips() }
                } else {
                    Row(
                        Modifier.fillMaxWidth().fadingHorizontalScroll(rememberScrollState(), MaterialTheme.colorScheme.background).padding(horizontal = Spacing.l),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) { chips() }
                }
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val tabTitles = listOf(
                stringResource(R.string.tab_calendar),
                stringResource(R.string.tab_list),
                stringResource(R.string.tab_graph),
            )
            ProgressTabRow(
                titles = tabTitles,
                selected = pagerState.currentPage,
                onSelect = { index -> coroutineScope.launch { pagerState.animateScrollToPage(index) } },
            )

            // Exercise and period filters apply to the record tabs, not to Progressions.
            AnimatedVisibility(visible = pagerState.currentPage != 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background
            ) {
                // Chips scroll to the screen edge, and the edge fades while more lie beyond it,
                // so a clipped chip reads as "scroll for more".
                val chipScroll = rememberScrollState()
                val fade = MaterialTheme.colorScheme.background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadingHorizontalScroll(chipScroll, fade)
                        .padding(horizontal = Spacing.l, vertical = Spacing.s),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedExerciseFilter != null) {
                        FilterChip(
                            selected = true,
                            onClick = { filterId = null },
                            label = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(AppIcons.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(selectedExerciseFilter!!.name)
                                }
                            },
                        )
                    } else {
                        // With none chosen, a button opens the picker.
                        FilterChip(
                            selected = false,
                            onClick = { showFilterBottomSheet = true },
                            label = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        AppIcons.Search,
                                        contentDescription = stringResource(R.string.select_exercise_filter),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(stringResource(R.string.select_exercise_filter))
                                }
                            },
                        )
                    }

                    // An Expressive connected group; tapping the selected period clears it.
                    KalConnectedChoice(
                        options = listOf<Period?>(Period.OneWeek, Period.OneMonth, Period.ThreeMonths, Period.OneYear, null),
                        selected = selectedPeriod,
                        onSelect = {
                            periodChosen = true
                            selectedPeriod = it
                        },
                        label = { stringResource(it?.displayNameResId ?: R.string.period_all) },
                        fill = false,
                    )
                }
            }

            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> {
                        CalendarView(
                            items = calendarItems,
                            exercises = exercises,
                            onExerciseClick = { exercise ->
                                // A tapped exercise opens its workouts in the list.
                                filterId = exercise.id
                                // The tapped day can lie before the chosen period.
                                selectedPeriod = null
                                periodChosen = true
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            focusDate = focusDate,
                            onFocusShown = onFocusShown,
                        )
                    }
                    // Under the title, not centred in the wider column the calendar uses.
                    1 -> Box(Modifier.fillMaxHeight().widthIn(max = PageMaxWidth)) {
                        RecordListView(
                            items = filteredItems,
                            exercises = exercises,
                            selectedExerciseFilter = selectedExerciseFilter,
                            hasOutsidePeriod = selectedExerciseFilter.let { filter ->
                                if (filter == null) calendarItems.isNotEmpty() else sessions.any { it.exerciseId == filter.id }
                            },
                            onShowAll = {
                                selectedPeriod = null
                                periodChosen = true
                            },
                            onExerciseClick = { exercise ->
                                filterId = exercise.id
                            },
                            onSessionLongPress = { session ->
                                editingWorkout = session.workoutRef()
                            },
                            onDeleteClick = { session ->
                                showDeleteDialog = session
                            },
                            onIntervalEditClick = { record ->
                                editedInterval = key(record.v2SessionId, record.record.id)
                            },
                            onIntervalDeleteClick = { record ->
                                showIntervalDeleteDialog = record
                            }
                        )
                    }
                    2 -> {
                        // With no exercise chosen, the graph shows the most recently trained one.
                        val graphExercise = selectedExerciseFilter ?: remember(records, exercises) {
                            records.maxByOrNull { "${it.date} ${it.time}" }
                                ?.let { latest -> exercises.find { it.id == latest.exerciseId } }
                        }
                        Column(Modifier.fillMaxHeight().widthIn(max = PageMaxWidth)) {
                            val bodyWeights by viewModel.bodyWeights.collectAsState()
                            GraphView(
                                exercises = exercises,
                                records = records,
                                selectedExerciseFilter = graphExercise,
                                selectedPeriod = selectedPeriod,
                                onOpenLibrary = onOpenLibrary,
                                bodyWeights = bodyWeights,
                                onOpenBodyWeight = onOpenBodyWeight,
                                header = {
                                    // What is graphed, and the way to all its bests, on one line when it fits.
                                    graphExercise?.let { shown ->
                                        FlowRow(
                                            // The graph's list already pads the sides.
                                            Modifier.fillMaxWidth().padding(vertical = Spacing.s),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            itemVerticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (selectedExerciseFilter == null) Text(
                                                text = stringResource(R.string.graph_latest_exercise, shown.name),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (shown.id > 0) KalOutlinedButton(stringResource(R.string.exercise_personal_bests), { onOpenExercise(shown.id) })
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter BottomSheet
    if (showFilterBottomSheet) {
        KalSheet(
            onDismiss = { showFilterBottomSheet = false }
        ) {
            FilterBottomSheetContent(
                exercises = exercises,
                hierarchicalData = hierarchicalData,
                selectedExercise = selectedExerciseFilter,
                onExerciseSelected = { exercise ->
                    filterId = exercise?.id
                    showFilterBottomSheet = false
                },
                onClearFilter = {
                    filterId = null
                    showFilterBottomSheet = false
                }
            )
        }
    }

    // Interval delete dialog
    showIntervalDeleteDialog?.let { item ->
        val record = item.record
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_workout_title),
            message = stringResource(R.string.interval_delete_record_confirm, record.programName, formatStoredDate(record.date, LocalConfiguration.current.locales[0])),
            onConfirm = {
                val sessionId = item.v2SessionId
                if (sessionId != null) viewModel.deleteV2IntervalSession(sessionId)
                else viewModel.deleteIntervalRecord(record.id)
                showIntervalDeleteDialog = null
            },
            onDismiss = { showIntervalDeleteDialog = null },
        )
    }

    // Interval edit dialog
    intervalRecords.firstOrNull { key(it.v2SessionId, it.record.id) == editedInterval }?.let { item ->
        IntervalRecordEditDialog(
            record = item.record,
            onDismiss = { editedInterval = null },
            onConfirm = { updatedRecord ->
                val sessionId = item.v2SessionId
                if (sessionId != null) {
                    viewModel.updateV2IntervalSession(sessionId, updatedRecord.date, updatedRecord.time, updatedRecord.comment.orEmpty())
                } else {
                    viewModel.updateIntervalRecordAsync(updatedRecord)
                }
                editedInterval = null
            }
        )
    }

    // The whole workout behind a card, in the workout editor.
    editingWorkout?.let { ref ->
        WorkoutEditorScreen(ref = ref, viewModel = viewModel, onClose = { editingWorkout = null })
    }

    // Delete Dialog
    showDeleteDialog?.let { session ->
        val exercise = exercises.find { it.id == session.exerciseId }
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_workout_title),
            message = stringResource(
                R.string.delete_record_warning,
                exercise?.name ?: stringResource(R.string.unknown_short),
                formatStoredDate(session.date, LocalConfiguration.current.locales[0]),
                formatStoredTime(LocalContext.current, session.time),
                countText(R.plurals.set_count, session.records.size),
            ),
            onConfirm = {
                if (session.source == HistorySource.V2) {
                    viewModel.deleteV2Sets(session.records)
                } else {
                    viewModel.deleteSession(session.exerciseId, session.date, session.time)
                }
                showDeleteDialog = null
            },
            onDismiss = { showDeleteDialog = null },
        )
    }
}

/** One of Progress's shortcuts to another view of the same data. */
@Composable
private fun ShortcutChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    KalTonalButton(label, onClick, Modifier.semantics { contentDescription = label }, icon = icon, size = ButtonSize.Small)
}
