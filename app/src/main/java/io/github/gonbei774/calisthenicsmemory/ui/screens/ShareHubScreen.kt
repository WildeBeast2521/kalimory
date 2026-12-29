package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LoadingIndicator
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import android.net.Uri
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
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.CommunityShareData
import io.github.gonbei774.calisthenicsmemory.viewmodel.CommunityShareImportReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareHubScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCommunityShareExport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unreadableText = stringResource(R.string.file_unreadable)

    var showShareImportPreview by remember { mutableStateOf(false) }
    var showShareImportResult by remember { mutableStateOf(false) }
    var shareImportFileName by remember { mutableStateOf<String?>(null) }
    var shareImportPreviewData by remember { mutableStateOf<CommunityShareData?>(null) }
    var shareImportPreviewReport by remember { mutableStateOf<CommunityShareImportReport?>(null) }
    var shareImportReport by remember { mutableStateOf<CommunityShareImportReport?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showBackupConfirmation by remember { mutableStateOf(false) }

    val shareImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
                        } ?: "unknown.json"

                        // Read with a limit, so a huge file is refused instead of filling the memory.
                        val jsonData = BackupFileIo.readUtf8(openStream = { context.contentResolver.openInputStream(uri) })

                        if (jsonData.isNotEmpty()) {
                            val fileType = viewModel.detectJsonFileType(jsonData)
                            if (fileType == "backup") {
                                withContext(Dispatchers.Main) {
                                    viewModel.showWrongFileTypeMessage(
                                        detected = "backup",
                                        expected = "share"
                                    )
                                }
                                return@withContext
                            }

                            val json = Json { ignoreUnknownKeys = true }
                            val shareData = json.decodeFromString<CommunityShareData>(jsonData)
                            val preview = viewModel.previewCommunityShareImport(shareData)

                            withContext(Dispatchers.Main) {
                                viewModel.pendingShareImport = jsonData
                                shareImportFileName = fileName
                                shareImportPreviewData = shareData
                                shareImportPreviewReport = preview
                                showShareImportPreview = true
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: BackupSizeLimitException) {
                    viewModel.showSnackbar(UiMessage.FileTooLarge(BackupFileIo.MAX_BACKUP_BYTES / (1024 * 1024)))
                } catch (e: Exception) {
                    android.util.Log.e("ShareHubScreen", "Failed to read share import file", e)
                    viewModel.showSnackbar(UiMessage.ImportError(unreadableText))
                } finally {
                    isLoading = false
                }
            }
        }
    }

    // The backup made before an import, saved where the user picks.
    val backupBeforeImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isLoading = true
                val backupSuccess = try {
                    withContext(Dispatchers.IO) {
                        val exported = when (val result = viewModel.exportData()) {
                            is BackupResult.Success -> result.value
                            is BackupResult.Failure -> throw IOException(result.message, result.cause)
                        }
                        BackupFileIo.writeAndVerify(
                            openOutput = { context.contentResolver.openOutputStream(uri, "wt") },
                            openInput = { context.contentResolver.openInputStream(uri) },
                            value = exported.json,
                            isRestorable = { viewModel.parseBackupData(it) is BackupResult.Success },
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.e("ShareHubScreen", "Backup before import failed", e)
                    false
                }

                viewModel.showBackupResult(backupSuccess)
                // Nothing is imported without the backup that was asked for: back to the question.
                if (!backupSuccess) {
                    isLoading = false
                    showBackupConfirmation = true
                    return@launch
                }

                try {
                    viewModel.pendingShareImport?.let { jsonData ->
                        val report = withContext(Dispatchers.IO) {
                            viewModel.importCommunityShare(jsonData)
                        }
                        withContext(Dispatchers.Main) {
                            shareImportReport = report
                            showShareImportResult = true
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ShareHubScreen", "Import error after backup", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isLoading = false
                        viewModel.pendingShareImport = null
                    }
                }
            }
        } else {
            showBackupConfirmation = true
        }
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.share_section_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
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
                    text = stringResource(R.string.share_section_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SegmentGroup {
                    SettingLinkRow(
                        title = stringResource(R.string.share_export_title),
                        description = stringResource(R.string.share_export_description),
                        icon = AppIcons.Upload,
                        onClick = { onNavigateToCommunityShareExport() },
                    )
                    SettingLinkRow(
                        title = stringResource(R.string.share_import_title),
                        description = stringResource(R.string.share_import_description),
                        icon = AppIcons.Download,
                        onClick = { if (!isLoading) shareImportLauncher.launch(arrayOf("application/json")) },
                    )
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

    if (showShareImportPreview && shareImportPreviewReport != null) {
        val preview = shareImportPreviewReport!!
        SyncAwareAlertDialog(
            onDismissRequest = {
                showShareImportPreview = false
                viewModel.pendingShareImport = null
                shareImportPreviewData = null
                shareImportPreviewReport = null
            },
            title = {
                Text(
                    text = stringResource(R.string.share_import_dialog_title),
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
                        shape = MaterialTheme.shapes.extraSmall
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
                                text = shareImportFileName ?: "unknown.json",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    val hasNewItems = preview.groupsAdded > 0 || preview.exercisesAdded > 0 ||
                            preview.programsAdded > 0 || preview.intervalProgramsAdded > 0
                    if (hasNewItems) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.share_import_preview_new),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                if (preview.groupsAdded > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.groups), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(text = "${preview.groupsAdded}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (preview.exercisesAdded > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.exercises), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(text = "${preview.exercisesAdded}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (preview.programsAdded > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.share_tab_programs), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(text = "${preview.programsAdded}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (preview.intervalProgramsAdded > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.share_tab_intervals), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(text = "${preview.intervalProgramsAdded}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Skipped or reused.
                    val hasSkippedItems = preview.groupsReused > 0 || preview.exercisesSkipped > 0 ||
                            preview.programsSkipped > 0 || preview.intervalProgramsSkipped > 0
                    if (hasSkippedItems) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.share_import_preview_exists),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                if (preview.groupsReused > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.groups), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(text = countText(R.plurals.share_import_reused, preview.groupsReused), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (preview.exercisesSkipped > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.exercises), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(text = countText(R.plurals.share_import_skipped, preview.exercisesSkipped), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (preview.programsSkipped > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.share_tab_programs), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(text = countText(R.plurals.share_import_skipped, preview.programsSkipped), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (preview.intervalProgramsSkipped > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = stringResource(R.string.share_tab_intervals), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(text = countText(R.plurals.share_import_skipped, preview.intervalProgramsSkipped), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // When everything already exists.
                    if (!hasNewItems) {
                        Text(
                            text = stringResource(R.string.share_import_preview_nothing),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.import_action), {
                        showShareImportPreview = false
                        shareImportPreviewData = null
                        shareImportPreviewReport = null
                        showBackupConfirmation = true
                    })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                        showShareImportPreview = false
                        viewModel.pendingShareImport = null
                        shareImportPreviewData = null
                        shareImportPreviewReport = null
                    })
            }
        )
    }

    if (showShareImportResult && shareImportReport != null) {
        val report = shareImportReport!!
        SyncAwareAlertDialog(
            onDismissRequest = {
                showShareImportResult = false
                shareImportReport = null
            },
            title = {
                Text(
                    text = stringResource(R.string.csv_import_completed),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Groups
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.groups),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.share_import_added_reused,
                                        countText(R.plurals.share_import_added, report.groupsAdded),
                                        countText(R.plurals.share_import_reused, report.groupsReused),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            // Exercises
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.exercises),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.share_import_added_skipped,
                                        countText(R.plurals.share_import_added, report.exercisesAdded),
                                        countText(R.plurals.share_import_skipped, report.exercisesSkipped),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            // Programs
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.share_tab_programs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.share_import_added_skipped,
                                        countText(R.plurals.share_import_added, report.programsAdded),
                                        countText(R.plurals.share_import_skipped, report.programsSkipped),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            // Intervals
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.share_tab_intervals),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.share_import_added_skipped,
                                        countText(R.plurals.share_import_added, report.intervalProgramsAdded),
                                        countText(R.plurals.share_import_skipped, report.intervalProgramsSkipped),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (report.errors.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.share_import_errors, report.errors.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                report.errors.take(10).forEach { error ->
                                    Text(
                                        text = "\u2022 ${error.text(context)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        lineHeight = 16.sp
                                    )
                                }
                                if (report.errors.size > 10) {
                                    Text(
                                        text = (report.errors.size - 10).let { countText(R.plurals.csv_import_more_items, it) },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                        showShareImportResult = false
                        shareImportReport = null
                    })
            }
        )
    }

    if (showBackupConfirmation && viewModel.pendingShareImport != null) {
        SyncAwareAlertDialog(
            onDismissRequest = {
                showBackupConfirmation = false
            },
            title = {
                Text(
                    text = stringResource(R.string.backup_before_import_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.backup_before_import_message),
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )

                    KalButton(stringResource(R.string.backup_and_continue), {
                            showBackupConfirmation = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
                            val fileName = "kalimory_backup_${dateTime.format(formatter)}.json"
                            backupBeforeImportLauncher.launch(fileName)
                        }, modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp))

                    KalOutlinedButton(stringResource(R.string.skip_and_continue), {
                            showBackupConfirmation = false
                            viewModel.pendingShareImport?.let { jsonData ->
                                scope.launch {
                                    isLoading = true
                                    try {
                                        val report = withContext(Dispatchers.IO) {
                                            viewModel.importCommunityShare(jsonData)
                                        }
                                        shareImportReport = report
                                        showShareImportResult = true
                                    } catch (e: Exception) {
                                        android.util.Log.e("ShareHubScreen", "Share import error", e)
                                    } finally {
                                        isLoading = false
                                        viewModel.pendingShareImport = null
                                    }
                                }
                            }
                        }, modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp))
                }
            },
            confirmButton = {},
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                        showBackupConfirmation = false
                        viewModel.pendingShareImport = null
                    })
            }
        )
    }
}
