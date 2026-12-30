package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.sync.KalimorySync
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.async
import androidx.room.withTransaction
import io.github.gonbei774.calisthenicsmemory.data.BodyWeightDao
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.EquipmentPreferences
import android.util.Log
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.ResolvedStarter
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.restoreMissingGroups
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.data.v2.CompatibilityHistory
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalHistory
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalHistoryItem
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalRun
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalWorkoutWriter
import io.github.gonbei774.calisthenicsmemory.data.v2.ManualWorkout
import io.github.gonbei774.calisthenicsmemory.data.v2.ManualWorkoutWriter
import io.github.gonbei774.calisthenicsmemory.data.v2.ProgramRun
import io.github.gonbei774.calisthenicsmemory.data.v2.ProgramWorkoutWriter
import io.github.gonbei774.calisthenicsmemory.data.v2.SingleWorkout
import io.github.gonbei774.calisthenicsmemory.data.v2.SingleWorkoutWriter
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutDraft
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutRef
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSaveResult
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSummary
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSummaryBuilder
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSourceType
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// What deleting an exercise affects.
data class ExerciseDeleteImpact(
    /** The exercise this was read for, so a dialog never shows another exercise's counts. */
    val exerciseId: Long,
    val recordCount: Int,
    /** Sets of newer workouts, which keep the exercise's name and stay in Progress. */
    val keptSets: Int,
    val programNames: List<String>,
    val intervalNames: List<String>
)

class TrainingViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val exerciseDao = database.exerciseDao()
    private val recordDao = database.trainingRecordDao()
    private val groupDao = database.exerciseGroupDao()
    private val todoTaskDao = database.todoTaskDao()
    private val programDao = database.programDao()
    private val programExerciseDao = database.programExerciseDao()
    private val programLoopDao = database.programLoopDao()
    private val intervalProgramDao = database.intervalProgramDao()
    private val intervalProgramExerciseDao = database.intervalProgramExerciseDao()
    private val intervalRecordDao = database.intervalRecordDao()
    private val backupSettings = BackupSettings(application)
    private val backupService = BackupService(database.backupDao(), settings = backupSettings)
    private val progressionPrefs = ProgressionPreferences(application)
    private val equipmentPrefs = EquipmentPreferences(application)

    private val _ownedEquipment = MutableStateFlow(equipmentPrefs.owned())
    /** The equipment the user chose, or null before they choose. */
    val ownedEquipment: StateFlow<Set<Equipment>?> = _ownedEquipment.asStateFlow()

    fun setOwnedEquipment(owned: Set<Equipment>?) {
        equipmentPrefs.setOwned(owned)
        _ownedEquipment.value = owned
    }

    // Training days a week the user aims for; Today counts the week against it.
    private val _weeklyGoal = MutableStateFlow(progressionPrefs.weeklyGoal())
    val weeklyGoal: StateFlow<Int?> = _weeklyGoal.asStateFlow()

    fun setWeeklyGoal(days: Int?) {
        progressionPrefs.setWeeklyGoal(days)
        _weeklyGoal.value = progressionPrefs.weeklyGoal()
    }

    // Today's suggestions: shown unless turned off; dismissed chains wait for tomorrow.
    private val _showSuggestions = MutableStateFlow(progressionPrefs.showSuggestions())
    val showSuggestions: StateFlow<Boolean> = _showSuggestions.asStateFlow()

    fun setShowSuggestions(show: Boolean) {
        progressionPrefs.setShowSuggestions(show)
        _showSuggestions.value = show
    }

    // Chains the user stopped following; Progressions and Today's suggestions leave them out.
    private val _unfollowedChains = MutableStateFlow(progressionPrefs.unfollowedChains())
    val unfollowedChains: StateFlow<Set<String>> = _unfollowedChains.asStateFlow()

    fun setChainFollowed(chainId: String, followed: Boolean) {
        progressionPrefs.setFollowed(chainId, followed)
        _unfollowedChains.value = progressionPrefs.unfollowedChains()
    }

    // Bumped on each dismissal so Today reads the dismissed chains for its own date again.
    private val _dismissals = MutableStateFlow(0)
    val dismissals: StateFlow<Int> = _dismissals.asStateFlow()

    fun dismissedChains(date: LocalDate): Set<String> = progressionPrefs.dismissedChains(date.toString())

    fun dismissSuggestion(date: LocalDate, chainId: String) {
        progressionPrefs.dismissChain(date.toString(), chainId)
        _dismissals.value++
    }

    companion object {
        // Fixed key of the favourites group (translated by the UI).
        const val FAVORITE_GROUP_KEY = "★FAVORITES"

        // Key of the exercises without a group. A plain "ungrouped" could be a group's own name, and two equal keys crash a list.
        const val NO_GROUP_KEY = "★NO_GROUP"
    }

    // Exercises
    val exercises: StateFlow<List<Exercise>> = exerciseDao.getAllExercises()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /** [exercises], and after them the deleted ones that saved workouts still name; for screens that show history. */
    val historyExercises: StateFlow<List<Exercise>> =
        combine(exercises, database.workoutSessionDao().observeDeletedExercises()) { library, deleted ->
            library + deleted.map { it.toExercise() }.distinctBy { it.id }
        }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = emptyList())

    // Body weights: one entry per date, each counting until the next.
    val bodyWeights: StateFlow<List<BodyWeight>> = database.bodyWeightDao().observeAll()
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = emptyList())

    /**
     * Saves [weightG] on [date]. A date that already has an entry takes the new weight; when [replacing]
     * is edited to another date, its old entry goes. A typed or edited entry is never one an import added.
     */
    fun saveBodyWeight(date: LocalDate, weightG: Int, replacing: BodyWeight? = null) {
        changeBodyWeights { dao ->
            if (replacing != null && replacing.date != date.toString()) dao.delete(replacing.id)
            val existing = dao.onDate(date.toString())
            if (existing == null) dao.insert(BodyWeight(date = date.toString(), weightG = weightG))
            else dao.update(existing.copy(weightG = weightG, importId = null))
        }
    }

    /** Runs [change] in one transaction, so an entry that is moved is never lost half-way; a failure changes nothing and says so. */
    private fun changeBodyWeights(change: suspend (BodyWeightDao) -> Unit) {
        viewModelScope.launch {
            try {
                database.withTransaction { change(database.bodyWeightDao()) }
            } catch (e: Exception) {
                _snackbarMessage.value = UiMessage.ErrorOccurred
            }
        }
    }

    /** How many entries the latest import added and an undo would remove; 0 when there is nothing to undo. */
    val lastImportCount: StateFlow<Int> = bodyWeights.map { rows ->
        val latest = rows.mapNotNull { it.importId }.maxOrNull()
        if (latest == null) 0 else rows.count { it.importId == latest }
    }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = 0)

    /** Removes the entries the latest import added, and only those: typed, edited and restored entries have no import marker. */
    fun undoBodyWeightImport() {
        changeBodyWeights { dao ->
            dao.latestImportId()?.let { dao.deleteImport(it) }
        }
    }

    /** Deletes at once, so leaving the screen cannot cancel it; Undo puts the entry back with [restoreBodyWeight]. */
    fun deleteBodyWeight(id: Long) {
        changeBodyWeights { it.delete(id) }
    }

    fun restoreBodyWeight(entry: BodyWeight) {
        changeBodyWeights { dao ->
            // A weight typed for that day since the delete wins: one entry per day.
            if (dao.onDate(entry.date) == null) dao.insert(entry)
        }
    }

    // Exercise Groups
    val groups: StateFlow<List<ExerciseGroup>> = groupDao.getAllGroups()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    // History screens read legacy records plus v2-only workouts, each set once.
    val history: StateFlow<List<HistorySet>> = combine(
        recordDao.getAllRecords(),
        database.workoutSessionDao().observeV2OnlyHistoryRows()
    ) { legacy, v2 -> CompatibilityHistory.merge(legacy, v2, ZoneId.systemDefault()) }
        // The whole history is merged and sorted on each change; keep that off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /**
     * The day each exercise, program and interval program was last done: exercises from the
     * merged history, programs from the v2 sessions that name them.
     */
    val lastDone: StateFlow<LastDone> = combine(
        history,
        database.workoutSessionDao().observeTemplateLastRuns()
    ) { sets, runs ->
        val zone = ZoneId.systemDefault()
        fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        LastDone(
            exercises = sets.groupBy { it.exerciseId }
                .mapValues { (_, s) -> s.maxOf { it.date } }
                .mapNotNull { (id, date) -> runCatching { LocalDate.parse(date) }.getOrNull()?.let { id to it } }
                .toMap(),
            programs = runs.filter { it.sourceType == WorkoutSourceType.PROGRAM_TEMPLATE }
                .associate { it.sourceTemplateId to day(it.lastStartedAtEpochMillis) },
            intervals = runs.filter { it.sourceType == WorkoutSourceType.INTERVAL_TEMPLATE }
                .associate { it.sourceTemplateId to day(it.lastStartedAtEpochMillis) },
            programStarts = runs.filter { it.sourceType == WorkoutSourceType.PROGRAM_TEMPLATE }
                .associate { it.sourceTemplateId to it.lastStartedAtEpochMillis },
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, LastDone())

    // Snackbar message (a UiMessage, so it follows the language).
    // The file picked for an import, kept here while the backup before it is saved in another app: a change of
    // language or text size meanwhile recreates the screen.
    var pendingBackupImport by mutableStateOf<BackupData?>(null)
    var pendingCsvImport by mutableStateOf<Pair<CsvType, String>?>(null)
    var pendingShareImport by mutableStateOf<String?>(null)

    private val _snackbarMessage = MutableStateFlow<UiMessage?>(null)
    val snackbarMessage: StateFlow<UiMessage?> = _snackbarMessage.asStateFlow()

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun showWrongFileTypeMessage(detected: String, expected: String) {
        _snackbarMessage.value = UiMessage.WrongFileType(detected = detected, expected = expected)
    }

    fun showSnackbar(message: UiMessage) {
        _snackbarMessage.value = message
    }

    fun showBackupResult(success: Boolean) {
        _snackbarMessage.value = if (success) {
            UiMessage.BackupSaved
        } else {
            UiMessage.BackupFailed
        }
    }

    private val exerciseMutations = ExerciseMutations(database, exercises, viewModelScope, _snackbarMessage)

    /** Adds a catalogue step to the library, or links the user's exercise of the same name. */
    fun addFromCatalogue(step: CatalogueStep, name: String, description: String, chainName: String) = exerciseMutations.addFromCatalogue(step, name, description, chainName)

    /** Adds the steps a first-run answer placed the user on, quietly: the guide closes onto Today, which shows them. */
    fun addPlacedSteps(steps: List<Pair<CatalogueStep, CatalogueStepText>>) = exerciseMutations.addPlacedSteps(steps)
    fun addExercise(
        name: String,
        type: String,
        group: String? = null,
        sortOrder: Int = 0,
        laterality: String = "Bilateral",
        targetSets: Int? = null,
        targetValue: Int? = null,
        isFavorite: Boolean = false,
        restInterval: Int? = null,       // The exercise's rest (s).
        repDuration: Int? = null,        // The exercise's seconds per rep.
        distanceTrackingEnabled: Boolean = false,  // Distance tracked.
        weightTrackingEnabled: Boolean = false,    // Weight tracked.
        assistanceTrackingEnabled: Boolean = false, // Assistance tracked.
        description: String? = null,               // Description.
        primaryMuscles: Set<Muscle> = emptySet(),  // the muscles chosen for an own exercise
        secondaryMuscles: Set<Muscle> = emptySet(),
        bodyWeightPercent: Int? = null             // the share of body weight a rep lifts
    ) = exerciseMutations.addExercise(name, type, group, sortOrder, laterality, targetSets, targetValue, isFavorite, restInterval, repDuration, distanceTrackingEnabled, weightTrackingEnabled, assistanceTrackingEnabled, description, primaryMuscles, secondaryMuscles, bodyWeightPercent)
    fun updateExercise(exercise: Exercise) = exerciseMutations.updateExercise(exercise)
    val deleteImpact: StateFlow<ExerciseDeleteImpact?> = exerciseMutations.deleteImpact
    suspend fun historySetCount(exerciseId: Long): Int = exerciseMutations.historySetCount(exerciseId)
    fun loadDeleteImpact(exercise: Exercise) = exerciseMutations.loadDeleteImpact(exercise)
    fun clearDeleteImpact() = exerciseMutations.clearDeleteImpact()
    fun deleteExercise(exercise: Exercise) = exerciseMutations.deleteExercise(exercise)
    fun deleteSession(exerciseId: Long, date: String, time: String) = exerciseMutations.deleteSession(exerciseId, date, time)

    private val historyMutations = HistoryMutations(database, viewModelScope, _snackbarMessage)

    fun updateV2SetValues(set: HistorySet, valueRight: Int, valueLeft: Int?) = historyMutations.updateV2SetValues(set, valueRight, valueLeft)

    /** The workout as the editor shows it, or null when there is nothing to edit. */
    suspend fun loadWorkoutDraft(ref: WorkoutRef): WorkoutDraft? = historyMutations.loadWorkoutDraft(ref)

    /**
     * Saves an edited workout in one transaction and says so; null when the save failed, with the
     * error shown. A stale draft or a taken time writes nothing and is for the editor to explain.
     */
    suspend fun saveWorkoutDraft(ref: WorkoutRef, original: WorkoutDraft, edited: WorkoutDraft): WorkoutSaveResult? = historyMutations.saveWorkoutDraft(ref, original, edited)
    fun deleteV2Sets(sets: List<HistorySet>) = historyMutations.deleteV2Sets(sets)
    fun updateV2IntervalSession(sessionId: Long, date: String, time: String, comment: String) = historyMutations.updateV2IntervalSession(sessionId, date, time, comment)
    fun deleteV2IntervalSession(sessionId: Long) = historyMutations.deleteV2IntervalSession(sessionId)
    suspend fun updateIntervalRecord(record: IntervalRecord) = historyMutations.updateIntervalRecord(record)
    fun updateIntervalRecordAsync(record: IntervalRecord) = historyMutations.updateIntervalRecordAsync(record)
    fun deleteIntervalRecord(recordId: Long) = historyMutations.deleteIntervalRecord(recordId)

    /** The exercise library as stored now, and the deleted exercises workouts still name, for the workout editor's names and fields. */
    suspend fun libraryExercises(): List<Exercise> = withContext(Dispatchers.IO) {
        database.backupDao().exercises() + database.workoutSessionDao().observeDeletedExercises().first().map { it.toExercise() }
    }

    private val groupMutations = GroupMutations(database, groups, exercises, viewModelScope, _snackbarMessage)

    fun createGroup(name: String) = groupMutations.createGroup(name)
    fun renameGroup(oldName: String, newName: String) = groupMutations.renameGroup(oldName, newName)
    fun deleteGroup(groupName: String) = groupMutations.deleteGroup(groupName)
    val expandedGroups: StateFlow<Set<String>> = groupMutations.expandedGroups
    val collapsedPickerGroups: StateFlow<Set<String>> = groupMutations.collapsedPickerGroups
    fun togglePickerGroup(groupName: String) = groupMutations.togglePickerGroup(groupName)
    fun toggleGroupExpansion(groupName: String) = groupMutations.toggleGroupExpansion(groupName)

    // Builds the grouped list.
    val hierarchicalExercises: StateFlow<List<GroupWithExercises>> = groupMutations.hierarchicalExercises

    /**
     * Reorders exercises.
     * @param groupName the group (null is none, FAVORITE_GROUP_KEY is favourites)
     * @param fromIndex where it was
     * @param toIndex where it goes
     */
    fun reorderExercises(groupName: String?, fromIndex: Int, toIndex: Int) = groupMutations.reorderExercises(groupName, fromIndex, toIndex)

    /**
     * Reorders groups (local state only);
     * saveGroupOrder() writes the database.
     */
    fun reorderGroups(fromIndex: Int, toIndex: Int) = groupMutations.reorderGroups(fromIndex, toIndex)

    /**
     * Writes a pending group order.
     */
    fun saveGroupOrder() = groupMutations.saveGroupOrder()

    data class GroupWithExercises(
        val groupName: String?,  // null means no group.
        val exercises: List<Exercise>,
        val isExpanded: Boolean = true  // Expanded.
    )

    // ========================================
    // Export and import.
    // ========================================

    /** Export one consistent database snapshot as the v8 JSON wire format. */
    suspend fun exportData(): BackupResult<ExportedBackup> = withContext(Dispatchers.IO) {
        backupService.export()
    }

    /** Parse and fully validate a backup, with its anomalies, before the UI offers to overwrite data. */
    fun parseBackupData(jsonString: String): BackupResult<ParsedBackup> =
        backupService.parse(jsonString)

    /** Atomically replace all backup tables with an already parsed payload. */
    suspend fun importData(backupData: BackupData): BackupResult<BackupSummary> =
        withContext(Dispatchers.IO) {
            // Before anything is replaced, so restored data is never taken for deletions.
            KalimorySync.engine(getApplication()).turnOffForRestore()
            backupService.restore(backupData).also {
                // Restored exercises may name groups the backup lacks; give them rows so they are listed.
                if (it is BackupResult.Success) {
                    restoreMissingGroups(database)
                    reloadSettings()
                }
            }
        }

    /** How many settings a restore of [backupData] would apply. */
    fun settingsCount(backupData: BackupData): Int = backupSettings.count(backupData.settings)

    /** The settings held here are read once, so a restore has to read them again. */
    fun reloadSettings() {
        _ownedEquipment.value = equipmentPrefs.owned()
        _weeklyGoal.value = progressionPrefs.weeklyGoal()
        _showSuggestions.value = progressionPrefs.showSuggestions()
        _unfollowedChains.value = progressionPrefs.unfollowedChains()
    }

    // ========================================
    // CSV export and import (CsvTransfer).
    // ========================================

    private val csvTransfer = CsvTransfer(database) { _snackbarMessage.value = it }

    suspend fun exportGroups(write: (String) -> Unit): String = csvTransfer.exportGroups(write)
    suspend fun exportExercises(write: (String) -> Unit): String = csvTransfer.exportExercises(write)
    suspend fun exportRecordTemplate(write: (String) -> Unit): String = csvTransfer.exportRecordTemplate(write)
    suspend fun exportRecords(write: (String) -> Unit): String = csvTransfer.exportRecords(write)
    suspend fun exportBodyWeights(write: (String) -> Unit): String = csvTransfer.exportBodyWeights(write)
    suspend fun previewBodyWeights(csvString: String): BodyWeightPreview = csvTransfer.previewBodyWeights(csvString)
    suspend fun importBodyWeights(csvString: String): CsvImportReport = csvTransfer.importBodyWeights(csvString)
    suspend fun importGroups(csvString: String): CsvImportReport = csvTransfer.importGroups(csvString)
    suspend fun importExercises(csvString: String): CsvImportReport = csvTransfer.importExercises(csvString)
    suspend fun importRecordsFromCsv(csvString: String): CsvImportReport = csvTransfer.importRecordsFromCsv(csvString)
    suspend fun importForeignWorkouts(csvString: String): CsvImportReport = csvTransfer.importForeignWorkouts(csvString)

    // ========================================
    // To Do tasks.
    // ========================================

    /** Each entry's items in order; an entry with more than one is shown as several items. */
    val todoItems: StateFlow<Map<Long, List<TodoItem>>> = todoTaskDao.getAllItems()
        .map { items -> items.groupBy { it.todoTaskId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val todoTasks: StateFlow<List<TodoTask>> = todoTaskDao.getAllTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val todoMutations = TodoMutations(database, todoTasks, viewModelScope, _snackbarMessage)

    fun addTodoTasks(exerciseIds: List<Long>) = todoMutations.addTodoTasks(exerciseIds)
    fun addTodoTaskPrograms(programIds: List<Long>) = todoMutations.addTodoTaskPrograms(programIds)
    fun addTodoTaskGroups(groupIds: List<Long>) = todoMutations.addTodoTaskGroups(groupIds)

    /** Adds one entry holding all of [items] (To Do type and reference id each), optionally named. */
    fun addTodoTogether(items: List<Pair<String, Long>>, name: String?) = todoMutations.addTodoTogether(items, name)
    fun addTodoTaskIntervals(intervalProgramIds: List<Long>) = todoMutations.addTodoTaskIntervals(intervalProgramIds)

    /** Deletes at once, so leaving the screen cannot cancel it; Undo puts the same rows back with [restoreTodoTasks]. */
    fun deleteTodoTasks(taskIds: List<Long>) = todoMutations.deleteTodoTasks(taskIds)
    fun setTodoDone(taskId: Long, done: Boolean) = todoMutations.setTodoDone(taskId, done)
    fun restoreTodoTasks(tasks: List<TodoTask>) = todoMutations.restoreTodoTasks(tasks)
    fun updateTodoRepeatDays(taskIds: Collection<Long>, repeat: TodoRepeat) = todoMutations.updateTodoRepeatDays(taskIds, repeat)
    fun updateTodoTask(taskId: Long, referenceId: Long, repeat: TodoRepeat) = todoMutations.updateTodoTask(taskId, referenceId, repeat)
    fun reorderTodoTasks(taskIds: List<Long>): kotlinx.coroutines.Job = todoMutations.reorderTodoTasks(taskIds)
    fun reorderTodoTasks(fromIndex: Int, toIndex: Int) = todoMutations.reorderTodoTasks(fromIndex, toIndex)

    /** Plans a program on the given weekdays or cycle days through its To Do entry. */
    fun planProgramDays(programId: Long, repeat: TodoRepeat) = todoMutations.planProgramDays(programId, repeat)

    // The session a live workout just saved; the app shows its summary, then clears this.
    private val _finishedWorkout = MutableStateFlow<Long?>(null)
    val finishedWorkout: StateFlow<Long?> = _finishedWorkout.asStateFlow()

    fun dismissWorkoutSummary() {
        _finishedWorkout.value = null
    }

    /** Reads a saved workout and the history before it; null when the session is gone. */
    suspend fun loadWorkoutSummary(sessionId: Long): WorkoutSummary? = withContext(Dispatchers.IO) {
        val graph = database.workoutSessionDao().sessionGraph(sessionId) ?: return@withContext null
        WorkoutSummaryBuilder.build(graph, CompatibilityHistory.read(database, ZoneId.systemDefault()))
    }

    /**
     * Saves a finished single-exercise workout as one v2 session, then, when it came from a
     * to-do, completes that to-do. They run in that order, so the group check sees the new sets.
     * False when it could not be saved; [onSaved] runs once it is, before the summary opens.
     */
    fun recordSingleWorkout(workout: SingleWorkout, completeTodo: Boolean, onSaved: () -> Unit = {}): Deferred<Boolean> =
        recordWorkout(onSaved, { if (completeTodo) todoMutations.completeTodoTask(TodoTask.TYPE_EXERCISE, workout.exerciseId) }) {
            SingleWorkoutWriter.write(database, workout)
        }

    private fun recordWorkout(onSaved: () -> Unit, then: suspend () -> Unit = {}, write: suspend () -> Long?): Deferred<Boolean> =
        viewModelScope.async {
            val sessionId = try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = UiMessage.ErrorOccurred
                return@async false
            }
            onSaved()
            // The summary that follows confirms the save.
            sessionId?.let { _finishedWorkout.value = it }
            try {
                // A run with nothing done saves nothing, so it completes nothing.
                if (sessionId != null) then()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = UiMessage.ErrorOccurred
            }
            true
        }

    /** Saves a finished program run as one v2 session. */
    fun recordProgramWorkout(run: ProgramRun, completeTodo: Boolean, onSaved: () -> Unit): Deferred<Boolean> =
        recordWorkout(onSaved, { if (completeTodo) todoMutations.completeTodoTask(TodoTask.TYPE_PROGRAM, run.programId) }) {
            ProgramWorkoutWriter.write(database, run)
        }

    /**
     * Saves one or more exercises entered by hand as one v2 session, then completes the to-do
     * the entry came from, in that order. The result says whether the workout was saved.
     */
    fun recordManualWorkouts(workouts: List<ManualWorkout>, completeTodoFor: Long?): Deferred<Boolean> =
        viewModelScope.async {
            var saved = false
            try {
                if (ManualWorkoutWriter.write(database, workouts, ZoneId.systemDefault()) != null) {
                    saved = true
                    _snackbarMessage.value = UiMessage.SetsRecorded(workouts.sumOf { it.sets.size })
                }
            } catch (e: Exception) {
                _snackbarMessage.value = UiMessage.ErrorOccurred
                return@async false
            }
            // On its own: the workout is saved by now, and an error about it would have it entered twice.
            if (saved && completeTodoFor != null) {
                try {
                    todoMutations.completeTodoTask(TodoTask.TYPE_EXERCISE, completeTodoFor)
                } catch (e: Exception) {
                    Log.e("TrainingViewModel", "Completing the to-do of a saved workout failed", e)
                }
            }
            true
        }

    suspend fun hasRecordOnDate(exerciseId: Long, date: String): Boolean =
        CompatibilityHistory.hasSetOn(database, exerciseId, LocalDate.parse(date), ZoneId.systemDefault())

    /**
     * The previous session's records of an exercise,
     * for autofill.
     */
    suspend fun getLatestSession(exerciseId: Long): List<HistorySet> =
        CompatibilityHistory.latestSession(database, exerciseId, ZoneId.systemDefault())

    // ========================================
    // Programs.
    // ========================================

    val programs: StateFlow<List<Program>> = programDao.getAllPrograms()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val programMutations = ProgramMutations(database, viewModelScope, _snackbarMessage)

    fun deleteProgram(programId: Long) = programMutations.deleteProgram(programId)
    fun duplicateProgram(programId: Long, copySuffix: String) = programMutations.duplicateProgram(programId, copySuffix)
    fun addToRotation(programId: Long) = programMutations.addToRotation(programId)
    fun removeFromRotation(programId: Long) = programMutations.removeFromRotation(programId)
    fun addStarterPrograms(name: String, days: List<ResolvedStarter>, copySuffix: String) = programMutations.addStarterPrograms(name, days, copySuffix)

    /** The exercise for a next step, put in the program's place when one is given; null, with the reason shown, when nothing changed. */
    suspend fun takeNextStep(step: CatalogueStep, text: CatalogueStepText, target: Int, programExerciseId: Long?): Exercise? =
        programMutations.takeNextStep(step, text, target, programExerciseId)

    /** Saves the program editor in one transaction; false, with the error shown, when it failed. */
    suspend fun saveProgramDraft(programId: Long?, draft: ProgramDraft): Boolean = programMutations.saveProgramDraft(programId, draft)

    /** Saves the interval editor in one transaction; false, with the error shown, when it failed. */
    suspend fun saveIntervalProgramDraft(programId: Long?, draft: IntervalProgramDraft): Boolean = programMutations.saveIntervalProgramDraft(programId, draft)
    suspend fun reorderProgramExercises(exerciseIds: List<Long>) = programMutations.reorderProgramExercises(exerciseIds)
    suspend fun reorderProgramExercises(programId: Long, fromIndex: Int, toIndex: Int) = programMutations.reorderProgramExercises(programId, fromIndex, toIndex)
    fun deleteIntervalProgram(programId: Long) = programMutations.deleteIntervalProgram(programId)
    fun duplicateIntervalProgram(programId: Long, copySuffix: String) = programMutations.duplicateIntervalProgram(programId, copySuffix)

    suspend fun getProgramById(programId: Long): Program? {
        return programDao.getProgramById(programId)
    }

    // ========================================
    // Program exercises.
    // ========================================

    suspend fun getProgramExercisesSync(programId: Long): List<ProgramExercise> {
        return programExerciseDao.getExercisesForProgramSync(programId)
    }

    suspend fun getProgramLoopsSync(programId: Long): List<ProgramLoop> {
        return programLoopDao.getLoopsForProgramSync(programId)
    }

    // ========================================
    // Interval programs.
    // ========================================

    val intervalPrograms: StateFlow<List<IntervalProgram>> = intervalProgramDao.getAllPrograms()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    suspend fun getIntervalProgramById(programId: Long): IntervalProgram? {
        return intervalProgramDao.getProgramById(programId)
    }

    suspend fun getIntervalProgramExercisesSync(programId: Long): List<IntervalProgramExercise> {
        return intervalProgramExerciseDao.getExercisesForProgramSync(programId)
    }

    // ========================================
    // Interval records.
    // ========================================

    // Interval history screens read legacy interval records plus v2 interval workouts, each once.
    val intervalHistory: StateFlow<List<IntervalHistoryItem>> = combine(
        intervalRecordDao.getAllRecords(),
        database.workoutSessionDao().observeIntervalSessionRows()
    ) { legacy, v2 -> IntervalHistory.merge(legacy, v2, ZoneId.systemDefault()) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /** Saves a finished or stopped interval workout as one v2 session. */
    fun recordIntervalWorkout(run: IntervalRun, completeTodo: Boolean, onSaved: () -> Unit): Deferred<Boolean> =
        recordWorkout(onSaved, { if (completeTodo) todoMutations.completeTodoTask(TodoTask.TYPE_INTERVAL, run.programId) }) {
            IntervalWorkoutWriter.write(database, run)
        }

    // ========================================
    // Community share export and import.
    // ========================================

    private val communityShare = CommunityShareTransfer(
        database,
        appVersion = {
            try {
                val application = getApplication<Application>()
                application.packageManager.getPackageInfo(application.packageName, 0).versionName ?: "unknown"
            } catch (_: Exception) {
                "unknown"
            }
        },
        onMessage = { _snackbarMessage.value = it },
    )

    /** "backup", "share" or "unknown". */
    fun detectJsonFileType(jsonString: String): String = communityShare.detectJsonFileType(jsonString)

    suspend fun exportCommunityShare(
        selectedProgramIds: Set<Long>,
        selectedIntervalProgramIds: Set<Long>,
        selectedExerciseIds: Set<Long>,
        write: (String) -> Unit,
    ): String = communityShare.exportCommunityShare(selectedProgramIds, selectedIntervalProgramIds, selectedExerciseIds, write)

    suspend fun previewCommunityShareImport(data: CommunityShareData): CommunityShareImportReport =
        communityShare.previewCommunityShareImport(data)

    suspend fun importCommunityShare(jsonString: String): CommunityShareImportReport =
        communityShare.importCommunityShare(jsonString)

    init {
        publishWidgetSnapshots()
    }
}

/** The day each thing was last done; missing when it never was (or only before v2, for programs). */
data class LastDone(
    val exercises: Map<Long, LocalDate> = emptyMap(),
    val programs: Map<Long, LocalDate> = emptyMap(),
    val intervals: Map<Long, LocalDate> = emptyMap(),
    /** When each program was last started, as epoch millis; the rotation reads it. */
    val programStarts: Map<Long, Long> = emptyMap(),
)
