package io.github.gonbei774.calisthenicsmemory.viewmodel

/**
 * CSV import mode.
 */
enum class CsvImportMode {
    MERGE      // Add to the existing data (merge).
}

/**
 * CSV kind.
 */
enum class CsvType {
    GROUPS,
    EXERCISES,
    RECORDS,
    BODY_WEIGHTS
}

/**
 * CSV import report.
 */
data class CsvImportReport(
    val type: CsvType,
    val successCount: Int,
    val skippedCount: Int,
    val errorCount: Int,
    val skippedItems: List<ImportIssue>,
    val errors: List<ImportIssue>,
    val groupsCreatedCount: Int = 0  // Groups created while importing exercises.
)