package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueAddResult
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueLibrary
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.CoroutineScope

/** Adding, changing and deleting exercises, their catalogue steps and legacy sessions. */
internal class ExerciseMutations(
    private val database: AppDatabase,
    private val exercises: StateFlow<List<Exercise>>,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<UiMessage?>,
) {
    private val exerciseDao = database.exerciseDao()
    private val recordDao = database.trainingRecordDao()
    private val programExerciseDao = database.programExerciseDao()
    private val intervalProgramExerciseDao = database.intervalProgramExerciseDao()

    /** Adds a catalogue step to the library, or links the user's exercise of the same name. */
    fun addFromCatalogue(step: CatalogueStep, name: String, description: String, chainName: String) {
        scope.launch {
            message.value = try {
                when (CatalogueLibrary.add(database, step, CatalogueStepText(name, description, chainName))) {
                    is CatalogueAddResult.Added -> UiMessage.CatalogueAdded(name)
                    is CatalogueAddResult.Linked -> UiMessage.CatalogueLinked(name)
                    is CatalogueAddResult.NameTaken -> UiMessage.CatalogueNameTaken(name)
                    is CatalogueAddResult.AlreadyInLibrary -> return@launch
                }
            } catch (e: Exception) {
                UiMessage.ErrorOccurred
            }
        }
    }

    /** Adds the steps a first-run answer placed the user on, quietly: the guide closes onto Today, which shows them. */
    fun addPlacedSteps(steps: List<Pair<CatalogueStep, CatalogueStepText>>) {
        scope.launch {
            try {
                steps.forEach { (step, text) -> CatalogueLibrary.add(database, step, text) }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    // Exercise operations. Each result says whether it was saved, so a form can stay open when it was not.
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
    ): Deferred<Boolean> =
        scope.async {
            try {
                val existingExercises = exercises.value
                val isDuplicate = existingExercises.any {
                    it.name.equals(name, ignoreCase = true) && it.type == type
                }

                if (isDuplicate) {
                    message.value = UiMessage.AlreadyRegistered(name, type)
                    return@async false
                }

                val exercise = Exercise(
                    name = name,
                    type = type,
                    group = group,
                    sortOrder = sortOrder,
                    // Last, as from the catalogue: 0 put it above an order the user had made.
                    displayOrder = exerciseDao.getMaxDisplayOrder() + 1,
                    laterality = laterality,
                    targetSets = targetSets,
                    targetValue = targetValue,
                    isFavorite = isFavorite,
                    restInterval = restInterval,
                    repDuration = repDuration,
                    distanceTrackingEnabled = distanceTrackingEnabled,
                    weightTrackingEnabled = weightTrackingEnabled,
                    assistanceTrackingEnabled = assistanceTrackingEnabled,
                    description = description,
                    primaryMuscles = primaryMuscles,
                    secondaryMuscles = secondaryMuscles,
                    bodyWeightPercent = bodyWeightPercent
                )
                exerciseDao.insertExercise(exercise)
                message.value = UiMessage.ExerciseAdded
                true
            } catch (e: SQLiteConstraintException) {
                message.value = UiMessage.ExerciseAlreadyExists
                false
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
                false
            }
        }

    fun updateExercise(exercise: Exercise): Deferred<Boolean> =
        scope.async {
            try {
                val existingExercises = exercises.value
                val isDuplicate = existingExercises.any {
                    it.id != exercise.id &&
                            it.name.equals(exercise.name, ignoreCase = true) &&
                            it.type == exercise.type
                }

                if (isDuplicate) {
                    message.value = UiMessage.AlreadyInUse(exercise.name, exercise.type)
                    return@async false
                }

                exerciseDao.updateExercise(exercise)
                message.value = UiMessage.ExerciseUpdated
                true
            } catch (e: SQLiteConstraintException) {
                message.value = UiMessage.ExerciseAlreadyExists
                false
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
                false
            }
        }

    // What deleting an exercise affects (for the confirmation).
    private val _deleteImpact = MutableStateFlow<ExerciseDeleteImpact?>(null)

    val deleteImpact: StateFlow<ExerciseDeleteImpact?> = _deleteImpact.asStateFlow()

    /** How many saved sets, in either store, are read by this exercise's type and sides. */
    suspend fun historySetCount(exerciseId: Long): Int =
        recordDao.countByExercise(exerciseId) + database.workoutSessionDao().countV2OnlySets(exerciseId)

    fun loadDeleteImpact(exercise: Exercise) {
        _deleteImpact.value = null
        scope.launch {
            // Legacy records are what the delete removes; v2 sets keep their snapshot and survive it.
            val recordCount = recordDao.countByExercise(exercise.id)
            val programNames = programExerciseDao.getProgramNamesUsingExercise(exercise.id)
            val intervalNames = intervalProgramExerciseDao.getProgramNamesUsingExercise(exercise.id)
            val keptSets = database.workoutSessionDao().countV2OnlySets(exercise.id)
            _deleteImpact.value = ExerciseDeleteImpact(exercise.id, recordCount, keptSets, programNames, intervalNames)
        }
    }

    fun clearDeleteImpact() {
        _deleteImpact.value = null
    }

    fun deleteExercise(exercise: Exercise) {
        scope.launch {
            try {
                exerciseDao.deleteExerciseAndTodoTasks(exercise)
                message.value = UiMessage.ExerciseDeleted
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun deleteSession(exerciseId: Long, date: String, time: String) {
        scope.launch {
            try {
                recordDao.deleteSession(exerciseId, date, time)
                message.value = UiMessage.RecordDeleted
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }
}
