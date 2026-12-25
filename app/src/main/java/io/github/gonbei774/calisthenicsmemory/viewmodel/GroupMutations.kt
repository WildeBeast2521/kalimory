package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CoroutineScope

/** Exercise groups, their order, which are open, and the grouped list they make. */
internal class GroupMutations(
    database: AppDatabase,
    private val groups: StateFlow<List<ExerciseGroup>>,
    exercises: StateFlow<List<Exercise>>,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<UiMessage?>,
) {
    private val groupDao = database.exerciseGroupDao()

    fun createGroup(name: String) {
        scope.launch {
            flushGroupOrder()
            try {
                // After every existing group; the group count can repeat an order once one is deleted.
                val group = ExerciseGroup(name = name, displayOrder = groupDao.nextGroupDisplayOrder())
                // The insert skips a name that exists and returns -1.
                message.value = if (groupDao.insertGroup(group) == -1L) UiMessage.GroupAlreadyExists else UiMessage.GroupCreated
            } catch (e: Exception) {
                message.value = UiMessage.GroupAlreadyExists
            }
        }
    }

    fun renameGroup(oldName: String, newName: String) {
        scope.launch {
            flushGroupOrder()
            try {
                // Update a group and its exercises' group field in one transaction.
                groupDao.renameGroupAndExercises(oldName, newName)

                message.value = UiMessage.GroupRenamed
            } catch (e: Exception) {
                message.value = groupRenameFailure(e)
            }
        }
    }

    fun deleteGroup(groupName: String) {
        scope.launch {
            flushGroupOrder()
            try {
                // Delete To Dos and the group, and ungroup its exercises, in one transaction.
                groupDao.deleteGroupAndUngroupExercises(groupName)

                message.value = UiMessage.GroupDeleted
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    // Which groups are expanded.
    private val _expandedGroups = MutableStateFlow<Set<String>>(emptySet())

    val expandedGroups: StateFlow<Set<String>> = _expandedGroups.asStateFlow()

    // The exercise pickers (Workout, Log a past workout, intervals) open every group and remember only
    // the ones closed, so the Library's open groups do not decide what a picker shows.
    private val _collapsedPickerGroups = MutableStateFlow<Set<String>>(emptySet())

    val collapsedPickerGroups: StateFlow<Set<String>> = _collapsedPickerGroups.asStateFlow()

    fun togglePickerGroup(groupName: String) {
        _collapsedPickerGroups.value =
            if (groupName in _collapsedPickerGroups.value) _collapsedPickerGroups.value - groupName else _collapsedPickerGroups.value + groupName
    }

    fun toggleGroupExpansion(groupName: String) {
        _expandedGroups.value = if (groupName in _expandedGroups.value) {
            _expandedGroups.value - groupName
        } else {
            _expandedGroups.value + groupName
        }
    }

    // Local group order while reordering (saved on leaving).
    private val _localGroupOrder = MutableStateFlow<List<ExerciseGroup>?>(null)

    // Builds the grouped list.
    val hierarchicalExercises: StateFlow<List<TrainingViewModel.GroupWithExercises>> =
        combine(groups, exercises, expandedGroups, _localGroupOrder) { dbGroups, exercises, expanded, localOrder ->
            libraryHierarchy(localOrder ?: dbGroups, exercises, expanded)
        }.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    /**
     * Reorders exercises.
     * @param groupName the group (null is none, FAVORITE_GROUP_KEY is favourites)
     * @param fromIndex where it was
     * @param toIndex where it goes
     */
    fun reorderExercises(groupName: String?, fromIndex: Int, toIndex: Int) {
        scope.launch {
            try {
                libraryActions.moveExercise(groupName, fromIndex, toIndex)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    /**
     * Reorders groups (local state only);
     * saveGroupOrder() writes the database.
     */
    fun reorderGroups(fromIndex: Int, toIndex: Int) {
        val current = (_localGroupOrder.value ?: groups.value).toList()

        if (fromIndex < 0 || toIndex < 0 ||
            fromIndex >= current.size ||
            toIndex >= current.size) {
            return
        }

        val reordered = current.toMutableList()
        val item = reordered.removeAt(fromIndex)
        reordered.add(toIndex, item)
        _localGroupOrder.value = reordered
    }

    /**
     * Writes a pending group order.
     */
    fun saveGroupOrder() {
        val order = _localGroupOrder.value ?: return
        _localGroupOrder.value = null
        scope.launch { writeGroupOrder(order) }
    }

    /**
     * Writes a pending group order (suspending, internal).
     */
    private suspend fun flushGroupOrder() {
        val order = _localGroupOrder.value ?: return
        _localGroupOrder.value = null
        writeGroupOrder(order)
    }

    private val libraryActions = LibraryActions(database)

    private suspend fun writeGroupOrder(order: List<ExerciseGroup>) = libraryActions.saveGroupOrder(order)
}

/** Why a group rename failed: the name is taken by another group (nothing changed), or something else went wrong. */
internal fun groupRenameFailure(e: Exception): UiMessage =
    if (e is SQLiteConstraintException) UiMessage.GroupAlreadyExists else UiMessage.ErrorOccurred
