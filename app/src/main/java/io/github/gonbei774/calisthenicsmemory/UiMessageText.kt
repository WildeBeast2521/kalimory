package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage

/**
 * Turns a UiMessage into a string in the current language.
 * Reading the resources in the UI layer follows a language change at once.
 */
@Composable
fun UiMessage.toMessageString(): String {
    return when (this) {
        is UiMessage.ExerciseAdded -> stringResource(R.string.exercise_added)
        is UiMessage.ExerciseUpdated -> stringResource(R.string.exercise_updated)
        is UiMessage.ExerciseDeleted -> stringResource(R.string.exercise_deleted)
        is UiMessage.ExerciseAlreadyExists -> stringResource(R.string.exercise_already_exists)
        is UiMessage.AlreadyRegistered -> {
            val typeLabel = stringResource(if (type == "Dynamic") R.string.dynamic_label else R.string.isometric_label)
            stringResource(R.string.already_registered_format, name, typeLabel)
        }
        is UiMessage.AlreadyInUse -> {
            val typeLabel = stringResource(if (type == "Dynamic") R.string.dynamic_label else R.string.isometric_label)
            stringResource(R.string.already_in_use_format, name, typeLabel)
        }
        is UiMessage.SetsRecorded -> countText(R.plurals.sets_recorded, count)
        is UiMessage.RecordUpdated -> stringResource(R.string.record_updated)
        is UiMessage.RecordDeleted -> stringResource(R.string.record_deleted)
        is UiMessage.GroupCreated -> stringResource(R.string.group_created)
        is UiMessage.GroupRenamed -> stringResource(R.string.group_renamed)
        is UiMessage.GroupDeleted -> stringResource(R.string.group_deleted)
        is UiMessage.GroupAlreadyExists -> stringResource(R.string.group_already_exists)
        is UiMessage.ExportComplete -> stringResource(
            R.string.export_complete,
            countText(R.plurals.group_count, groupCount),
            countText(R.plurals.exercise_count, exerciseCount),
            countText(R.plurals.set_count, setCount),
        )
        is UiMessage.ImportComplete -> stringResource(
            R.string.import_complete,
            countText(R.plurals.group_count, groupCount),
            countText(R.plurals.exercise_count, exerciseCount),
            countText(R.plurals.set_count, setCount),
        )
        is UiMessage.ExportError -> stringResource(R.string.export_error)
        is UiMessage.ImportError -> stringResource(R.string.import_error, errorMessage)
        is UiMessage.CsvExportSuccess -> stringResource(R.string.csv_export_success, stringResource(type), countText(R.plurals.count_items, count))
        is UiMessage.CsvTemplateExported -> stringResource(R.string.csv_template_exported, countText(R.plurals.exercise_count, exerciseCount))
        is UiMessage.CsvEmpty -> stringResource(R.string.csv_empty)
        is UiMessage.CsvImportSuccess -> stringResource(R.string.csv_import_success, countText(R.plurals.count_records, successCount))
        is UiMessage.CsvImportPartial -> stringResource(
            R.string.csv_import_partial,
            countText(R.plurals.count_records, successCount),
            countText(R.plurals.csv_error_count, errorCount),
        )
        is UiMessage.BackupSaved -> stringResource(R.string.backup_saved_successfully)
        is UiMessage.BackupFailed -> stringResource(R.string.backup_failed)
        is UiMessage.CopiedToClipboard -> stringResource(R.string.copied_to_clipboard)
        is UiMessage.ProgramDuplicated -> stringResource(R.string.program_duplicated)
        is UiMessage.StarterAdded -> stringResource(R.string.starter_added, name)
        is UiMessage.PrintUnavailable -> stringResource(R.string.print_unavailable)
        is UiMessage.PrintFailed -> stringResource(R.string.print_failed)
        is UiMessage.CommunityShareExportComplete ->
            stringResource(R.string.share_export_complete, exerciseCount, programCount, intervalProgramCount)
        is UiMessage.CommunityShareImportComplete -> {
            val r = report
            stringResource(R.string.share_import_complete, r.exercisesAdded, r.exercisesSkipped, r.programsAdded, r.intervalProgramsAdded)
        }
        is UiMessage.CommunityShareImportError ->
            stringResource(R.string.share_import_error, issue.text(LocalContext.current))
        is UiMessage.FileTooLarge -> stringResource(R.string.file_too_large, limitMb)
        is UiMessage.WrongFileType -> stringResource(R.string.wrong_file_type, detected, expected)
        is UiMessage.CatalogueAdded -> stringResource(R.string.catalogue_added, name)
        is UiMessage.CatalogueLinked -> stringResource(R.string.catalogue_linked, name)
        is UiMessage.CatalogueNameTaken -> stringResource(R.string.catalogue_name_taken, name)
        is UiMessage.ErrorOccurred -> stringResource(R.string.error_occurred)
    }
}
