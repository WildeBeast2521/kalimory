package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.util.Log
import kotlinx.coroutines.CancellationException
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@Composable
fun CommunityShareExportScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val programs by viewModel.programs.collectAsState()
    val intervalPrograms by viewModel.intervalPrograms.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val groups by viewModel.groups.collectAsState()

    var selectedProgramIds by remember { mutableStateOf(setOf<Long>()) }
    var selectedIntervalProgramIds by remember { mutableStateOf(setOf<Long>()) }
    var selectedExerciseIds by remember { mutableStateOf(setOf<Long>()) }

    var showPreviewDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    // Program exercise counts
    var programExerciseCounts by remember { mutableStateOf(mapOf<Long, Int>()) }
    var programLoopCounts by remember { mutableStateOf(mapOf<Long, Int>()) }
    // Interval exercise counts
    var intervalExerciseCounts by remember { mutableStateOf(mapOf<Long, Int>()) }
    // Exercise IDs already included in selected programs/intervals
    var includedExerciseIds by remember { mutableStateOf(setOf<Long>()) }

    // Load exercise counts for programs
    LaunchedEffect(programs) {
        withContext(Dispatchers.IO) {
            val exCounts = mutableMapOf<Long, Int>()
            val loopCounts = mutableMapOf<Long, Int>()
            programs.forEach { program ->
                val programExercises = viewModel.getProgramExercisesSync(program.id)
                exCounts[program.id] = programExercises.size
                val loops = viewModel.getProgramLoopsSync(program.id)
                loopCounts[program.id] = loops.size
            }
            programExerciseCounts = exCounts
            programLoopCounts = loopCounts
        }
    }

    // Load exercise counts for intervals
    LaunchedEffect(intervalPrograms) {
        withContext(Dispatchers.IO) {
            val counts = mutableMapOf<Long, Int>()
            intervalPrograms.forEach { interval ->
                val intervalExercises = viewModel.getIntervalProgramExercisesSync(interval.id)
                counts[interval.id] = intervalExercises.size
            }
            intervalExerciseCounts = counts
        }
    }

    // Compute included exercise IDs from selected programs/intervals
    LaunchedEffect(selectedProgramIds, selectedIntervalProgramIds) {
        withContext(Dispatchers.IO) {
            val ids = mutableSetOf<Long>()
            selectedProgramIds.forEach { programId ->
                val programExercises = viewModel.getProgramExercisesSync(programId)
                programExercises.forEach { pe -> ids.add(pe.exerciseId) }
            }
            selectedIntervalProgramIds.forEach { intervalId ->
                val intervalExercises = viewModel.getIntervalProgramExercisesSync(intervalId)
                intervalExercises.forEach { ie -> ids.add(ie.exerciseId) }
            }
            includedExerciseIds = ids
        }
    }

    val totalSelected = selectedProgramIds.size + selectedIntervalProgramIds.size + selectedExerciseIds.size

    // SAF file save launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                isExporting = true
                try {
                    viewModel.exportCommunityShare(
                        selectedProgramIds = selectedProgramIds,
                        selectedIntervalProgramIds = selectedIntervalProgramIds,
                        selectedExerciseIds = selectedExerciseIds,
                        write = { json -> BackupFileIo.writeUtf8({ context.contentResolver.openOutputStream(uri, "wt") }, json) },
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The export has already shown the error.
                    Log.e("CommunityShareExportScreen", "Share export failed", e)
                } finally {
                    isExporting = false
                    showPreviewDialog = false
                }
            }
        }
    }

    val tabTitles = listOf(
        stringResource(R.string.share_tab_programs),
        stringResource(R.string.share_tab_intervals),
        stringResource(R.string.share_tab_exercises)
    )
    val pagerState = rememberPagerState(pageCount = { tabTitles.size })
    val coroutineScope = rememberCoroutineScope()

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.share_export_screen_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        bottomBar = {
            // The main action as on other screens: one full-width button above the system bar.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                KalButton(
                    label = if (totalSelected > 0) stringResource(R.string.share_export_button_with_count, totalSelected) else stringResource(R.string.share_export_button),
                    onClick = { showPreviewDialog = true },
                    icon = AppIcons.Upload,
                    enabled = totalSelected > 0 && !isExporting,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Row
            BoxWithConstraints {
                val minTabWidth = maxWidth / tabTitles.size
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 0.dp
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                            modifier = Modifier.widthIn(min = minTabWidth),
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (pagerState.currentPage == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> ProgramsExportTab(
                        programs = programs,
                        selectedIds = selectedProgramIds,
                        exerciseCounts = programExerciseCounts,
                        loopCounts = programLoopCounts,
                        onToggle = { id ->
                            selectedProgramIds = if (id in selectedProgramIds)
                                selectedProgramIds - id else selectedProgramIds + id
                        }
                    )
                    1 -> IntervalsExportTab(
                        intervalPrograms = intervalPrograms,
                        selectedIds = selectedIntervalProgramIds,
                        exerciseCounts = intervalExerciseCounts,
                        onToggle = { id ->
                            selectedIntervalProgramIds = if (id in selectedIntervalProgramIds)
                                selectedIntervalProgramIds - id else selectedIntervalProgramIds + id
                        }
                    )
                    2 -> ExercisesExportTab(
                        exercises = exercises,
                        groups = groups,
                        selectedIds = selectedExerciseIds,
                        includedExerciseIds = includedExerciseIds,
                        onToggle = { id ->
                            selectedExerciseIds = if (id in selectedExerciseIds)
                                selectedExerciseIds - id else selectedExerciseIds + id
                        }
                    )
                }
            }
        }
    }

    // Preview Dialog
    if (showPreviewDialog) {
        val selectedPrograms = programs.filter { it.id in selectedProgramIds }
        val selectedIntervals = intervalPrograms.filter { it.id in selectedIntervalProgramIds }
        val autoIncludedExerciseCount = includedExerciseIds.size
        val additionalExerciseCount = selectedExerciseIds.count { it !in includedExerciseIds }
        val totalExerciseCount = autoIncludedExerciseCount + additionalExerciseCount

        // Collect group names from all included exercises
        val allIncludedIds = includedExerciseIds + selectedExerciseIds
        val groupCount = exercises
            .filter { it.id in allIncludedIds }
            .mapNotNull { it.group }
            .distinct()
            .size

        SyncAwareAlertDialog(
            onDismissRequest = { if (!isExporting) showPreviewDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.share_export_preview_title),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedPrograms.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.share_preview_programs, selectedPrograms.size),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        selectedPrograms.forEach { program ->
                            Text(
                                text = "  • ${program.name}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selectedIntervals.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.share_preview_intervals, selectedIntervals.size),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        selectedIntervals.forEach { interval ->
                            Text(
                                text = "  • ${interval.name}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.share_preview_total_exercises, totalExerciseCount).let { total ->
                            if (autoIncludedExerciseCount > 0) stringResource(
                                R.string.share_preview_total_with_auto, total,
                                countText(R.plurals.share_preview_auto_included, autoIncludedExerciseCount)
                            ) else total
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.share_preview_groups, groupCount),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                KalButton(if (isExporting) stringResource(R.string.share_exporting) else stringResource(R.string.share_export_button), {
                        val dateTime = LocalDateTime.now()
                        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
                        val fileName = "share_${dateTime.format(formatter)}.json"
                        exportLauncher.launch(fileName)
                    }, enabled = !isExporting)
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), { showPreviewDialog = false }, enabled = !isExporting)
            }
        )
    }
}
