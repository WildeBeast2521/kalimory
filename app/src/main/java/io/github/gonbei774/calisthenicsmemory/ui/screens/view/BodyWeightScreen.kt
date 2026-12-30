package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.PastDates
import io.github.gonbei774.calisthenicsmemory.ui.theme.enterStagger
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StepperPill
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSnackbarHost
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Chart
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartInk
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartLine
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartMark
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartPath
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartPoint
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

/** A weight in grams as a person reads it, without trailing zeros: 62850 is "62.85", 65000 is "65". */

/** The body weight list: newest first, to add, change or delete an entry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyWeightScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit) {
    val weights by viewModel.bodyWeights.collectAsState()
    val lastImportCount by viewModel.lastImportCount.collectAsState()
    BodyWeightContent(
        weights = weights,
        today = rememberToday(),
        onSave = { date, grams, replacing -> viewModel.saveBodyWeight(date, grams, replacing) },
        onDelete = { viewModel.deleteBodyWeight(it.id) },
        onRestore = { viewModel.restoreBodyWeight(it) },
        onNavigateBack = onNavigateBack,
        footer = {
            // The entries the latest import added can be taken back as a whole; typed and edited ones never are.
            if (lastImportCount > 0) {
                KalOutlinedButton(stringResource(R.string.body_weight_import_undo, lastImportCount), { viewModel.undoBodyWeightImport() }, modifier = Modifier.fillMaxWidth())
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BodyWeightContent(
    weights: List<BodyWeight>,
    /** The day a new entry starts on. */
    today: LocalDate,
    onSave: (LocalDate, Int, BodyWeight?) -> Unit,
    onDelete: (BodyWeight) -> Unit,
    onRestore: (BodyWeight) -> Unit,
    onNavigateBack: () -> Unit,
    /** Shown under the list, for example while an import can be undone. */
    footer: @Composable () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    // The entry being edited by id, or -1 for a new one; null while no dialog is open.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    // A swipe can report twice; a second report must not delete again or replace the snackbar that offers Undo.
    val justDeleted = remember { mutableSetOf<Long>() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedText = stringResource(R.string.body_weight_deleted)
    val undoText = stringResource(R.string.undo)
    val shown = weights
    val delete: (BodyWeight) -> Unit = delete@{ entry ->
        if (!justDeleted.add(entry.id)) return@delete
        // Gone from the database at once: waiting for the snackbar to end lost the delete when the screen was left meanwhile.
        onDelete(entry)
        scope.launch {
            if (snackbar.showUndo(deletedText, undoText)) onRestore(entry)
            justDeleted.remove(entry.id)
        }
    }
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.body_weight_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        snackbarHost = { KalSnackbarHost(snackbar) },
        // While empty, the empty state carries the one Add button.
        floatingActionButton = { if (shown.isNotEmpty()) AppFab(onClick = { editingId = -1L }, contentDescription = stringResource(R.string.body_weight_add)) },
    ) { padding ->
        if (shown.isEmpty()) {
            Box(Modifier.padding(padding)) {
                KalEmptyState(
                    title = stringResource(R.string.empty_weight_title),
                    body = stringResource(R.string.body_weight_empty),
                    actionLabel = stringResource(R.string.body_weight_add),
                    onAction = { editingId = -1L },
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.m, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                if (shown.size >= 2) item { BodyWeightChart(shown) }
                items(shown.asReversed(), key = { it.id }) { entry ->
                    Column(Modifier.animateItem().enterStagger()) {
                        BodyWeightRow(entry, formatDate(LocalDate.parse(entry.date), locale), onEdit = { editingId = entry.id }, onDelete = { delete(entry) })
                    }
                }
                item { footer() }
            }
        }
    }

    editingId?.let { id ->
        val editing = weights.firstOrNull { it.id == id }
        BodyWeightDialog(
            editing = editing,
            weights = weights,
            today = today,
            onDismiss = { editingId = null },
            onDelete = { delete(it); editingId = null },
            onSave = { date, grams -> onSave(date, grams, editing); editingId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyWeightRow(entry: BodyWeight, date: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            false // the row leaves the list itself, with Undo
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
    ) {
        Card(
            Modifier.fillMaxWidth().clickable(onClick = onEdit),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
        ) {
            Row(Modifier.fillMaxWidth().padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
                Text(date, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("${kgText(entry.weightG)} ${stringResource(R.string.unit_kg)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** Date and weight of one entry. A date that already has an entry is said so: saving then changes that entry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BodyWeightDialog(editing: BodyWeight?, weights: List<BodyWeight>, today: LocalDate, onDismiss: () -> Unit, onDelete: (BodyWeight) -> Unit, onSave: (LocalDate, Int) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    var date by rememberSaveable { mutableStateOf(editing?.date ?: today.toString()) }
    var text by rememberSaveable { mutableStateOf(editing?.weightG?.let { kgText(it) } ?: "") }
    var picking by remember { mutableStateOf(false) }
    val grams = kgStringToG(text)?.takeIf { it in 1_000..500_000 }
    val taken = weights.any { it.date == date && it.id != editing?.id }

    // A form collects input, so it is a sheet (docs/ux.md); the date picker stays a dialog.
    KalSheet(
        onDismiss = onDismiss,
        title = stringResource(if (editing == null) R.string.body_weight_add else R.string.body_weight_edit),
    ) {
        // Scrolls: with Delete, Save is below the edge of a small screen.
        Column(Modifier.keyboardInsets().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Text(stringResource(R.string.body_weight_date_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            KalOutlinedButton(formatDate(LocalDate.parse(date), locale), { picking = true }, modifier = Modifier.fillMaxWidth())
            // A field with steps of 0.1 kg either side; an empty one starts from the latest entry (docs/ux.md).
            val stepFrom = grams ?: weights.maxByOrNull { it.date }?.weightG ?: 70_000
            fun step(delta: Int): Boolean {
                text = kgText((stepFrom + delta).coerceIn(1_000, 500_000))
                return true
            }
            val fieldLabel = stringResource(R.string.body_weight_kg_label)
            val isError = text.isNotBlank() && grams == null
            val rangeText = stringResource(R.string.body_weight_range)
            val accent = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            StepperPill(
                minHeight = KalSpace.barHeight,
                minus = { NumberStepButton(false, stringResource(R.string.body_weight_step_down), size = 48.dp, onStep = { step(-100) }) },
                plus = { NumberStepButton(true, stringResource(R.string.body_weight_step_up), size = 48.dp, onStep = { step(100) }) },
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.replace(',', '.') },
                    modifier = Modifier.weight(1f).semantics { if (isError) error(rangeText) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(color = accent, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    // The label is part of the field, so it names it to a screen reader.
                    decorationBox = { field ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(fieldLabel, style = MaterialTheme.typography.labelMedium, color = if (isError) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(contentAlignment = Alignment.Center) {
                                // A faint zero shows that the empty space is where the number goes.
                                if (text.isEmpty()) Text(kgText(0), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics {})
                                field()
                            }
                        }
                    },
                )
            }
            if (isError) Text(rangeText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            if (taken) Text(stringResource(R.string.body_weight_date_exists), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // The same delete as swiping the row, for a keyboard, a switch or TalkBack.
            if (editing != null) KalDestructiveButton(stringResource(R.string.delete), { onDelete(editing) }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Delete)
            Row(Modifier.fillMaxWidth().padding(bottom = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
                KalOutlinedButton(stringResource(R.string.cancel), onDismiss)
                KalButton(stringResource(R.string.save), { grams?.let { onSave(LocalDate.parse(date), it) } }, enabled = grams != null)
            }
        }
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(date).toEpochDay() * 86_400_000, selectableDates = PastDates(today))
        BlockFolderSyncWhile()
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    state.selectedDateMillis?.let { date = LocalDate.ofEpochDay(it / 86_400_000).toString() }
                    picking = false
                })
            },
            dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), { picking = false }) },
        ) { DatePicker(state = state) }
    }
}

private val CHART_HEIGHT = 160.dp

/** Where each of the sorted [dates] sits from 0 to 1, by time; evenly spaced when one of them cannot be read. */
internal fun datePositions(dates: List<String>): List<Float> {
    val days = dates.mapNotNull { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }
        .takeIf { it.size == dates.size } ?: dates.indices.map { it.toLong() }
    val span = (days.max() - days.min()).coerceAtLeast(1)
    return days.map { (it - days.min()).toFloat() / span }
}

/**
 * Body weight over time (docs/ux.md): the entries as points with a line, and a dashed
 * 7-entry moving average under the noise. The key number is text above it, the summary is for TalkBack.
 */
@Composable
private fun BodyWeightChart(entries: List<BodyWeight>) {
    val cs = MaterialTheme.colorScheme
    val unit = stringResource(R.string.unit_kg)
    val first = kgText(entries.first().weightG)
    val last = kgText(entries.last().weightG)
    val summary = stringResource(R.string.body_weight_chart_summary, first, last, unit)
    val average = remember(entries) {
        entries.indices.map { i -> entries.subList((i - 6).coerceAtLeast(0), i + 1).map { it.weightG }.average().toFloat() }
    }
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary }, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(R.string.body_weight_chart_latest, last, unit), style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        val values = entries.map { it.weightG }
        val low = values.min()
        val span = (values.max() - low).coerceAtLeast(1000).toFloat()
        val at = remember(entries) { datePositions(entries.map { it.date }) }
        fun points(of: List<Float>, mark: ChartMark, label: (Int) -> String?) =
            of.mapIndexed { i, grams -> ChartPoint(at[i], (grams - low) / span, label(i), mark) }
        val dates = entries.map { runCatching { axisDate(LocalDate.parse(it.date)) }.getOrDefault(it.date) }
        Chart(
            Modifier.fillMaxWidth().height(CHART_HEIGHT),
            lines = listOf(
                ChartLine(points(average, ChartMark.None) { null }, cs.outline, ChartPath.Straight, ChartInk.Dashed),
                ChartLine(points(values.map { it.toFloat() }, ChartMark.Dot) { kgText(values[it]) + " " + unit + " · " + dates[it] }, cs.primary, ChartPath.Straight),
            ),
            xLabels = listOf(ChartLabel(0f, dates.first()), ChartLabel(1f, dates.last())),
            // The scale starts at the lightest entry, so its ends are written out.
            yLabels = listOf(low, values.max()).distinct().map { ChartLabel((it - low) / span, kgText(it) + " " + unit) },
        )
    }
}
