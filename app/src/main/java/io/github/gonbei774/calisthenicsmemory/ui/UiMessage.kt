package io.github.gonbei774.calisthenicsmemory.ui

import androidx.annotation.StringRes
import io.github.gonbei774.calisthenicsmemory.viewmodel.CommunityShareImportReport
import io.github.gonbei774.calisthenicsmemory.viewmodel.ImportIssue

/**
 * A message from the ViewModel to the UI.
 *
 * A ViewModel only has the application Context, which does not follow a language change,
 * so it passes what it means to say,
 * and the UI (Activity or Compose) reads the string in the current language.
 *
 * Benefits:
 * - type safe: mistakes show at compile time
 * - follows the language: resources are read in the UI each time
 * - easy to test
 * - can grow snackbar actions later
 */
sealed class UiMessage {

    // ===== Exercise =====

    object ExerciseAdded : UiMessage()

    object ExerciseUpdated : UiMessage()

    object ExerciseDeleted : UiMessage()

    object ExerciseAlreadyExists : UiMessage()

    /** The name and type pair is already registered. */
    data class AlreadyRegistered(val name: String, val type: String) : UiMessage()

    /** The name and type pair is already in use. */
    data class AlreadyInUse(val name: String, val type: String) : UiMessage()

    // ===== Records =====

    data class SetsRecorded(val count: Int) : UiMessage()

    object RecordUpdated : UiMessage()

    object RecordDeleted : UiMessage()

    // ===== Groups =====

    object GroupCreated : UiMessage()

    object GroupRenamed : UiMessage()

    object GroupDeleted : UiMessage()

    object GroupAlreadyExists : UiMessage()

    // ===== Export and import =====

    data class ExportComplete(
        val groupCount: Int,
        val exerciseCount: Int,
        val setCount: Int
    ) : UiMessage()

    data class ImportComplete(
        val groupCount: Int,
        val exerciseCount: Int,
        val setCount: Int
    ) : UiMessage()

    /** The file was not written. */
    object ExportError : UiMessage()

    data class ImportError(val errorMessage: String) : UiMessage()

    // ===== CSV =====

    /** A CSV file was written; [type] names what it holds, as a string resource. */
    data class CsvExportSuccess(@StringRes val type: Int, val count: Int) : UiMessage()

    data class CsvTemplateExported(val exerciseCount: Int) : UiMessage()

    object CsvEmpty : UiMessage()

    data class CsvImportSuccess(val successCount: Int) : UiMessage()

    /** CSV import partly succeeded. */
    data class CsvImportPartial(val successCount: Int, val errorCount: Int) : UiMessage()

    // ===== Backup =====

    object BackupSaved : UiMessage()

    object BackupFailed : UiMessage()

    // ===== Clipboard =====

    object CopiedToClipboard : UiMessage()

    // ===== Programs =====

    object ProgramDuplicated : UiMessage()
    data class StarterAdded(val name: String) : UiMessage()
    object PrintUnavailable : UiMessage()
    object PrintFailed : UiMessage()

    // ===== Community share =====

    data class CommunityShareExportComplete(
        val exerciseCount: Int,
        val programCount: Int,
        val intervalProgramCount: Int
    ) : UiMessage()

    data class CommunityShareImportComplete(
        val report: CommunityShareImportReport
    ) : UiMessage()

    data class CommunityShareImportError(val issue: ImportIssue) : UiMessage()

    /** The file is too large. */
    data class FileTooLarge(val limitMb: Int) : UiMessage()

    /** The wrong kind of file. */
    data class WrongFileType(val detected: String, val expected: String) : UiMessage()

    // ===== Catalogue =====

    /** A catalogue step became a new library exercise */
    data class CatalogueAdded(val name: String) : UiMessage()

    /** An existing exercise of the same name was linked to a catalogue step */
    data class CatalogueLinked(val name: String) : UiMessage()

    /** An exercise of that name is already linked to another step; nothing changed */
    data class CatalogueNameTaken(val name: String) : UiMessage()

    // ===== Errors =====

    object ErrorOccurred : UiMessage()
}
