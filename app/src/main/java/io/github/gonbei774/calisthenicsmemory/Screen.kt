package io.github.gonbei774.calisthenicsmemory

import androidx.compose.runtime.saveable.mapSaver
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard

sealed class Screen {
    data object Home : Screen()
    data object ToDo : Screen()
    data object Create : Screen()
    data object Settings : Screen()
    data object Licenses : Screen()
    data object WeeklyReview : Screen()
    data object Year : Screen()
    data class BodyMap(val fromReview: Boolean = false) : Screen()
    data object BodyWeight : Screen()
    data object RestTimer : Screen()
    data class Record(val exerciseId: Long? = null, val fromToDo: Boolean = false) : Screen()
    // fromToday: opened from the Today destination, so back returns there.
    // suggestedTarget: sets and value from Today's suggestion, which the settings step starts at.
    data class Workout(
        val exerciseId: Long? = null,
        val fromToDo: Boolean = false,
        val fromToday: Boolean = false,
        val suggestedTarget: Standard? = null
    ) : Screen()
    data object ProgramList : Screen()
    data class ProgramEdit(val programId: Long?, val addExerciseId: Long? = null) : Screen()
    data class ProgramExecution(
        val programId: Long,
        val resumeSavedState: Boolean = false,
        val fromToDo: Boolean = false,
        val fromToday: Boolean = false
    ) : Screen()
    data object IntervalList : Screen()
    data class IntervalEdit(val programId: Long?) : Screen()
    data class IntervalExecution(val programId: Long, val fromToDo: Boolean = false, val fromToday: Boolean = false) : Screen()
    data object CommunityShareExport : Screen()
    data object Backup : Screen()
    data object CsvDataManagement : Screen()
    data object ShareHub : Screen()
    data class WorkoutSummary(val sessionId: Long) : Screen()
    data object Catalogue : Screen()
    data class ExerciseDetail(val exerciseId: Long, val fromLibrary: Boolean = false) : Screen()
    // fromHome: opened from Today or Progress; fromReview: opened from the weekly review.
    data class CatalogueChain(val chainId: String, val fromHome: Boolean = false, val fromReview: Boolean = false) : Screen() {
        val returnTo: Screen get() = when {
            fromReview -> WeeklyReview
            fromHome -> Home
            else -> Catalogue
        }
    }
}

/** Where a workout screen goes when it ends or the user leaves it; null for other screens. */
internal fun Screen.workoutExit(): Screen? = when (this) {
    is Screen.Workout -> if (fromToDo && !fromToday) Screen.ToDo else Screen.Home
    is Screen.ProgramExecution -> when {
        fromToday -> Screen.Home
        fromToDo -> Screen.ToDo
        else -> Screen.ProgramList
    }
    is Screen.IntervalExecution -> when {
        fromToday -> Screen.Home
        fromToDo -> Screen.ToDo
        else -> Screen.IntervalList
    }
    else -> null
}

