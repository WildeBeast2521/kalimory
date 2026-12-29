package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareDialog
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import androidx.compose.runtime.CompositionLocalProvider
import io.github.gonbei774.calisthenicsmemory.ui.design.component.segmentShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalRowShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextField
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleLabel
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.FilterChip
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepper
import io.github.gonbei774.calisthenicsmemory.util.TextLimits
import androidx.compose.runtime.mutableIntStateOf
import io.github.gonbei774.calisthenicsmemory.ui.design.component.TopBarAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DiscardDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.MuscleMap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar

// One full-screen add dialog for exercises and groups.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedAddDialog(
    exercise: Exercise?,
    presetGroup: String? = null,
    viewModel: TrainingViewModel,
    onDismiss: () -> Unit
) {
    val groups by viewModel.groups.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val existingGroupNames = remember(groups) { groups.map { it.name }.sorted() }

    // What to create (new items only).
    var creationType by rememberSaveable { mutableStateOf("exercise") }

    var exerciseName by rememberSaveable { mutableStateOf(exercise?.name ?: "") }
    var selectedType by rememberSaveable { mutableStateOf(exercise?.type ?: "Dynamic") }
    var selectedLaterality by rememberSaveable { mutableStateOf(exercise?.laterality ?: "Bilateral") }
    var selectedGroup by rememberSaveable { mutableStateOf(exercise?.group ?: presetGroup) }
    // The stored level (0 = not set) is kept unless the slider is moved: turning the target off used to
    // wipe it, and a stored 0 came back as 1, a value nobody chose.
    val storedLevel = exercise?.sortOrder ?: 0
    // 0 is "not set"; a level nobody chose is never saved.
    var selectedLevel by rememberSaveable { mutableIntStateOf(storedLevel.coerceIn(0, 10)) }
    var levelChanged by rememberSaveable { mutableStateOf(false) }
    var showGroupDropdown by rememberSaveable { mutableStateOf(false) }
    var newGroupName by rememberSaveable { mutableStateOf("") }
    var isCreatingNewGroup by rememberSaveable { mutableStateOf(false) }

    // Favourite, held here so it shows at once.
    var isFavorite by rememberSaveable { mutableStateOf(exercise?.isFavorite ?: false) }

    var hasTarget by rememberSaveable { mutableStateOf(exercise?.targetSets != null && exercise.targetValue != null) }
    var targetSets by rememberSaveable { mutableStateOf(exercise?.targetSets?.toString() ?: "") }
    var targetValue by rememberSaveable { mutableStateOf(exercise?.targetValue?.toString() ?: "") }

    var repDuration by rememberSaveable { mutableStateOf(exercise?.repDuration?.toString() ?: "") }
    var restInterval by rememberSaveable { mutableStateOf(exercise?.restInterval?.toString() ?: "") }

    var description by rememberSaveable { mutableStateOf(exercise?.description ?: "") }

    // The muscles chosen for an own exercise; a catalogue exercise keeps its step's, fixed.
    var primaryMuscles by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<Set<Muscle>>(exercise?.primaryMuscles ?: emptySet()) }
    var secondaryMuscles by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<Set<Muscle>>(exercise?.secondaryMuscles ?: emptySet()) }
    val choosesMuscles = exercise?.catalogId?.let { Catalogue.step(it) } == null

    var distanceTrackingEnabled by rememberSaveable { mutableStateOf(exercise?.distanceTrackingEnabled ?: false) }
    var weightTrackingEnabled by rememberSaveable { mutableStateOf(exercise?.weightTrackingEnabled ?: false) }
    var assistanceTrackingEnabled by rememberSaveable { mutableStateOf(exercise?.assistanceTrackingEnabled ?: false) }
    // The share of body weight a rep lifts: blank until chosen, kept if the type changes, used for reps only.
    var bodyWeightPercent by rememberSaveable { mutableStateOf(exercise?.bodyWeightPercent?.toString() ?: "") }

    var groupName by rememberSaveable { mutableStateOf("") }
    // Add stays enabled; tapping it with something missing marks the fields instead of doing nothing.
    var triedToSave by rememberSaveable { mutableStateOf(false) }

    val isDuplicate = remember(exerciseName, selectedType, exercises, exercise) {
        if (exerciseName.isBlank()) {
            false
        } else {
            exercises.any { ex ->
                ex.id != exercise?.id &&
                        ex.name.equals(exerciseName, ignoreCase = true) &&
                        ex.type == selectedType
            }
        }
    }

    val isGroupDuplicate = remember(groupName, groups) {
        if (groupName.isBlank()) {
            false
        } else {
            groups.any { it.name.equals(groupName, ignoreCase = true) }
        }
    }

    // Stored text is never blocked: a name longer than the limit can still be edited and saved (TextLimits).
    val nameLimit = TextLimits.allowed(TextLimits.EXERCISE_NAME, exercise?.name)
    val descriptionLimit = TextLimits.allowed(TextLimits.DESCRIPTION, exercise?.description)
    val isExerciseNameValid = exerciseName.isNotBlank() && exerciseName.length <= nameLimit && !isDuplicate
    // A new group typed in the exercise form follows the same rules as one made on its own.
    val isNewGroupDuplicate = groups.any { it.name.equals(newGroupName, ignoreCase = true) }
    val isGroupNameValid = groupName.isNotBlank() && groupName.length <= TextLimits.GROUP_NAME && !isGroupDuplicate

    // A target needs both sets and reps (or seconds); half of one used to be saved silently.
    val targetHalfFilled = isTargetHalfFilled(hasTarget, targetSets, targetValue)
    val isFormValid = when {
        creationType == "group" && exercise == null -> isGroupNameValid
        else -> isExerciseNameValid && (!isCreatingNewGroup || (newGroupName.isNotBlank() && !isNewGroupDuplicate)) && !targetHalfFilled
    }

    // The form closes once the write has succeeded, so a failed one loses nothing typed.
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    // Saved sets are read by the type and sides set now, so changing either asks first when there are any.
    var rereadSets by remember { mutableStateOf<Int?>(null) }
    var rereadAccepted by remember { mutableStateOf(false) }
    val write: () -> Unit = {
        saving = true
        scope.launch {
            val newGroup = newGroupName.takeIf { creationType == "exercise" && isCreatingNewGroup && it.isNotBlank() }
            if (newGroup != null && viewModel.createGroup(newGroup).await()) {
                selectedGroup = newGroup
                isCreatingNewGroup = false
            }
            val saved = when {
                newGroup != null && selectedGroup != newGroup -> false
                creationType == "group" && exercise == null && isGroupNameValid -> {
                    viewModel.createGroup(groupName).await()
                }
                exercise != null && isExerciseNameValid -> {
                    val finalTargetSets = if (hasTarget) targetSets.toIntOrNull() else null
                    val finalTargetValue = if (hasTarget) targetValue.toIntOrNull() else null
                    val finalSortOrder = levelToSave(levelChanged, selectedLevel, storedLevel)
                    val finalRepDuration = repDuration.toIntOrNull()
                    val finalRestInterval = restInterval.toIntOrNull()

                    viewModel.updateExercise(
                        exercise.copy(
                            name = exerciseName,
                            type = selectedType,
                            laterality = selectedLaterality,
                            group = selectedGroup,
                            sortOrder = finalSortOrder,
                            targetSets = finalTargetSets,
                            targetValue = finalTargetValue,
                            isFavorite = isFavorite,
                            repDuration = finalRepDuration,
                            restInterval = finalRestInterval,
                            distanceTrackingEnabled = distanceTrackingEnabled,
                            weightTrackingEnabled = weightTrackingEnabled,
                            assistanceTrackingEnabled = assistanceTrackingEnabled,
                            description = description.ifBlank { null },
                            primaryMuscles = if (choosesMuscles) primaryMuscles else exercise.primaryMuscles,
                            secondaryMuscles = if (choosesMuscles) secondaryMuscles else exercise.secondaryMuscles,
                            bodyWeightPercent = bodyWeightPercent.toIntOrNull()?.takeIf { it in 1..100 }
                        )
                    ).await()
                }
                creationType == "exercise" && exercise == null && isExerciseNameValid -> {
                    val finalTargetSets = if (hasTarget) targetSets.toIntOrNull() else null
                    val finalTargetValue = if (hasTarget) targetValue.toIntOrNull() else null
                    val finalSortOrder = levelToSave(levelChanged, selectedLevel, 0)
                    val finalRepDuration = repDuration.toIntOrNull()
                    val finalRestInterval = restInterval.toIntOrNull()

                    viewModel.addExercise(
                        exerciseName,
                        selectedType,
                        selectedGroup,
                        finalSortOrder,
                        selectedLaterality,
                        finalTargetSets,
                        finalTargetValue,
                        isFavorite,
                        finalRestInterval,
                        finalRepDuration,
                        distanceTrackingEnabled,
                        weightTrackingEnabled,
                        assistanceTrackingEnabled,
                        description.ifBlank { null },
                        primaryMuscles,
                        secondaryMuscles,
                        bodyWeightPercent.toIntOrNull()?.takeIf { it in 1..100 }
                    ).await()
                }
                else -> false
            }
            if (saved) onDismiss() else saving = false
        }
    }
    val onSave: () -> Unit = {
        if (exercise != null && !rereadAccepted && (selectedType != exercise.type || selectedLaterality != exercise.laterality)) {
            saving = true
            scope.launch {
                val sets = viewModel.historySetCount(exercise.id)
                if (sets == 0) write() else { saving = false; rereadSets = sets }
            }
        } else {
            write()
        }
    }
    rereadSets?.let { sets ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.exercise_reread_title),
            message = pluralStringResource(R.plurals.exercise_reread_message, sets, sets),
            onConfirm = { rereadSets = null; rereadAccepted = true; write() },
            onDismiss = { rereadSets = null },
            confirmLabel = stringResource(R.string.save),
        )
    }

    // Leaving with changes asks first (docs/ux.md).
    val entered = listOf(
        exerciseName, selectedType, selectedLaterality, selectedGroup, selectedLevel, newGroupName, isFavorite, hasTarget, targetSets,
        targetValue, repDuration, restInterval, description, primaryMuscles, secondaryMuscles, distanceTrackingEnabled,
        weightTrackingEnabled, assistanceTrackingEnabled, bodyWeightPercent, groupName,
    )
    val opened = rememberSaveable { entered.toString() }
    var askDiscard by remember { mutableStateOf(false) }
    val onClose: () -> Unit = { if (entered.toString() != opened) askDiscard = true else onDismiss() }
    if (askDiscard) DiscardDialog(onDiscard = onDismiss, onKeepEditing = { askDiscard = false })

    // Drawn edge to edge like the main window, so the keyboard reaches it as an inset and is applied
    // once, by screenBottomInsets (#280), instead of the window sliding up under it.
    SyncAwareDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogSystemBars()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .screenBottomInsets(),
                topBar = {
                    KalTopBar(title = stringResource(
                            when {
                                exercise != null -> R.string.edit_exercise_title
                                creationType == "group" -> R.string.create_group_title
                                else -> R.string.add_exercise_title
                            }
                        ), onBack = onClose, backIcon = AppIcons.Close, backDescription = stringResource(R.string.cancel)) {
                        // Favourite star, for exercises.
                        if (creationType == "exercise") {
                            IconToggleButton(checked = isFavorite, onCheckedChange = { isFavorite = it }) {
                                Icon(
                                    imageVector = if (isFavorite) AppIcons.FavoriteFilled else AppIcons.Favorite,
                                    contentDescription = stringResource(if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites),
                                )
                            }
                        }
                        TopBarAction(
                            stringResource(
                                when {
                                    exercise != null -> R.string.save_button
                                    creationType == "group" -> R.string.create_button
                                    else -> R.string.add_button
                                }
                            ),
                            enabled = true,
                            onClick = { if (!isFormValid) triedToSave = true else if (!saving) onSave() },
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SegmentGroup {
                    CompositionLocalProvider(LocalRowShape provides segmentShape(1, 3)) {
                    if (exercise == null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.create_type),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                KalConnectedChoice(
                                    options = listOf("exercise", "group"),
                                    selected = creationType,
                                    onSelect = { it?.let { type -> creationType = type } },
                                    label = { stringResource(if (it == "group") R.string.group else R.string.exercise) },
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }

                    if (creationType == "group" && exercise == null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                OutlinedTextField(
                                    value = groupName,
                                    onValueChange = { if (it.length <= TextLimits.GROUP_NAME) groupName = it },
                                    label = { Text(stringResource(R.string.group_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    isError = isGroupDuplicate || (triedToSave && groupName.isBlank()),
                                    supportingText = {
                                        when {
                                            triedToSave && groupName.isBlank() -> Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            isGroupDuplicate -> Text(stringResource(R.string.duplicate_group_name), color = MaterialTheme.colorScheme.error)
                                            else -> Text(stringResource(R.string.character_count, groupName.length, TextLimits.GROUP_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (creationType == "exercise" || exercise != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = exerciseName,
                                    onValueChange = { if (it.length <= nameLimit) exerciseName = it },
                                    label = { Text(stringResource(R.string.exercise_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    isError = isDuplicate || (triedToSave && exerciseName.isBlank()),
                                    supportingText = {
                                        when {
                                            triedToSave && exerciseName.isBlank() -> Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            isDuplicate -> Text(stringResource(R.string.duplicate_exercise_name), color = MaterialTheme.colorScheme.error)
                                            else -> Text(stringResource(R.string.character_count, exerciseName.length, nameLimit), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                )

                                // Where the exercise came from, and which muscles it works, when it was added from the catalogue.
                                exercise?.catalogId?.let { id -> Catalogue.step(id) }?.let { step ->
                                    Column {
                                        Text(
                                            text = stringResource(R.string.editor_from_catalogue, stringResource(step.name)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        val muscleNames = step.primaryMuscles.map { muscleLabel(it) }
                                        Text(
                                            text = muscleNames.joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = stringResource(R.string.type),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    KalConnectedChoice(
                                        options = listOf("Dynamic", "Isometric"),
                                        selected = selectedType,
                                        onSelect = { it?.let { type -> selectedType = type } },
                                        label = { stringResource(if (it == "Isometric") R.string.exercise_type_isometric else R.string.exercise_type_dynamic) },
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = if (selectedType == "Isometric")
                                            stringResource(R.string.exercise_type_isometric_description)
                                        else
                                            stringResource(R.string.exercise_type_dynamic_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = stringResource(R.string.laterality),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    KalConnectedChoice(
                                        options = listOf("Bilateral", "Unilateral"),
                                        selected = selectedLaterality,
                                        onSelect = { it?.let { laterality -> selectedLaterality = laterality } },
                                        label = { stringResource(if (it == "Unilateral") R.string.unilateral_with_parenthesis else R.string.bilateral_with_parenthesis) },
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (selectedLaterality == "Bilateral") R.string.example_bilateral else R.string.example_unilateral
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        if (choosesMuscles) {
                            MusclesCard(
                                primary = primaryMuscles,
                                helping = secondaryMuscles,
                                onToggle = { muscle, works ->
                                    // A muscle is in one list at a time: choosing it in one takes it out of the other.
                                    val (own, other) = if (works) primaryMuscles to secondaryMuscles else secondaryMuscles to primaryMuscles
                                    val newOwn = if (muscle in own) own - muscle else own + muscle
                                    val newOther = other - muscle
                                    if (works) { primaryMuscles = newOwn; secondaryMuscles = newOther } else { secondaryMuscles = newOwn; primaryMuscles = newOther }
                                },
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.group_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )

                                if (isCreatingNewGroup) {
                                    OutlinedTextField(
                                        value = newGroupName,
                                        onValueChange = { if (it.length <= TextLimits.GROUP_NAME) newGroupName = it },
                                        label = { Text(stringResource(R.string.new_group_name)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        isError = isNewGroupDuplicate || (triedToSave && newGroupName.isBlank()),
                                        supportingText = {
                                            if (triedToSave && newGroupName.isBlank()) {
                                                Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            } else if (isNewGroupDuplicate) {
                                                Text(stringResource(R.string.duplicate_group_name), color = MaterialTheme.colorScheme.error)
                                            } else {
                                                Text(stringResource(R.string.character_count, newGroupName.length, TextLimits.GROUP_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                isCreatingNewGroup = false
                                                newGroupName = ""
                                            }) {
                                                Icon(AppIcons.Close, contentDescription = stringResource(R.string.cancel))
                                            }
                                        }
                                    )
                                } else {
                                    ExposedDropdownMenuBox(
                                        expanded = showGroupDropdown,
                                        onExpandedChange = { showGroupDropdown = it }
                                    ) {
                                        val groupTitle = stringResource(R.string.group_optional)
                                        val groupValue = selectedGroup ?: stringResource(R.string.no_group_display)
                                        OutlinedTextField(
                                            value = groupValue,
                                            onValueChange = {},
                                            readOnly = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                                // The title above the field is a separate text: name the dropdown itself and read its value.
                                                .semantics { contentDescription = groupTitle; stateDescription = groupValue },
                                            trailingIcon = { Icon(AppIcons.DropDown, null) }
                                        )

                                        ExposedDropdownMenu(
                                            expanded = showGroupDropdown,
                                            onDismissRequest = { showGroupDropdown = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.no_group_display)) },
                                                onClick = {
                                                    selectedGroup = null
                                                    showGroupDropdown = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.new_group_plus), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary) },
                                                onClick = {
                                                    isCreatingNewGroup = true
                                                    showGroupDropdown = false
                                                }
                                            )
                                            existingGroupNames.forEach { group ->
                                                DropdownMenuItem(
                                                    text = { Text(group) },
                                                    onClick = {
                                                        selectedGroup = group
                                                        showGroupDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Difficulty: its own row, not part of the target, and "not set" until chosen.
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            val notSet = stringResource(R.string.difficulty_not_set)
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.difficulty_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                NumberStepper(
                                    value = if (selectedLevel == 0) "" else selectedLevel.toString(),
                                    onValueChange = { typed ->
                                        selectedLevel = typed.toIntOrNull()?.coerceIn(0, 10) ?: 0
                                        levelChanged = true
                                    },
                                    unit = "",
                                    min = 0,
                                    max = 10,
                                    placeholder = "–",
                                    modifier = Modifier.semantics { if (selectedLevel == 0) stateDescription = notSet },
                                )
                                Text(
                                    text = stringResource(R.string.difficulty_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KalSwitchRow(
                                    label = stringResource(R.string.set_challenge),
                                    supporting = null,
                                    checked = hasTarget,
                                    onCheckedChange = { hasTarget = it },
                                    horizontalPadding = 0.dp,
                                )

                                if (hasTarget) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        LabelledNumberStepper(
                                            label = stringResource(R.string.sets_count),
                                            value = targetSets,
                                            onValueChange = { targetSets = it },
                                            range = 1..20,
                                            unit = "",
                                            modifier = Modifier.weight(1f),
                                        )

                                        LabelledNumberStepper(
                                            label = stringResource(if (selectedType == "Dynamic") R.string.reps_label else R.string.time_label),
                                            value = targetValue,
                                            onValueChange = { targetValue = it },
                                            range = 1..9999,
                                            unit = "",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    if (targetHalfFilled) {
                                        Text(
                                            text = stringResource(R.string.enter_a_number),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    if (selectedLaterality == "Unilateral") {
                                        Text(
                                            text = stringResource(R.string.per_side_parenthesis),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.timer_settings_optional),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.timer_settings_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                // Seconds per rep (rep exercises only).
                                if (selectedType == "Dynamic") {
                                    LabelledNumberStepper(
                                        label = stringResource(R.string.rep_duration_seconds),
                                        value = repDuration,
                                        onValueChange = { repDuration = it },
                                        range = 1..60,
                                        unit = stringResource(R.string.unit_seconds),
                                    )
                                }

                                LabelledNumberStepper(
                                    label = stringResource(R.string.rest_interval_seconds),
                                    value = restInterval,
                                    onValueChange = { restInterval = it },
                                    range = 0..3600,
                                    unit = stringResource(R.string.unit_seconds),
                                    step = 5,
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.tracking_settings_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )

                                KalSwitchRow(
                                    label = stringResource(R.string.track_distance),
                                    supporting = stringResource(R.string.track_distance_description),
                                    checked = distanceTrackingEnabled,
                                    onCheckedChange = { distanceTrackingEnabled = it },
                                    horizontalPadding = 0.dp,
                                )

                                KalSwitchRow(
                                    label = stringResource(R.string.track_weight),
                                    supporting = stringResource(R.string.track_weight_description),
                                    checked = weightTrackingEnabled,
                                    onCheckedChange = { weightTrackingEnabled = it },
                                    horizontalPadding = 0.dp,
                                )

                                KalSwitchRow(
                                    label = stringResource(R.string.track_assistance),
                                    supporting = stringResource(R.string.track_assistance_description),
                                    checked = assistanceTrackingEnabled,
                                    onCheckedChange = { assistanceTrackingEnabled = it },
                                    horizontalPadding = 0.dp,
                                )

                                // Share of body weight: for reps only, and never with a number suggested.
                                if (selectedType == "Dynamic") {
                                    LabelledNumberStepper(
                                        label = stringResource(R.string.body_weight_share),
                                        value = bodyWeightPercent,
                                        onValueChange = { bodyWeightPercent = it },
                                        range = 1..100,
                                        unit = "%",
                                    )
                                    Text(
                                        text = stringResource(R.string.body_weight_share_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = rowShape()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.description_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { if (it.length <= descriptionLimit) description = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 5,
                                    supportingText = {
                                        Text(
                                            stringResource(R.string.character_count, description.length, descriptionLimit),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                            }
                        }
                    }
                    }
                    }

                    // Save is at the bottom too, where a long form ends.
                    KalButton(
                        stringResource(
                            when {
                                exercise != null -> R.string.save_button
                                creationType == "group" -> R.string.create_button
                                else -> R.string.add_button
                            }
                        ),
                        { if (!isFormValid) triedToSave = true else if (!saving) onSave() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/** Renaming a group collects input, so it is a sheet, not a dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupEditDialog(
    oldName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newName by remember { mutableStateOf(oldName) }
    // A group from the catalogue or a shared file may be longer than the limit; it stays renamable.
    val limit = TextLimits.allowed(TextLimits.GROUP_NAME, oldName)

    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.rename_group), scrolls = true) {
        Column(Modifier.keyboardInsets(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            KalTextField(
                value = newName,
                onValueChange = { if (it.length <= limit) newName = it },
                label = stringResource(R.string.group_name),
                supporting = stringResource(R.string.character_count, newName.length, limit),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
                KalOutlinedButton(stringResource(R.string.cancel), onDismiss)
                KalButton(stringResource(R.string.save), { onConfirm(newName) }, enabled = newName.isNotBlank() && newName != oldName)
            }
        }
    }
}

/** An edited exercise keeps its stored level (0 = not set) unless the user moved the slider. */
internal fun levelToSave(changed: Boolean, selected: Int, stored: Int): Int = if (changed) selected else stored

/** A target with only one of its two numbers, which can't be saved. Both empty means no target. */
internal fun isTargetHalfFilled(hasTarget: Boolean, sets: String, value: String): Boolean = hasTarget && sets.isEmpty() != value.isEmpty()

/**
 * The muscles an own exercise works and the ones that help: the same list as the catalogue's filter.
 * The body map counts a set in full for the first and as half for the second.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusclesCard(primary: Set<Muscle>, helping: Set<Muscle>, onToggle: (muscle: Muscle, works: Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = rowShape()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.exercise_muscles),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.exercise_muscles_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // The figure shows what is chosen; each list shows only its own until "Add" opens them all.
            if (primary.isNotEmpty() || helping.isNotEmpty()) {
                MuscleMap(primary, helping, Modifier.fillMaxWidth(0.6f).align(Alignment.CenterHorizontally))
            }
            listOf(true to primary, false to helping).forEach { (works, chosen) ->
                var all by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                Text(
                    text = stringResource(if (works) R.string.catalogue_works else R.string.catalogue_also),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Muscle.entries.filter { all || it in chosen }.forEach { muscle ->
                        FilterChip(selected = muscle in chosen, onClick = { onToggle(muscle, works) }, label = { Text(muscleLabel(muscle)) })
                    }
                }
                if (!all) KalTextButton(stringResource(R.string.add), { all = true })
            }
        }
    }
}
