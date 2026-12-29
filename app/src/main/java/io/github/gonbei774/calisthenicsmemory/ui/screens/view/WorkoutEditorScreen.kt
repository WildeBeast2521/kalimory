package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.screens.BlockFolderSyncWhile
import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareDialog
import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.PastDates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSnackbarHost
import androidx.compose.material3.SnackbarHostState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton


import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.DiscardDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentSurface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutDraft
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutRef
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSaveResult
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import io.github.gonbei774.calisthenicsmemory.ui.design.component.TopBarAction
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.navigation.GuardLeaving
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import java.time.LocalDate
import java.time.LocalTime
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePicker
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar

/** Tag of the editor's list, for tests that scroll it. */
const val WORKOUT_EDITOR_LIST_TAG = "workout-editor-list"

/**
 * Edits a whole saved workout: its date, time and comment, each set, and which sets and
 * exercises it has. Nothing is written until Save, which saves everything in one transaction.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutEditorScreen(ref: WorkoutRef, viewModel: TrainingViewModel, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val showWarmUp = remember { WorkoutPreferences(context).isWarmUpMarkingEnabled() }
    val showEffort = remember { WorkoutPreferences(context).isEffortRatingEnabled() }
    var library by remember { mutableStateOf<List<Exercise>>(emptyList()) }
    // The workout as loaded, and what the user has made of it; null until loaded.
    var original by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<WorkoutDraft?>(null) }
    var state by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<EditorState?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var reloads by rememberSaveable { mutableIntStateOf(0) }
    // The reload the draft came from: after a recreation the draft is kept as typed, not read again.
    var draftOf by rememberSaveable { mutableIntStateOf(-1) }
    var message by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var pickExercise by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val exercises by viewModel.exercises.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val removedText = stringResource(R.string.item_removed)
    val undoText = stringResource(R.string.undo)

    LaunchedEffect(ref, reloads) {
        if (draftOf == reloads) {
            library = viewModel.libraryExercises()
        } else {
            val draft = viewModel.loadWorkoutDraft(ref)
            library = viewModel.libraryExercises()
            original = draft
            state = draft?.let { WorkoutEditorModel.from(it, library, legacy = ref is WorkoutRef.Legacy) }
            draftOf = reloads
        }
        loaded = true
    }

    val unchanged = original?.let { state == WorkoutEditorModel.from(it, library, legacy = ref is WorkoutRef.Legacy) } ?: true
    // Where a confirmed discard goes on to, as when a widget opens another screen.
    var afterDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun close() {
        afterDiscard = null
        if (unchanged) onClose() else confirmDiscard = true
    }
    GuardLeaving { go ->
        if (unchanged) go() else {
            afterDiscard = go
            confirmDiscard = true
        }
    }

    fun save(edited: WorkoutDraft) {
        val from = original ?: return
        saving = true
        scope.launch {
            when (viewModel.saveWorkoutDraft(ref, from, edited)) {
                WorkoutSaveResult.SAVED, WorkoutSaveResult.DELETED, WorkoutSaveResult.UNCHANGED -> onClose()
                WorkoutSaveResult.STALE -> {
                    message = R.string.workout_edit_changed
                    reloads++
                }
                WorkoutSaveResult.TIME_TAKEN -> message = R.string.workout_edit_time_taken
                null -> {}
            }
            saving = false
        }
    }

    // Edge to edge like the main window, so the keyboard is applied once, by screenBottomInsets (#280).
    SyncAwareDialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogSystemBars()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val current = state
            val draft = current?.let(WorkoutEditorModel::toDraft)
            Scaffold(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .screenBottomInsets(),
                topBar = {
                    KalTopBar(title = stringResource(R.string.workout_edit_title), onBack = { close() }, backIcon = AppIcons.Close, backDescription = stringResource(R.string.cancel)) {
                        TopBarAction(stringResource(R.string.save), enabled = draft != null && !saving && !unchanged) {
                            if (draft == null) return@TopBarAction
                            if (draft.exercises.none { it.sets.isNotEmpty() }) confirmDelete = true else save(draft)
                        }
                    }
                },
                snackbarHost = { KalSnackbarHost(snackbar) },
                containerColor = MaterialTheme.colorScheme.background,
            ) { padding ->
                when {
                    !loaded -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    current == null -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.workout_edit_unavailable), style = MaterialTheme.typography.bodyLarge)
                    }
                    else -> EditorContent(
                        state = current,
                        padding = padding,
                        onChange = { state = it },
                        onAddExercise = { pickExercise = true },
                        showWarmUp = showWarmUp,
                        showEffort = showEffort,
                        onRemoved = { putBack ->
                            scope.launch { if (snackbar.showUndo(removedText, undoText)) state = state?.let(putBack) }
                        },
                    )
                }
            }
        }

        if (pickExercise) {
            ExercisePicker(
                viewModel = viewModel,
                exercises = exercises,
                alreadyAdded = state?.exercises?.map { it.exerciseId }.orEmpty().toSet(),
                title = stringResource(R.string.select_exercise),
                onDismiss = { pickExercise = false },
                onAdd = { picked ->
                    // Each chosen exercise joins the workout, in the order they were chosen.
                    state = picked.fold(state) { draft, exercise -> draft?.let { WorkoutEditorModel.withExercise(it, exercise) } }
                    pickExercise = false
                },
            )
        }
        message?.let { text ->
            SyncAwareAlertDialog(
                onDismissRequest = { message = null },
                text = { Text(stringResource(text)) },
                confirmButton = { KalButton(stringResource(R.string.ok), { message = null }) },
            )
        }
        if (confirmDelete) {
            ConfirmDeleteDialog(
                title = stringResource(R.string.workout_edit_delete_title),
                message = stringResource(R.string.workout_edit_delete_message),
                onConfirm = {
                    confirmDelete = false
                    state?.let(WorkoutEditorModel::toDraft)?.let(::save)
                },
                onDismiss = { confirmDelete = false },
            )
        }
        if (confirmDiscard) {
            DiscardDialog(
                onDiscard = {
                    confirmDiscard = false
                    onClose()
                    afterDiscard?.invoke()
                },
                onKeepEditing = { confirmDiscard = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorContent(
    state: EditorState,
    padding: PaddingValues,
    onChange: (EditorState) -> Unit,
    onAddExercise: () -> Unit,
    showWarmUp: Boolean = false,
    showEffort: Boolean = false,
    // Something was removed; the function puts it back where it was.
    onRemoved: (putBack: (EditorState) -> EditorState) -> Unit = {},
) {
    val context = LocalContext.current
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).testTag(WORKOUT_EDITOR_LIST_TAG),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SegmentGroup {
                SettingLinkRow(
                    title = stringResource(R.string.date_format, formatDate(state.date, LocalConfiguration.current.locales[0])),
                    onClick = { pickDate = true },
                )
                SettingLinkRow(
                    title = stringResource(R.string.time_format, formatTime(context, state.time)),
                    onClick = { pickTime = true },
                )
                SegmentSurface {
                    OutlinedTextField(
                        value = state.comment,
                        onValueChange = { onChange(state.copy(comment = it)) },
                        label = { Text(stringResource(R.string.comment)) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        maxLines = 3,
                    )
                }
            }
        }
        itemsIndexed(
            state.exercises,
            // One workout can hold an exercise twice, so equal ones are counted.
            key = { index, e -> "${e.key}-${e.exerciseId}-${state.exercises.take(index).count { it.key == e.key && it.exerciseId == e.exerciseId }}" },
        ) { exerciseIndex, exercise ->
            ExerciseCard(
                exercise = exercise,
                // Old-format workouts cannot hold a warm-up mark.
                showWarmUp = !state.legacy && showWarmUp,
                showEffort = !state.legacy && showEffort,
                marksAllowed = !state.legacy,
                // A legacy record stores one value for both sides, so only a v2 workout shows a field per side.
                perSideAllowed = !state.legacy,
                onSetChange = { setIndex, set -> onChange(WorkoutEditorModel.withSet(state, exerciseIndex, setIndex, set)) },
                onRemoveSet = { setIndex ->
                    onChange(WorkoutEditorModel.withoutSet(state, exerciseIndex, setIndex))
                    onRemoved { WorkoutEditorModel.withSetBack(it, exerciseIndex, setIndex, exercise.sets[setIndex]) }
                },
                onAddSet = { onChange(WorkoutEditorModel.withNewSet(state, exerciseIndex)) },
                onRemove = {
                    onChange(WorkoutEditorModel.withoutExercise(state, exerciseIndex))
                    onRemoved { WorkoutEditorModel.withExerciseBack(it, exerciseIndex, exercise) }
                },
            )
        }
        item {
            KalTonalButton(stringResource(R.string.workout_edit_add_exercise), onAddExercise, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), icon = AppIcons.Add)
        }
    }

    if (pickDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = state.date.toEpochDay() * 86_400_000, selectableDates = PastDates())
        BlockFolderSyncWhile()
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    picker.selectedDateMillis?.let {
                        val date = LocalDate.ofEpochDay(it / 86_400_000)
                        onChange(state.copy(date = date, time = AppClock.notInFuture(date, state.time)))
                    }
                    pickDate = false
                })
            },
            dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), { pickDate = false }) },
        ) { DatePicker(state = picker) }
    }
    if (pickTime) {
        val picker = rememberTimePickerState(initialHour = state.time.hour, initialMinute = state.time.minute, is24Hour = android.text.format.DateFormat.is24HourFormat(context))
        SyncAwareAlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    onChange(state.copy(time = AppClock.notInFuture(state.date, LocalTime.of(picker.hour, picker.minute))))
                    pickTime = false
                })
            },
            dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), { pickTime = false }) },
            text = { TimePicker(state = picker) },
        )
    }
}

@Composable
private fun ExerciseCard(
    exercise: EditorExercise,
    showWarmUp: Boolean,
    showEffort: Boolean,
    marksAllowed: Boolean,
    perSideAllowed: Boolean,
    onSetChange: (Int, EditorSet) -> Unit,
    onRemoveSet: (Int) -> Unit,
    onAddSet: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onRemove) {
                    Icon(AppIcons.Delete, contentDescription = stringResource(R.string.workout_edit_remove_exercise, exercise.name))
                }
            }
            val fields = SetFields(
                dynamic = exercise.dynamic, unilateral = exercise.unilateral, perSideLoads = perSideAllowed,
                distance = exercise.showDistance, weight = exercise.showWeight, assistance = exercise.showAssistance,
                warmUp = showWarmUp, effort = showEffort, marks = marksAllowed,
            )
            exercise.sets.forEachIndexed { index, set ->
                if (index > 0) HorizontalDivider()
                SetRow(index + 1, set, fields, onChange = { onSetChange(index, it) }, onRemove = { onRemoveSet(index) })
            }
            KalTonalButton(stringResource(R.string.workout_edit_add_set), onAddSet, icon = AppIcons.Add)
        }
    }
}
