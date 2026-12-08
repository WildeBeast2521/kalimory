package io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue

import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.data.catalogue.EquipmentFit
import androidx.compose.foundation.relocation.bringIntoViewRequester
import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsCard
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.label
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.contentDescription
import io.github.gonbei774.calisthenicsmemory.data.progression.Climb
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.data.catalogue.recommendedRestSeconds
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.suggestionWhy
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueChain
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueSearch
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.progression.StepJourney
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.MuscleMap
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * The built-in catalogue (ADR 0006): every chain, from where to begin to where it leads. Searching finds
 * a step by name, chain, muscle or equipment (#258) and opens the same sheet as its chain does.
 */
@Composable
fun CatalogueScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit, onOpenChain: (String) -> Unit) {
    val exercises by viewModel.exercises.collectAsState()
    val linked = remember(exercises) { exercises.mapNotNull { it.catalogId }.toSet() }
    var query by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf<CatalogueSearch.Entry?>(null) }
    val entries = searchEntries()
    var families by remember { mutableStateOf(emptySet<MovementFamily>()) }
    var muscles by remember { mutableStateOf(emptySet<Muscle>()) }
    val filtering = families.isNotEmpty() || muscles.isNotEmpty()
    // A query ranks the steps; the chips narrow them. Either one alone shows steps, not the chain list.
    val owned by viewModel.ownedEquipment.collectAsState()
    var choosing by remember { mutableStateOf(false) }
    // The profile only narrows what is offered here; with nothing chosen, every step shows.
    val profile = owned
    val matching = remember(entries, query, families, muscles) {
        val base = if (query.isBlank()) entries else CatalogueSearch.search(entries, query)
        CatalogueSearch.filter(base, muscles, families)
    }
    val results = remember(matching, profile) { matching.filter { EquipmentFit.fits(it.step, profile) } }
    val hidden = matching.size - results.size
    // The chain list follows the profile too: a chain with no step you can do is left out.
    val chains = remember(profile) { Catalogue.chains.filter { chain -> chain.steps.any { !it.retired && EquipmentFit.fits(it, profile) } } }
    val shown = if (query.isBlank() && !filtering) entries.count { EquipmentFit.fits(it.step, profile) } else results.size
    CatalogueScaffold(stringResource(R.string.library_catalogue), onNavigateBack) {
        item {
            CalmSearchField(query = query, onQueryChange = { query = it }, placeholder = stringResource(R.string.search_exercise))
        }
        item { EquipmentProfileRow(owned) { choosing = true } }
        item {
            FilterChips(
                families = families,
                muscles = muscles,
                onFamily = { families = if (it in families) families - it else families + it },
                onMuscle = { muscles = if (it in muscles) muscles - it else muscles + it },
            )
        }
        item {
            Text(
                if (shown == entries.size) stringResource(R.string.catalogue_count_all, entries.size)
                else pluralStringResource(R.plurals.catalogue_count_of, entries.size, shown, entries.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (query.isBlank() && !filtering) {
            item {
                RowGroup {
                    chains.forEach { chain ->
                        ChainRow(chain, inLibrary = chain.steps.count { it.id in linked }) { onOpenChain(chain.id) }
                    }
                }
            }
        } else {
            item { CatalogueSearchResults(results, linked) { open = it } }
            if (hidden > 0) item {
                Text(
                    pluralStringResource(R.plurals.equipment_hidden_steps, hidden, hidden),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (choosing) EquipmentSheet(owned, viewModel::setOwnedEquipment) { choosing = false }

    open?.let { entry ->
        StepSheet(viewModel, entry.step, entry.number, entry.chainName, inLibrary = entry.step.id in linked) { open = null }
    }
}

/** What the user owns, in one line; it opens the chooser. */
@Composable
private fun EquipmentProfileRow(owned: Set<Equipment>?, onClick: () -> Unit) {
    val labels = Equipment.entries.associateWith { equipmentLabel(it) }
    val summary = when {
        owned == null -> stringResource(R.string.equipment_profile_not_set)
        owned.isEmpty() -> stringResource(R.string.catalogue_no_equipment)
        else -> Equipment.entries.filter { it in owned }.joinToString(", ") { labels.getValue(it) }
    }
    RowGroup {
        ListRow(
            title = stringResource(R.string.equipment_profile_title),
            supporting = summary,
            leading = { Icon(AppIcons.Exercise, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            onClick = onClick,
        )
    }
}

/** Choose the equipment the user has, or bodyweight only. Nothing is locked: clearing every choice shows every step again. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EquipmentSheet(
    owned: Set<Equipment>?,
    onOwned: (Set<Equipment>?) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        title = stringResource(R.string.equipment_profile_title),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s)) {
            Text(
                stringResource(R.string.equipment_profile_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.s),
            )
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(vertical = Spacing.s)) {
                    Equipment.entries.forEach { item ->
                        SettingSwitchRow(
                            title = equipmentLabel(item),
                            checked = owned?.contains(item) == true,
                            // Switching the last item off forgets the choice: nothing chosen shows every step.
                            onCheckedChange = { on -> onOwned((owned ?: emptySet()).let { if (on) it + item else it - item }.ifEmpty { null }) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.l))
            // Bodyweight only is its own choice, on its own card, not one more piece of equipment.
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(vertical = Spacing.s)) {
                    SettingSwitchRow(
                        title = stringResource(R.string.equipment_profile_bodyweight),
                        description = stringResource(R.string.equipment_profile_bodyweight_description),
                        checked = owned?.isEmpty() == true,
                        onCheckedChange = { on -> onOwned(if (on) emptySet() else null) },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

/** Two scrolling rows of chips: the movement and then the main muscle. Chosen chips narrow the steps. */
@Composable
private fun FilterChips(
    families: Set<MovementFamily>,
    muscles: Set<Muscle>,
    onFamily: (MovementFamily) -> Unit,
    onMuscle: (Muscle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            MovementFamily.entries.forEach { family ->
                FilterChip(selected = family in families, onClick = { onFamily(family) }, label = { Text(stringResource(family.label())) })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Muscle.entries.forEach { muscle ->
                FilterChip(selected = muscle in muscles, onClick = { onMuscle(muscle) }, label = { Text(muscleLabel(muscle)) })
            }
        }
    }
}

/** Every step still offered, with the text it is shown by in the app's language. */
@Composable
internal fun searchEntries(): List<CatalogueSearch.Entry> {
    val muscles = Muscle.entries.associateWith { muscleLabel(it) }
    val equipment = Equipment.entries.associateWith { equipmentLabel(it) }
    val chainNames = Catalogue.chains.map { stringResource(it.name) }
    val stepNames = Catalogue.chains.map { chain -> chain.steps.map { stringResource(it.name) } }
    return remember(muscles, equipment, chainNames, stepNames) {
        Catalogue.chains.flatMapIndexed { c, chain ->
            chain.steps.mapIndexedNotNull { s, step ->
                if (step.retired) return@mapIndexedNotNull null
                CatalogueSearch.Entry(
                    step = step,
                    chain = chain,
                    number = s + 1,
                    name = stepNames[c][s],
                    chainName = chainNames[c],
                    muscles = (step.primaryMuscles + step.secondaryMuscles).map { muscles.getValue(it) },
                    equipment = step.equipment.map { equipment.getValue(it) },
                )
            }
        }
    }
}

/** Search results: each step with its chain and place in it, so similar names can be told apart. */
@Composable
internal fun CatalogueSearchResults(results: List<CatalogueSearch.Entry>, linked: Set<String>, onOpen: (CatalogueSearch.Entry) -> Unit) {
    if (results.isEmpty()) {
        Text(
            stringResource(R.string.no_results),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.l),
        )
        return
    }
    RowGroup {
        results.forEach { entry ->
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onOpen(entry) }.padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LevelBadge(entry.number)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text(entry.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (entry.chain.progression) entry.chainName + " · " + stringResource(R.string.progressions_step_of, entry.number, entry.chain.steps.size) else entry.chainName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entry.step.id in linked) {
                    Icon(AppIcons.Check, contentDescription = stringResource(R.string.catalogue_in_library), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** One chain's steps, easiest first; a step opens its details and can be added to the library. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogueChainScreen(viewModel: TrainingViewModel, chainId: String, onNavigateBack: () -> Unit) {
    val chain = Catalogue.chain(chainId) ?: return
    val exercises by viewModel.exercises.collectAsState()
    val linked = remember(exercises) { exercises.mapNotNull { it.catalogId }.toSet() }
    var open by remember { mutableStateOf<CatalogueStep?>(null) }
    val chainName = stringResource(chain.name)

    val unfollowed by viewModel.unfollowedChains.collectAsState()
    val history by viewModel.history.collectAsState()
    val journeyList = remember(exercises, history) { Progressions.journey(chain, exercises, history) }
    val journey = remember(journeyList) { journeyList.associateBy { it.step.id } }
    val showSuggestions by viewModel.showSuggestions.collectAsState()
    val ownedEquipment by viewModel.ownedEquipment.collectAsState()
    val suggestion = remember(exercises, history, unfollowed, ownedEquipment, showSuggestions) {
        if (showSuggestions && chain.progression) {
            Suggestions.all(exercises, history, unfollowed, ownedEquipment).firstOrNull { it.chain.id == chain.id }
        } else {
            null
        }
    }
    val today = rememberToday()
    val climb = remember(journeyList, today) { Climb.of(chain, journeyList, today) }
    CatalogueScaffold(chainName, onNavigateBack) {
        // Following only matters once a step is in the library (ADR 0007, decision 4).
        if (chain.progression && chain.steps.any { it.id in linked }) {
            item { FollowRow(followed = chain.id !in unfollowed) { viewModel.setChainFollowed(chain.id, it) } }
        }
        // The climb so far (#161), once a step has been trained.
        if (chain.progression) climb?.let { item { ClimbChart(it) } }
        // Where you are on the chain: the hardest step you have trained. Steps behind you are spruce, this one
        // is brass, the rest are still ahead. Every step can be started; none of them is a gate.
        val here = if (chain.progression) chain.steps.indexOfLast { it.id in journey } else -1
        if (here >= 0) {
            item {
                Rungs(
                    rungStates(chain.steps.size, done = here, now = true),
                    description = stringResource(R.string.progressions_step_of, here + 1, chain.steps.size),
                )
            }
        }
        item {
            RowGroup {
                // Numbered by place in the chain, as Progressions counts "Step 3 of 11"; equal difficulty
                // would repeat a number.
                chain.steps.forEachIndexed { index, step -> StepRow(index + 1, step, step.id in linked, journey[step.id], here = index == here, suggestion = suggestion?.takeIf { it.step.id == step.id }) { open = step } }
            }
        }
    }

    open?.let { step ->
        StepSheet(viewModel, step, chain.steps.indexOf(step) + 1, chainName, inLibrary = step.id in linked) { open = null }
    }
}

/** A step's details in a sheet, where it can be added to the library: the same from its chain or a search. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepSheet(viewModel: TrainingViewModel, step: CatalogueStep, number: Int, chainName: String, inLibrary: Boolean, onDismiss: () -> Unit) {
    val name = stringResource(step.name)
    val description = stringResource(step.description)
    AppSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        StepDetails(step, number = number, inLibrary = inLibrary) {
            viewModel.addFromCatalogue(step, name, description, chainName)
            onDismiss()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogueScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    // The app's header, as on every other screen: a large title that settles into the bar on scroll.
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(topBarScroll.nestedScrollConnection)) {
        CalmTopBar(
            title = title,
            onBack = onNavigateBack,
            scrollBehavior = topBarScroll,
        )
        LazyColumn(
            Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
            content = content,
        )
    }
}

@Composable
private fun ChainRow(chain: CatalogueChain, inLibrary: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(chain.name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // Where the chain begins and where it leads; a group says how many exercises it holds.
            Text(
                if (chain.progression) stringResource(chain.steps.first().name) + " → " + stringResource(chain.steps.last().name)
                else pluralStringResource(R.plurals.exercise_count, chain.steps.size, chain.steps.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (inLibrary > 0) {
                Text(
                    stringResource(R.string.catalogue_in_library_count, inLibrary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Icon(AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FollowRow(followed: Boolean, onChange: (Boolean) -> Unit) {
    SettingsCard {
        SettingSwitchRow(
            title = stringResource(R.string.catalogue_follow),
            description = stringResource(R.string.catalogue_follow_description),
            checked = followed,
            onCheckedChange = onChange,
        )
    }
}

@Composable
private fun LevelBadge(level: Int) {
    val step = stringResource(R.string.catalogue_step_number, level)
    Box(
        Modifier.semantics { contentDescription = step }.size(40.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text("$level", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun StepRow(number: Int, step: CatalogueStep, inLibrary: Boolean, journey: StepJourney?, here: Boolean = false, suggestion: Suggestion? = null, onClick: () -> Unit) {
    // On a long ladder the page opens at the step you are on.
    val requester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    if (here) androidx.compose.runtime.LaunchedEffect(Unit) { requester.bringIntoView() }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .then(if (here) Modifier.bringIntoViewRequester(requester) else Modifier)
            .then(if (here) Modifier.background(MaterialTheme.colorScheme.tertiaryContainer) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LevelBadge(number)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            if (here) {
                Text(stringResource(R.string.catalogue_you_are_here), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Text(stringResource(step.name), style = MaterialTheme.typography.titleMedium, color = if (here) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface)
            Text(
                standardText(step.working, step.kind) + " → " + standardText(step.moveOn, step.kind),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Why this step has the target it has (ADR 0005, decision 5).
            if (suggestion != null) {
                val note = if (here) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                Text(stringResource(R.string.catalogue_aim_for, standardText(suggestion.target, step.kind)), style = MaterialTheme.typography.bodyMedium, color = note)
                Text(suggestionWhy(suggestion), style = MaterialTheme.typography.bodyMedium, color = note)
            }
            // The user's own climb, from stored dates only (phase 6 trends). Spruce once met (ADR 0004).
            if (journey != null) {
                val locale = LocalConfiguration.current.locales[0]
                val started = formatStoredDate(journey.firstOn, locale)
                Text(
                    journey.metOn?.let { stringResource(R.string.catalogue_journey_met, started, formatStoredDate(it, locale)) }
                        ?: stringResource(R.string.catalogue_journey_started, started),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (journey.metOn != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        if (inLibrary) {
            Icon(AppIcons.Check, contentDescription = stringResource(R.string.catalogue_in_library), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun StepDetails(step: CatalogueStep, number: Int, inLibrary: Boolean, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.xl).padding(bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelBadge(number)
            Spacer(Modifier.width(Spacing.l))
            Text(
                stringResource(step.name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        }
        Text(stringResource(step.description), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)

        Section(stringResource(R.string.catalogue_how_to)) {
            stringResource(step.cues).split("\n").forEachIndexed { index, cue ->
                Row {
                    Text("${index + 1}.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(28.dp))
                    Text(cue, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Decorative: the muscles are listed as text right below it.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MuscleMap(step.primaryMuscles, step.secondaryMuscles, Modifier.fillMaxWidth(0.75f))
        }
        Section(stringResource(R.string.catalogue_works)) { Muscles(step.primaryMuscles, strong = true) }
        if (step.secondaryMuscles.isNotEmpty()) {
            Section(stringResource(R.string.catalogue_also)) { Muscles(step.secondaryMuscles, strong = false) }
        }

        Section(stringResource(R.string.catalogue_needs)) {
            Text(
                if (step.equipment.isEmpty()) stringResource(R.string.catalogue_no_equipment)
                else step.equipment.map { equipmentLabel(it) }.joinToString(", "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Skills name the steps they build on (ADR 0005, decision 2): a hint, never a lock.
        val buildsOn = step.prerequisites.mapNotNull { Catalogue.step(it) }
        if (buildsOn.isNotEmpty()) {
            Section(stringResource(R.string.catalogue_builds_on)) {
                Text(
                    buildsOn.map { stringResource(it.name) }.joinToString(", "),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column {
            Text(stringResource(R.string.catalogue_start_at, standardText(step.working, step.kind)), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.catalogue_move_on_at, standardText(step.moveOn, step.kind)), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.catalogue_rest, step.recommendedRestSeconds()), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (inLibrary) {
            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(AppIcons.Check, contentDescription = null)
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.catalogue_in_library))
            }
        } else {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(AppIcons.Add, contentDescription = null)
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.catalogue_add), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.semantics { heading() })
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Muscles(muscles: Set<Muscle>, strong: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        muscles.forEach { Chip(muscleLabel(it), strong) }
    }
}

/** The muscles doing the work in red, as the muscle map will show them (ADR 0008); helpers quieter. */
@Composable
private fun Chip(label: String, strong: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (strong) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (strong) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs))
    }
}

@Composable
internal fun standardText(standard: Standard, kind: ExerciseKind): String =
    stringResource(if (kind == ExerciseKind.ISOMETRIC) R.string.standard_seconds else R.string.standard_reps, standard.sets, standard.value)

@Composable
internal fun equipmentLabel(equipment: Equipment): String = stringResource(
    when (equipment) {
        Equipment.PULL_UP_BAR -> R.string.equipment_pull_up_bar
        Equipment.PARALLEL_BARS -> R.string.equipment_parallel_bars
        Equipment.BENCH -> R.string.equipment_bench
        Equipment.WALL -> R.string.equipment_wall
        Equipment.LOW_BAR -> R.string.equipment_low_bar
        Equipment.RESISTANCE_BAND -> R.string.equipment_resistance_band
        Equipment.SLIDER -> R.string.equipment_slider
        Equipment.ANCHOR -> R.string.equipment_anchor
        Equipment.POLE -> R.string.equipment_pole
        Equipment.DOOR_ANCHOR -> R.string.equipment_door_anchor
        Equipment.RINGS -> R.string.equipment_rings
    }
)
