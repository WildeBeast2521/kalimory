package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ResolvedStarter
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope

/** Changes to programs and interval programs. */
internal class ProgramMutations(
    database: AppDatabase,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<UiMessage?>,
) {
    private val programExerciseDao = database.programExerciseDao()

    private val programActions = ProgramActions(database)

    fun deleteProgram(programId: Long) {
        scope.launch {
            try {
                programActions.deleteProgram(programId)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun duplicateProgram(programId: Long, copySuffix: String) {
        scope.launch {
            try {
                if (programActions.duplicateProgram(programId, copySuffix) != null) {
                    message.value = UiMessage.ProgramDuplicated
                }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun addToRotation(programId: Long) = scope.launch {
        try { programActions.addToRotation(programId) } catch (e: Exception) { message.value = UiMessage.ErrorOccurred }
    }

    fun removeFromRotation(programId: Long) = scope.launch {
        try { programActions.removeFromRotation(programId) } catch (e: Exception) { message.value = UiMessage.ErrorOccurred }
    }

    fun addStarterPrograms(name: String, days: List<ResolvedStarter>, copySuffix: String) {
        scope.launch {
            try {
                programActions.addStarter(days, copySuffix)
                message.value = UiMessage.StarterAdded(name)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    /** See [ProgramActions.takeNextStep]; null, with the reason shown, when nothing changed. */
    suspend fun takeNextStep(step: CatalogueStep, text: CatalogueStepText, target: Int, programExerciseId: Long?): Exercise? = try {
        programActions.takeNextStep(step, text, target, programExerciseId)
            .also { if (it == null) message.value = UiMessage.CatalogueNameTaken(text.name) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        message.value = UiMessage.ErrorOccurred
        null
    }

    /** Saves the program editor in one transaction; false, with the error shown, when it failed. */
    suspend fun saveProgramDraft(programId: Long?, draft: ProgramDraft): Boolean = saveDraft {
        programActions.saveProgram(programId, draft)
    }

    /** Saves the interval editor in one transaction; false, with the error shown, when it failed. */
    suspend fun saveIntervalProgramDraft(programId: Long?, draft: IntervalProgramDraft): Boolean = saveDraft {
        programActions.saveIntervalProgram(programId, draft)
    }

    private suspend fun saveDraft(save: suspend () -> Unit): Boolean = try {
        save()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        message.value = UiMessage.ErrorOccurred
        false
    }

    suspend fun reorderProgramExercises(exerciseIds: List<Long>) {
        try {
            programExerciseDao.reorderExercises(exerciseIds)
        } catch (e: Exception) {
            message.value = UiMessage.ErrorOccurred
        }
    }

    suspend fun reorderProgramExercises(programId: Long, fromIndex: Int, toIndex: Int) {
        try {
            programActions.moveProgramExercise(programId, fromIndex, toIndex)
        } catch (e: Exception) {
            message.value = UiMessage.ErrorOccurred
        }
    }

    fun deleteIntervalProgram(programId: Long) {
        scope.launch {
            try {
                programActions.deleteIntervalProgram(programId)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun duplicateIntervalProgram(programId: Long, copySuffix: String) {
        scope.launch {
            try {
                if (programActions.duplicateIntervalProgram(programId, copySuffix) != null) {
                    message.value = UiMessage.ProgramDuplicated
                }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }
}
