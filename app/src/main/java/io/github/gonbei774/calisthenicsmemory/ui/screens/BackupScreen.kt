package io.github.gonbei774.calisthenicsmemory.ui.screens

import kotlinx.serialization.json.JsonObject
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.util.syncSystemAppLanguage
import io.github.gonbei774.calisthenicsmemory.data.LanguagePreferences
import android.content.Context
import android.app.Activity
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import android.util.Log
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.viewmodel.setCount
import androidx.compose.runtime.mutableIntStateOf
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LoadingIndicator
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.AutoBackup
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSyncController
import io.github.gonbei774.calisthenicsmemory.data.AutoBackupResult
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    /** Opened from "Back up now": asks where to save straight away. */
    exportNow: Boolean = false,
    onExportStarted: () -> Unit = {},
    profileSyncSection: (@Composable (onRestore: (Uri) -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showDataPreview by remember { mutableStateOf(false) }
    var showImportWarning by remember { mutableStateOf(false) }
    // A restore overwrites everything. A backup first is offered, not required; when one was saved and
    // read back for this restore the dialog says so. A new file starts over.
    var restoreBackupVerified by remember(viewModel.pendingBackupImport) { mutableStateOf(false) }
    var importFileName by remember { mutableStateOf<String?>(null) }
    var importGroupCount by remember { mutableIntStateOf(0) }
    var importExerciseCount by remember { mutableIntStateOf(0) }
    var importRecordCount by remember { mutableIntStateOf(0) }
    // Everything else the file replaces, so the preview names all of it.
    var importOtherCounts by remember { mutableStateOf(listOf<Pair<Int, Int>>()) }
    var importAnomalyCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    val backupPrefs = remember { BackupPreferences(context) }
    var lastBackupAt by remember { mutableStateOf(backupPrefs.getLastBackupAtMillis()) }
    val markBackedUp = {
        val now = System.currentTimeMillis()
        backupPrefs.setLastBackupAtMillis(now)
        lastBackupAt = now
    }

    // Automatic backups: the folder is picked once and kept through a persisted grant; the daily job does the rest.
    var autoEnabled by remember { mutableStateOf(backupPrefs.isAutoEnabled()) }
    var autoFolder by remember { mutableStateOf(backupPrefs.getAutoFolder()) }
    var autoResult by remember { mutableStateOf(backupPrefs.getAutoResult()) }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            // Without a lasting permission the daily job could never write there.
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (e: SecurityException) {
                Log.e("BackupScreen", "The folder gives no lasting permission", e)
                viewModel.showSnackbar(UiMessage.ErrorOccurred)
                return@rememberLauncherForActivityResult
            }
            autoFolder?.toUri()?.takeIf { it != uri && !FolderSyncController.usesFolder(context, it) }?.let { old ->
                runCatching { context.contentResolver.releasePersistableUriPermission(old, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            }
            backupPrefs.setAuto(true, uri.toString())
            autoEnabled = true
            autoFolder = uri.toString()
            autoResult = null
            AutoBackup.schedule(context)
        }
    }
    val turnAutoOff = {
        AutoBackup.cancel(context)
        autoFolder?.toUri()?.takeUnless { FolderSyncController.usesFolder(context, it) }?.let { old ->
            runCatching { context.contentResolver.releasePersistableUriPermission(old, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        }
        backupPrefs.setAuto(false, null)
        autoEnabled = false
        autoFolder = null
        autoResult = null
    }

    // Read here, not in the launcher callback: a resource looked up later could be in the wrong language.
    val unreadableText = stringResource(R.string.file_unreadable)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            isLoading = true
            try {
                when (val result = viewModel.exportData()) {
                    is BackupResult.Success -> {
                        val readable = withContext(Dispatchers.IO) {
                            BackupFileIo.writeAndVerify(
                                openOutput = { context.contentResolver.openOutputStream(uri, "wt") },
                                openInput = { context.contentResolver.openInputStream(uri) },
                                value = result.value.json,
                                isRestorable = { viewModel.parseBackupData(it) is BackupResult.Success },
                            )
                        }
                        if (readable) {
                            markBackedUp()
                            val summary = result.value.summary
                            viewModel.showSnackbar(UiMessage.ExportComplete(summary.groups, summary.exercises, summary.sets))
                        } else {
                            viewModel.showSnackbar(UiMessage.ExportError)
                        }
                    }
                    is BackupResult.Failure -> viewModel.showSnackbar(UiMessage.ExportError)
                }
            } catch (_: CancellationException) {
                // Cancellation is not a failed export.
            } catch (e: Exception) {
                // A provider may refuse with more than an IOException (a SecurityException, for one).
                Log.e("BackupScreen", "Export failed", e)
                viewModel.showSnackbar(UiMessage.ExportError)
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(exportNow) {
        if (exportNow) {
            onExportStarted()
            exportLauncher.launch(backupFileName())
        }
    }

    // The backup made before an import, saved where the user picks.
    val backupBeforeImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isLoading = true
                var success = false
                try {
                    when (val result = viewModel.exportData()) {
                        is BackupResult.Success -> {
                            val readable = withContext(Dispatchers.IO) {
                                BackupFileIo.writeAndVerify(
                                    openOutput = { context.contentResolver.openOutputStream(uri, "wt") },
                                    openInput = { context.contentResolver.openInputStream(uri) },
                                    value = result.value.json,
                                    isRestorable = { viewModel.parseBackupData(it) is BackupResult.Success },
                                )
                            }
                            if (readable) {
                                success = true
                                restoreBackupVerified = true
                                markBackedUp()
                            }
                            viewModel.showBackupResult(readable)
                            showImportWarning = true
                        }
                        is BackupResult.Failure -> viewModel.showBackupResult(false)
                    }
                } catch (_: CancellationException) {
                    // Keep the parsed payload and do not report cancellation as failure.
                } catch (e: Exception) {
                    Log.e("BackupScreen", "Backup before import failed", e)
                    viewModel.showBackupResult(false)
                } finally {
                    isLoading = false
                    // Back to the import dialog, which offers the backup again.
                    if (!success) showImportWarning = true
                }
            }
        } else {
            showImportWarning = true
        }
    }

    // The selected URI is read exactly once.
    fun preview(uri: Uri) {
        scope.launch {
            isLoading = true
            try {
                val fileName = withContext(Dispatchers.IO) {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
                    } ?: uri.lastPathSegment ?: "unknown.json"
                }
                val jsonData = withContext(Dispatchers.IO) {
                    BackupFileIo.readUtf8(
                        openStream = { context.contentResolver.openInputStream(uri) }
                    )
                }
                if (viewModel.detectJsonFileType(jsonData) == "share") {
                    viewModel.showWrongFileTypeMessage(detected = "share", expected = "backup")
                } else when (val parsed = viewModel.parseBackupData(jsonData)) {
                    is BackupResult.Success -> {
                        val backupData = parsed.value.data
                        viewModel.pendingBackupImport = backupData
                        importAnomalyCount = parsed.value.anomalies.size
                        importFileName = fileName
                        importGroupCount = backupData.groups.size
                        importExerciseCount = backupData.exercises.size
                        importRecordCount = backupData.setCount()
                        importOtherCounts = listOf(
                            R.string.program_list_title to backupData.programs.size,
                            R.string.interval_list_title to backupData.intervalPrograms.size,
                            R.string.todo_title to backupData.todoTasks.size,
                            R.string.body_weight_title to backupData.bodyWeights.size,
                        ) + listOfNotNull(viewModel.settingsCount(backupData).takeIf { it > 0 }?.let { R.string.settings to it })
                        showDataPreview = true
                    }
                    is BackupResult.Failure -> viewModel.showSnackbar(UiMessage.ImportError(parsed.userText(context)))
                }
            } catch (_: CancellationException) {
                // Cancellation is not a failed import.
            } catch (e: BackupSizeLimitException) {
                viewModel.showSnackbar(UiMessage.FileTooLarge(BackupFileIo.MAX_BACKUP_BYTES / (1024 * 1024)))
            } catch (e: Exception) {
                Log.e("BackupScreen", "Reading the backup failed", e)
                viewModel.showSnackbar(UiMessage.ImportError(unreadableText))
            } finally {
                isLoading = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) preview(uri)
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.section_full_backup), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.section_full_backup_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SegmentGroup {
                    SettingLinkRow(
                        title = stringResource(R.string.export_data),
                        description = lastBackupAt?.let { stringResource(R.string.backup_last, formatBackupTime(it)) }
                            ?: stringResource(R.string.backup_never),
                        icon = AppIcons.Upload,
                        onClick = {
                            if (!isLoading) {
                                exportLauncher.launch(backupFileName())
                            }
                        },
                    )
                    SettingLinkRow(
                        title = stringResource(R.string.import_data),
                        icon = AppIcons.Download,
                        onClick = { if (!isLoading) importLauncher.launch(arrayOf("application/json")) },
                    )
                }
            }

            item {
                SegmentGroup {
                    SettingSwitchRow(
                        title = stringResource(R.string.backup_auto_title),
                        description = stringResource(R.string.backup_auto_description),
                        icon = AppIcons.Save,
                        checked = autoEnabled,
                        onCheckedChange = { on -> if (on) folderLauncher.launch(null) else turnAutoOff() },
                    )
                    if (autoEnabled) {
                        val folderName = autoFolder?.let { it.toUri().lastPathSegment?.substringAfterLast(':')?.ifEmpty { null } }
                        SettingLinkRow(
                            title = stringResource(R.string.backup_auto_change),
                            description = when (autoResult) {
                                AutoBackupResult.FOLDER_LOST -> stringResource(R.string.backup_auto_folder_lost)
                                AutoBackupResult.FAILED -> stringResource(R.string.backup_auto_failed)
                                else -> stringResource(R.string.backup_auto_folder, folderName ?: "")
                            },
                            icon = AppIcons.Folder,
                            onClick = { folderLauncher.launch(null) },
                        )
                    }
                }
            }

            if (profileSyncSection != null) item { profileSyncSection { if (!isLoading) preview(it) } }

            // Raw database restore, for recovery files the app exports when it cannot open its data.
            item {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.recovery_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.recovery_section_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecoveryRestoreButton()
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    // Step 1: show what the file holds.
    if (showDataPreview) {
        KalAlertDialog(
            onDismissRequest = {
                showDataPreview = false
                viewModel.pendingBackupImport = null
            },
            title = {
                Text(
                    text = stringResource(R.string.import_data_preview_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.file_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            Text(
                                text = importFileName ?: "unknown.json",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.data_contents),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.groups),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = countText(R.plurals.count_items, importGroupCount),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.exercises),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = countText(R.plurals.count_items, importExerciseCount),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.sets_label),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = countText(R.plurals.set_count, importRecordCount),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            importOtherCounts.forEach { (label, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(label),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = countText(R.plurals.count_items, count),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (importAnomalyCount > 0) {
                        Text(
                            text = stringResource(R.string.import_anomalies_notice, importAnomalyCount),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            lineHeight = 20.sp
                        )
                    }

                    Text(
                        text = stringResource(R.string.import_data_preview_message),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 22.sp
                    )
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.next), {
                        showDataPreview = false
                        showImportWarning = true
                    })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                        showDataPreview = false
                        viewModel.pendingBackupImport = null
                    })
            }
        )
    }

    // Step 2: the import warning.
    // Without a file (the app was closed meanwhile) there is nothing to confirm.
    if (showImportWarning && viewModel.pendingBackupImport != null) {
        KalAlertDialog(
            onDismissRequest = {
                showImportWarning = false
                viewModel.pendingBackupImport = null
            },
            title = {
                Text(
                    text = stringResource(R.string.data_overwrite_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.existing_data_will_be_deleted),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.cannot_undo),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (restoreBackupVerified) Text(stringResource(R.string.import_backup_verified), style = MaterialTheme.typography.bodyLarge)
                    // The backup offer lives here, so an import asks twice (preview, then this)
                    // rather than three times.
                    KalOutlinedButton(stringResource(R.string.backup_and_continue), {
                            showImportWarning = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
                            backupBeforeImportLauncher.launch("kalimory_backup_${dateTime.format(formatter)}.json")
                        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.import_confirm), {
                        viewModel.pendingBackupImport?.let { backupData ->
                            scope.launch {
                                isLoading = true
                                try {
                                    when (val result = viewModel.importData(backupData)) {
                                        is BackupResult.Success -> {
                                            val summary = result.value
                                            viewModel.showSnackbar(UiMessage.ImportComplete(summary.groups, summary.exercises, summary.sets))
                                            showImportWarning = false
                                            viewModel.pendingBackupImport = null
                                            if (viewModel.settingsCount(backupData) > 0) applyRestoredSettings(context, backupData)
                                        }
                                        is BackupResult.Failure -> {
                                            viewModel.showSnackbar(UiMessage.ImportError(result.userText(context)))
                                            // Keep both the dialog and exact parsed payload for retry.
                                        }
                                    }
                                } catch (_: CancellationException) {
                                    // Keep the payload; cancellation is not a failed restore.
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    }, enabled = !isLoading)
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                        showImportWarning = false
                        viewModel.pendingBackupImport = null
                    })
            }
        )
    }

}

/** Shows restored settings: the activity reads most of them once. */
private fun applyRestoredSettings(context: Context, backupData: BackupData) {
    // Android 13+ keeps its own app language, which would win at the next start.
    if ((backupData.settings as? JsonObject)?.containsKey("language") == true) {
        syncSystemAppLanguage(context, LanguagePreferences(context).getLanguage())
    }
    (context as? Activity)?.recreate()
}

/** The last backup time in the user's locale and time zone, for example "Sep 28, 2026, 9:57 PM". */
internal fun formatBackupTime(epochMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
    java.time.Instant.ofEpochMilli(epochMillis).atZone(zone)
        .format(DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM, java.time.format.FormatStyle.SHORT))

private fun backupFileName() =
    "kalimory_backup_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))}.json"
