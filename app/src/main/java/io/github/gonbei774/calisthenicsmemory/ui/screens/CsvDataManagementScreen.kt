package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import android.provider.OpenableColumns
import android.util.Log
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvImportReport
import io.github.gonbei774.calisthenicsmemory.viewmodel.BodyWeightPreview
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvType
import io.github.gonbei774.calisthenicsmemory.viewmodel.parseCsvRecords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvDataManagementScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showCsvExportDialog by remember { mutableStateOf(false) }
    var showCsvImportPreview by remember { mutableStateOf(false) }
    // What a body weight file would add, for its preview; null for the other kinds of file.
    var bodyWeightPreview by remember { mutableStateOf<BodyWeightPreview?>(null) }
    var csvImportType by remember { mutableStateOf<CsvType?>(null) }
    var csvImportDataCount by remember { mutableIntStateOf(0) }
    var pendingCsvString by remember { mutableStateOf<String?>(null) }
    var csvFileName by remember { mutableStateOf<String?>(null) }
    var showImportResult by remember { mutableStateOf(false) }
    var importReport by remember { mutableStateOf<CsvImportReport?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showBackupConfirmation by remember { mutableStateOf(false) }

    val csvExportGroupsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val csvData = viewModel.exportGroups()
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(csvData.toByteArray())
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { }
                } finally {
                    isLoading = false
                }
            }
        }
    }

    val csvExportExercisesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val csvData = viewModel.exportExercises()
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(csvData.toByteArray())
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { }
                } finally {
                    isLoading = false
                }
            }
        }
    }

    val csvExportRecordsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val csvData = viewModel.exportRecords()
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(csvData.toByteArray())
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { }
                } finally {
                    isLoading = false
                }
            }
        }
    }

    // CSV export: the body weight list
    val csvExportBodyWeightsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val csvData = viewModel.exportBodyWeights()
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(csvData.toByteArray())
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { }
                } finally {
                    isLoading = false
                }
            }
        }
    }

    val csvExportRecordTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val csvData = viewModel.exportRecordTemplate()
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(csvData.toByteArray())
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { }
                } finally {
                    isLoading = false
                }
            }
        }
    }

    // Read here, not in the launcher callback: a resource looked up later could be in the wrong language.
    val notRecognisedText = stringResource(R.string.csv_not_recognised)
    val unreadableText = stringResource(R.string.file_unreadable)

    // CSV import, detecting the kind of file.
    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isLoading = true
                try {
                    withContext(Dispatchers.IO) {
                        val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
                        } ?: "unknown.csv"

                        // Read with a limit, so a huge file is refused instead of filling the memory.
                        val csvData = BackupFileIo.readUtf8(openStream = { context.contentResolver.openInputStream(uri) })

                        if (csvData.isNotEmpty()) {
                            val detectedType = detectCsvType(csvData)

                            if (detectedType != null) {
                                val records = parseCsvRecords(csvData)
                                val dataCount = if (records.size > 1) records.size - 1 else 0
                                val weightPreview = if (detectedType == CsvType.BODY_WEIGHTS) viewModel.previewBodyWeights(csvData) else null

                                withContext(Dispatchers.Main) {
                                    bodyWeightPreview = weightPreview
                                    csvImportType = detectedType
                                    csvFileName = fileName
                                    csvImportDataCount = dataCount
                                    pendingCsvString = csvData
                                    showCsvImportPreview = true
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    Log.e("CsvDataManagementScreen", "CSV type detection failed")
                                    viewModel.showSnackbar(UiMessage.ImportError(notRecognisedText))
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: BackupSizeLimitException) {
                    viewModel.showSnackbar(UiMessage.FileTooLarge(BackupFileIo.MAX_BACKUP_BYTES / (1024 * 1024)))
                } catch (e: Exception) {
                    Log.e("CsvDataManagementScreen", "CSV import error", e)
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
                        BackupFileIo.writeUtf8(
                            openStream = { context.contentResolver.openOutputStream(uri) },
                            value = exported.json
                        )
                        true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("CsvDataManagementScreen", "Backup before import failed", e)
                    false
                }

                viewModel.showBackupResult(backupSuccess)

                try {
                    pendingCsvString?.let { csvData ->
                        val report = executeCsvImport(viewModel, csvData, csvImportType)
                        withContext(Dispatchers.Main) {
                            if (report != null) {
                                importReport = report
                                showImportResult = true
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("CsvDataManagementScreen", "Import error after backup", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isLoading = false
                        pendingCsvString = null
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
        topBar = { KalLargeTopBar(title = stringResource(R.string.section_partial_data_management), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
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
                    text = stringResource(R.string.section_partial_data_management_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                SegmentGroup {
                    SettingLinkRow(
                        title = stringResource(R.string.csv_export),
                        description = stringResource(R.string.csv_export_description),
                        icon = AppIcons.Upload,
                        onClick = { if (!isLoading) showCsvExportDialog = true },
                    )
                    SettingLinkRow(
                        title = stringResource(R.string.csv_import),
                        description = stringResource(R.string.csv_import_description),
                        icon = AppIcons.Download,
                        onClick = { if (!isLoading) csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values")) },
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

    if (showCsvExportDialog) {
        AlertDialog(
            onDismissRequest = { showCsvExportDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.csv_export),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = {
                            showCsvExportDialog = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                            val fileName = "groups_${dateTime.format(formatter)}.csv"
                            csvExportGroupsLauncher.launch(fileName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.csv_export_groups),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.csv_export_groups_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = {
                            showCsvExportDialog = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                            val fileName = "exercises_${dateTime.format(formatter)}.csv"
                            csvExportExercisesLauncher.launch(fileName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.Exercise, contentDescription = null, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.csv_export_exercises),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.csv_export_exercises_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Records (real data).
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = {
                            showCsvExportDialog = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                            val fileName = "records_${dateTime.format(formatter)}.csv"
                            csvExportRecordsLauncher.launch(fileName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.Chart, contentDescription = null, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.csv_export_records),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.csv_export_records_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Body weight
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = {
                            showCsvExportDialog = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                            csvExportBodyWeightsLauncher.launch("body_weight_${dateTime.format(formatter)}.csv")
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.BodyWeight, contentDescription = null, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.body_weight_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.csv_export_body_weights_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = {
                            showCsvExportDialog = false
                            val dateTime = LocalDateTime.now()
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                            val fileName = "record_template_${dateTime.format(formatter)}.csv"
                            csvExportRecordTemplateLauncher.launch(fileName)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(AppIcons.List, contentDescription = null, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.csv_export_record_template),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.csv_export_record_template_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), { showCsvExportDialog = false })
            }
        )
    }

    if (showCsvImportPreview) {
        AlertDialog(
            onDismissRequest = {
                showCsvImportPreview = false
                pendingCsvString = null
                bodyWeightPreview = null
            },
            title = {
                Text(
                    text = stringResource(R.string.csv_import_preview),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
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
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.csv_file),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = csvFileName ?: "unknown.csv",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.csv_type),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = getCsvTypeLocalizedString(csvImportType),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.csv_items),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$csvImportDataCount",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // A body weight file: what would be added, and the unit it is read in.
                            bodyWeightPreview?.let { preview ->
                                listOf(
                                    R.string.body_weight_import_to_add to preview.toAdd,
                                    R.string.body_weight_import_existing to preview.alreadyThere,
                                    R.string.body_weight_import_unreadable to preview.unreadable,
                                ).forEach { (label, count) ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = stringResource(label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("$count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.body_weight_import_kg_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.import_action), {
                        showCsvImportPreview = false
                        showBackupConfirmation = true
                    })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                        showCsvImportPreview = false
                        pendingCsvString = null
                        bodyWeightPreview = null
                    })
            }
        )
    }

    if (showImportResult && importReport != null) {
        val report = importReport!!
        var showSkippedItems by remember { mutableStateOf(false) }
        var showErrors by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                showImportResult = false
                importReport = null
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
                    modifier = Modifier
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = stringResource(R.string.csv_import_success_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${report.successCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = stringResource(R.string.csv_import_skipped_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${report.skippedCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = stringResource(R.string.csv_import_error_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                Text(
                                    text = "${report.errorCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Skipped rows (collapsible).
                    if (report.skippedItems.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = MaterialTheme.shapes.extraSmall,
                            onClick = { showSkippedItems = !showSkippedItems }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.csv_import_skipped_items, report.skippedCount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        if (showSkippedItems) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(showSkippedItems, enter = expandVertically(), exit = shrinkVertically()) {
                                    Column {
                                        Column(
                                            modifier = Modifier.padding(top = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            report.skippedItems.take(10).forEach { item ->
                                                Text(
                                                    text = "\u2022 ${item.text(context)}",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                            if (report.skippedItems.size > 10) {
                                                Text(
                                                    text = (report.skippedItems.size - 10).let { countText(R.plurals.csv_import_more_items, it) },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Errors (collapsible).
                    if (report.errorCount > 0) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = MaterialTheme.shapes.extraSmall,
                            onClick = { showErrors = !showErrors }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.csv_import_errors, report.errorCount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        if (showErrors) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }

                                AnimatedVisibility(showErrors, enter = expandVertically(), exit = shrinkVertically()) {
                                    Column {
                                        Column(
                                            modifier = Modifier.padding(top = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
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
                        }
                    }
                }
            },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                        showImportResult = false
                        importReport = null
                    })
            }
        )
    }

    if (showBackupConfirmation) {
        AlertDialog(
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
                    modifier = Modifier.fillMaxWidth(),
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
                            pendingCsvString?.let { csvData ->
                                scope.launch {
                                    isLoading = true
                                    try {
                                        val report = executeCsvImport(viewModel, csvData, csvImportType)
                                        withContext(Dispatchers.Main) {
                                            if (report != null) {
                                                importReport = report
                                                showImportResult = true
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Log.e("CsvDataManagementScreen", "CSV import error", e)
                                    } finally {
                                        isLoading = false
                                        pendingCsvString = null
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
                        pendingCsvString = null
                    })
            }
        )
    }
}
