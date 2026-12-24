package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvImportReport
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.gonbei774.calisthenicsmemory.viewmodel.BodyWeightCsv
import io.github.gonbei774.calisthenicsmemory.viewmodel.ForeignWorkoutCsv

/**
 * A CSV kind as a translated string.
 */
@Composable
fun getCsvTypeLocalizedString(csvType: CsvType?): String {
    return when (csvType) {
        CsvType.GROUPS -> stringResource(R.string.groups)
        CsvType.EXERCISES -> stringResource(R.string.exercises)
        CsvType.RECORDS -> stringResource(R.string.records)
        CsvType.BODY_WEIGHTS -> stringResource(R.string.body_weight_title)
        null -> stringResource(R.string.unknown_short)
    }
}

/**
 * Detects the kind of CSV.
 */
fun detectCsvType(csvString: String): CsvType? {
    val firstLine = csvString.removePrefix("\uFEFF").lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .firstOrNull() ?: return null

    return when {
        firstLine.trim() == "name" -> CsvType.GROUPS
        firstLine.startsWith("name,type,group,sortOrder") -> CsvType.EXERCISES
        firstLine.startsWith("exerciseName,exerciseType") -> CsvType.RECORDS
        // A Strong or Hevy workout export is read as records.
        ForeignWorkoutCsv.detect(csvString) != null -> CsvType.RECORDS
        BodyWeightCsv.looksLikeBodyWeights(firstLine) -> CsvType.BODY_WEIGHTS
        else -> null
    }
}

/**
 * Runs the CSV import.
 */
suspend fun executeCsvImport(
    viewModel: TrainingViewModel,
    csvData: String,
    csvImportType: CsvType?
): CsvImportReport? {
    return withContext(Dispatchers.IO) {
        when (csvImportType) {
            CsvType.GROUPS -> viewModel.importGroups(csvData)
            CsvType.EXERCISES -> viewModel.importExercises(csvData)
            CsvType.RECORDS ->
                if (ForeignWorkoutCsv.detect(csvData) != null) viewModel.importForeignWorkouts(csvData)
                else viewModel.importRecordsFromCsv(csvData)
            CsvType.BODY_WEIGHTS -> viewModel.importBodyWeights(csvData)
            else -> null
        }
    }
}
