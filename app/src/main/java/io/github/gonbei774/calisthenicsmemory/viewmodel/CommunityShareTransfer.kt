package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Community share files: telling them from backups, exporting chosen programs, interval programs
 * and exercises with what they depend on, and previewing and importing a share. [onMessage]
 * receives what the screen should say; [appVersion] names the app version written into a share.
 */
class CommunityShareTransfer(
    private val database: AppDatabase,
    private val appVersion: () -> String,
    private val onMessage: (UiMessage) -> Unit,
) {
    private val exerciseDao = database.exerciseDao()
    private val groupDao = database.exerciseGroupDao()
    private val programDao = database.programDao()
    private val programExerciseDao = database.programExerciseDao()
    private val programLoopDao = database.programLoopDao()
    private val intervalProgramDao = database.intervalProgramDao()
    private val intervalProgramExerciseDao = database.intervalProgramExerciseDao()

    /**
     * Tells what kind of file a JSON string is.
     * @return "backup", "share", "unknown"
     */
    fun detectJsonFileType(jsonString: String): String {
        return try {
            val json = Json { ignoreUnknownKeys = true }
            val jsonElement = json.parseToJsonElement(jsonString)
            val jsonObject = jsonElement as? JsonObject ?: return "unknown"

            when {
                jsonObject.containsKey("exportType") -> {
                    val exportType = jsonObject["exportType"]
                    if (exportType is JsonPrimitive && exportType.content == "share") {
                        "share"
                    } else {
                        "unknown"
                    }
                }
                jsonObject.containsKey("version") && jsonObject.containsKey("app") -> "backup"
                else -> "unknown"
            }
        } catch (_: Exception) {
            "unknown"
        }
    }

    /**
     * Exports the chosen programs, intervals and exercises as community share JSON, and says so once [write] has saved it.
     */
    suspend fun exportCommunityShare(
        selectedProgramIds: Set<Long>,
        selectedIntervalProgramIds: Set<Long>,
        selectedExerciseIds: Set<Long>,
        write: (String) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        try {
            // All exercise IDs (chosen and depended on).
            val allExerciseIds = selectedExerciseIds.toMutableSet()

            // Exercises the programs need.
            val sharePrograms = mutableListOf<ShareProgram>()
            val programNames = mutableSetOf<String>()
            for (programId in selectedProgramIds) {
                val program = programDao.getProgramById(programId) ?: continue
                val programExercises = programExerciseDao.getExercisesForProgramSync(programId)
                val programLoops = programLoopDao.getLoopsForProgramSync(programId)

                programExercises.forEach { pe -> allExerciseIds.add(pe.exerciseId) }

                // Loop IDs to local numbers.
                val loopIdMap = mutableMapOf<Long, Int>()
                programLoops.forEachIndexed { index, loop ->
                    loopIdMap[loop.id] = index + 1
                }

                val shareLoops = programLoops.mapIndexed { index, loop ->
                    ShareProgramLoop(
                        id = index + 1,
                        sortOrder = loop.sortOrder,
                        rounds = loop.rounds,
                        restBetweenRounds = loop.restBetweenRounds
                    )
                }

                val shareProgramExercises = programExercises.map { pe ->
                    val exercise = exerciseDao.getExerciseById(pe.exerciseId)
                    ShareProgramExercise(
                        exerciseName = exercise?.name.orEmpty().take(MAX_NAME_LENGTH),
                        exerciseType = exercise?.type ?: "",
                        sortOrder = pe.sortOrder,
                        sets = pe.sets,
                        targetValue = pe.targetValue,
                        intervalSeconds = pe.intervalSeconds,
                        loopId = pe.loopId?.let { loopIdMap[it] }
                    )
                }

                sharePrograms.add(
                    ShareProgram(
                        name = uniqueName(program.name, programNames),
                        exercises = shareProgramExercises,
                        loops = shareLoops
                    )
                )
            }

            // Exercises the interval programs need.
            val shareIntervalPrograms = mutableListOf<ShareIntervalProgram>()
            val intervalNames = mutableSetOf<String>()
            for (intervalId in selectedIntervalProgramIds) {
                val interval = intervalProgramDao.getProgramById(intervalId) ?: continue
                val intervalExercises = intervalProgramExerciseDao.getExercisesForProgramSync(intervalId)

                intervalExercises.forEach { ie -> allExerciseIds.add(ie.exerciseId) }

                val shareIntervalExercises = intervalExercises.map { ie ->
                    val exercise = exerciseDao.getExerciseById(ie.exerciseId)
                    ShareIntervalProgramExercise(
                        exerciseName = exercise?.name.orEmpty().take(MAX_NAME_LENGTH),
                        exerciseType = exercise?.type ?: "",
                        sortOrder = ie.sortOrder
                    )
                }

                shareIntervalPrograms.add(
                    ShareIntervalProgram(
                        name = uniqueName(interval.name, intervalNames),
                        workSeconds = interval.workSeconds,
                        restSeconds = interval.restSeconds,
                        rounds = interval.rounds,
                        roundRestSeconds = interval.roundRestSeconds,
                        exercises = shareIntervalExercises
                    )
                )
            }

            // Collect exercises without repeats.
            val exerciseMap = mutableMapOf<Long, ShareExercise>()
            val groupNames = mutableSetOf<String>()
            for (exerciseId in allExerciseIds) {
                val exercise = exerciseDao.getExerciseById(exerciseId) ?: continue
                exerciseMap[exerciseId] = ShareExercise(
                    name = exercise.name.take(MAX_NAME_LENGTH),
                    type = exercise.type,
                    group = exercise.group?.take(MAX_NAME_LENGTH),
                    sortOrder = exercise.sortOrder,
                    laterality = exercise.laterality,
                    targetSets = exercise.targetSets,
                    targetValue = exercise.targetValue,
                    restInterval = exercise.restInterval,
                    repDuration = exercise.repDuration,
                    distanceTrackingEnabled = exercise.distanceTrackingEnabled,
                    weightTrackingEnabled = exercise.weightTrackingEnabled,
                    assistanceTrackingEnabled = exercise.assistanceTrackingEnabled,
                    description = exercise.description,
                    catalogId = exercise.catalogId,
                    // A catalogue exercise's muscles come from its step; only an own exercise's chosen ones travel.
                    primaryMuscles = if (exercise.catalogId == null) exercise.primaryMuscles.map { it.code } else emptyList(),
                    secondaryMuscles = if (exercise.catalogId == null) exercise.secondaryMuscles.map { it.code } else emptyList(),
                    bodyWeightPercent = exercise.bodyWeightPercent
                )
                exercise.group?.let { groupNames.add(it.take(MAX_NAME_LENGTH)) }
            }

            val shareGroups = groupNames.sorted().map { ShareGroup(name = it) }

            // App version.
            val appVersion = appVersion()

            val shareData = CommunityShareData(
                formatVersion = 1,
                exportType = "share",
                exportDate = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                exportId = UUID.randomUUID().toString(),
                appVersion = appVersion,
                data = CommunityShareContent(
                    groups = shareGroups,
                    exercises = exerciseMap.values.toList(),
                    programs = sharePrograms,
                    intervalPrograms = shareIntervalPrograms
                )
            )

            val text = Json { ignoreUnknownKeys = true }.encodeToString(shareData)
            write(text)
            onMessage(
                UiMessage.CommunityShareExportComplete(
                    exerciseCount = exerciseMap.size,
                    programCount = sharePrograms.size,
                    intervalProgramCount = shareIntervalPrograms.size,
                )
            )

            text
        } catch (e: Exception) {
            onMessage(UiMessage.ExportError)
            throw e
        }
    }

    /**
     * The name a shared file gives a program: the import takes each name once and at most [MAX_NAME_LENGTH] long,
     * while the app allows two programs of one name.
     */
    private fun uniqueName(name: String, used: MutableSet<String>): String =
        generateSequence(1) { it + 1 }
            .map { n -> if (n == 1) name.take(MAX_NAME_LENGTH) else "$n".let { "${name.take(MAX_NAME_LENGTH - it.length - 3)} ($it)" } }
            .first(used::add)

    /**
     * Imports community share JSON.
     */
    suspend fun previewCommunityShareImport(data: CommunityShareData): CommunityShareImportReport = withContext(Dispatchers.IO) {
        val content = data.data
        var groupsAdded = 0
        var groupsReused = 0
        var exercisesAdded = 0
        var exercisesSkipped = 0
        var programsAdded = 0
        var programsSkipped = 0
        var intervalProgramsAdded = 0
        var intervalProgramsSkipped = 0

        for (shareGroup in content.groups) {
            val existing = groupDao.getGroupByName(shareGroup.name)
            if (existing != null) groupsReused++ else groupsAdded++
        }

        val seenExerciseKeys = mutableSetOf<String>()
        for (shareExercise in content.exercises) {
            val key = "${shareExercise.name}|${shareExercise.type}"
            if (!seenExerciseKeys.add(key)) continue
            val existing = exerciseDao.getExerciseByNameAndType(shareExercise.name, shareExercise.type)
            if (existing != null) exercisesSkipped++ else exercisesAdded++
        }

        // Programs
        for (shareProgram in content.programs) {
            val existing = programDao.getProgramByName(shareProgram.name)
            if (existing != null) programsSkipped++ else programsAdded++
        }

        // Intervals
        for (shareInterval in content.intervalPrograms) {
            val existing = intervalProgramDao.getProgramByName(shareInterval.name)
            if (existing != null) intervalProgramsSkipped++ else intervalProgramsAdded++
        }

        CommunityShareImportReport(
            groupsAdded = groupsAdded,
            groupsReused = groupsReused,
            exercisesAdded = exercisesAdded,
            exercisesSkipped = exercisesSkipped,
            programsAdded = programsAdded,
            programsSkipped = programsSkipped,
            intervalProgramsAdded = intervalProgramsAdded,
            intervalProgramsSkipped = intervalProgramsSkipped
        )
    }

    suspend fun importCommunityShare(jsonString: String): CommunityShareImportReport = withContext(Dispatchers.IO) {
        try {
            // A backup JSON given here is an error.
            if (detectJsonFileType(jsonString) == "backup") {
                onMessage(UiMessage.WrongFileType(detected = "backup", expected = "share"))
                return@withContext CommunityShareImportReport(
                    errors = listOf(ImportIssue(R.string.share_issue_wrong_file))
                )
            }

            val json = Json { ignoreUnknownKeys = true }
            val shareData = json.decodeFromString<CommunityShareData>(jsonString)

            // Validation.
            val validationErrors = validateCommunityShareContent(shareData)
            if (validationErrors.isNotEmpty()) {
                onMessage(UiMessage.CommunityShareImportError(validationErrors.first()))
                return@withContext CommunityShareImportReport(errors = validationErrors)
            }

            val report = CommunityShareImporter(database).import(shareData.data)

            onMessage(UiMessage.CommunityShareImportComplete(report))

            report
        } catch (e: SerializationException) {
            onMessage(UiMessage.CommunityShareImportError(ImportIssue(R.string.share_issue_bad_json)))
            CommunityShareImportReport(errors = listOf(ImportIssue(R.string.share_issue_bad_json)))
        } catch (e: Exception) {
            onMessage(UiMessage.CommunityShareImportError(e.message?.let { ImportIssue.literal(it) } ?: ImportIssue(R.string.share_issue_failed)))
            CommunityShareImportReport(errors = listOf(e.message?.let { ImportIssue.literal(it) } ?: ImportIssue(R.string.share_issue_failed)))
        }
    }
}