internal val ScreenSaver = mapSaver(
    save = { screen: Screen ->
        buildMap {
            when (screen) {
                Screen.Home -> put("type", "Home")
                Screen.ToDo -> put("type", "ToDo")
                Screen.Create -> put("type", "Create")
                Screen.Settings -> put("type", "Settings")
                Screen.Licenses -> put("type", "Licenses")
                Screen.WeeklyReview -> put("type", "WeeklyReview")
                Screen.Year -> put("type", "Year")
                is Screen.BodyMap -> {
                    put("type", "BodyMap")
                    put("fromReview", screen.fromReview)
                }
                Screen.BodyWeight -> put("type", "BodyWeight")
                Screen.RestTimer -> put("type", "RestTimer")
                Screen.ProgramList -> put("type", "ProgramList")
                Screen.IntervalList -> put("type", "IntervalList")
                is Screen.Record -> {
                    put("type", "Record")
                    put("exerciseId", screen.exerciseId ?: -1L)
                    put("fromToDo", screen.fromToDo)
                }
                is Screen.Workout -> {
                    put("type", "Workout")
                    put("exerciseId", screen.exerciseId ?: -1L)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                    put("suggestedSets", screen.suggestedTarget?.sets ?: -1)
                    put("suggestedValue", screen.suggestedTarget?.value ?: -1)
                }
                is Screen.ProgramEdit -> {
                    put("type", "ProgramEdit")
                    put("programId", screen.programId ?: -1L)
                    put("addExerciseId", screen.addExerciseId ?: -1L)
                }
                is Screen.ProgramExecution -> {
                    put("type", "ProgramExecution")
                    put("programId", screen.programId)
                    put("resumeSavedState", screen.resumeSavedState)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                }
                is Screen.IntervalEdit -> {
                    put("type", "IntervalEdit")
                    put("programId", screen.programId ?: -1L)
                }
                is Screen.IntervalExecution -> {
                    put("type", "IntervalExecution")
                    put("programId", screen.programId)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                }
                Screen.CommunityShareExport -> put("type", "CommunityShareExport")
                Screen.Backup -> put("type", "Backup")
                Screen.CsvDataManagement -> put("type", "CsvDataManagement")
                Screen.ShareHub -> put("type", "ShareHub")
                is Screen.WorkoutSummary -> {
                    put("type", "WorkoutSummary")
                    put("sessionId", screen.sessionId)
                }
                Screen.Catalogue -> put("type", "Catalogue")
                is Screen.ExerciseDetail -> {
                    put("type", "ExerciseDetail")
                    put("exerciseId", screen.exerciseId)
                    put("fromLibrary", screen.fromLibrary)
                }
                is Screen.CatalogueChain -> {
                    put("type", "CatalogueChain")
                    put("chainId", screen.chainId)
                    put("fromHome", screen.fromHome)
                    put("fromReview", screen.fromReview)
                }
            }
        }
    },
    restore = { map ->
        when (map["type"] as String) {
            "ToDo" -> Screen.ToDo
            "Create" -> Screen.Create
            "Settings" -> Screen.Settings
            "Licenses" -> Screen.Licenses
            "WeeklyReview" -> Screen.WeeklyReview
            "Year" -> Screen.Year
            "BodyMap" -> Screen.BodyMap(map["fromReview"] as? Boolean ?: false)
            "BodyWeight" -> Screen.BodyWeight
            "RestTimer" -> Screen.RestTimer
            "ProgramList" -> Screen.ProgramList
            "IntervalList" -> Screen.IntervalList
            "Record" -> Screen.Record(
                exerciseId = (map["exerciseId"] as Long).takeIf { it != -1L },
                fromToDo = map["fromToDo"] as Boolean
            )
            "Workout" -> Screen.Workout(
                exerciseId = (map["exerciseId"] as Long).takeIf { it != -1L },
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false,
                suggestedTarget = (map["suggestedSets"] as? Int)?.takeIf { it > 0 }?.let { sets ->
                    (map["suggestedValue"] as? Int)?.takeIf { it > 0 }?.let { Standard(sets, it) }
                }
            )
            "ProgramEdit" -> Screen.ProgramEdit(
                programId = (map["programId"] as Long).takeIf { it != -1L },
                addExerciseId = (map["addExerciseId"] as? Long)?.takeIf { it != -1L },
            )
            "ProgramExecution" -> Screen.ProgramExecution(
                programId = map["programId"] as Long,
                resumeSavedState = map["resumeSavedState"] as Boolean,
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false
            )
            "IntervalEdit" -> Screen.IntervalEdit(
                programId = (map["programId"] as Long).takeIf { it != -1L }
            )
            "IntervalExecution" -> Screen.IntervalExecution(
                programId = map["programId"] as Long,
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false
            )
            "CommunityShareExport" -> Screen.CommunityShareExport
            "Backup" -> Screen.Backup
            "CsvDataManagement" -> Screen.CsvDataManagement
            "ShareHub" -> Screen.ShareHub
            "WorkoutSummary" -> Screen.WorkoutSummary(map["sessionId"] as Long)
            "Catalogue" -> Screen.Catalogue
            "ExerciseDetail" -> Screen.ExerciseDetail(map["exerciseId"] as Long, map["fromLibrary"] as? Boolean ?: false)
            "CatalogueChain" -> Screen.CatalogueChain(
                map["chainId"] as String,
                fromHome = map["fromHome"] as? Boolean ?: false,
                fromReview = map["fromReview"] as? Boolean ?: false,
            )
            else -> Screen.Home
        }
    }
)
