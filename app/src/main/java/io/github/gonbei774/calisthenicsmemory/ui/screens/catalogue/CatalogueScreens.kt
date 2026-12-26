package io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.LaunchedEffect
import io.github.gonbei774.calisthenicsmemory.ui.theme.enterStagger
import io.github.gonbei774.calisthenicsmemory.ui.components.common.fadingHorizontalScroll
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalPaneSelection
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.data.catalogue.EquipmentFit
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.label
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.data.review.family
import androidx.compose.ui.semantics.contentDescription
import io.github.gonbei774.calisthenicsmemory.data.progression.Climb
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.data.catalogue.recommendedRestSeconds
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalSegmentColor
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.suggestionWhy
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueChain
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueSearch
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.MuscleMap
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalChip
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLadder
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalReadyChip
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepline
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LadderRung
import io.github.gonbei774.calisthenicsmemory.ui.design.component.RungState

/**
 * The built-in catalogue: every chain, from where to begin to where it leads. Searching finds
 * a step by name, chain, muscle or equipment (#258) and opens the same sheet as its chain does.
 */
@Composable
fun CatalogueScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit, onOpenChain: (String) -> Unit) {
    val exercises by viewModel.exercises.collectAsState()
    val linked = remember(exercises) { exercises.mapNotNull { it.catalogId }.toSet() }
    var query by rememberSaveable { mutableStateOf("") }
    val entries = searchEntries()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = entries.firstOrNull { it.step.id == openId }
    var families by rememberSaveable { mutableStateOf(emptySet<MovementFamily>()) }
    var muscles by rememberSaveable { mutableStateOf(emptySet<Muscle>()) }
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
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    chains.forEach { chain ->
                        ChainRow(chain, inLibrary = chain.steps.count { it.id in linked }) { onOpenChain(chain.id) }
                    }
                }
            }
        } else {
            item { CatalogueSearchResults(results, linked, onClear = { query = ""; families = emptySet(); muscles = emptySet() }) { openId = it.step.id } }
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
        StepSheet(viewModel, entry.step, entry.number, entry.chainName, inLibrary = entry.step.id in linked) { openId = null }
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
    KalListGroup(1) { _, shapes ->
        KalListRow(
            stringResource(R.string.equipment_profile_title), shapes, onClick,
            supporting = summary,
            leading = { Icon(AppIcons.Exercise, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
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
    KalSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.equipment_profile_title),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = Spacing.s)) {
            Text(
                stringResource(R.string.equipment_profile_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.s),
            )
            CompositionLocalProvider(LocalSegmentColor provides MaterialTheme.colorScheme.surfaceContainerHigh) {
                SegmentGroup {
                    Equipment.entries.forEach { item ->
                        SettingSwitchRow(
                            title = equipmentLabel(item),
                            checked = owned?.contains(item) == true,
                            // Switching the last item off forgets the choice: nothing chosen shows every step.
                            onCheckedChange = { on -> onOwned((owned ?: emptySet()).let { if (on) it + item else it - item }.ifEmpty { null }) },
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.l))
                // Bodyweight only is its own choice, on its own, not one more piece of equipment.
                SegmentGroup {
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
        Row(Modifier.fadingHorizontalScroll(rememberScrollState(), MaterialTheme.colorScheme.background), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            MovementFamily.entries.forEach { family ->
                KalChip(stringResource(family.label()), family in families, { onFamily(family) })
            }
        }
        Row(Modifier.fadingHorizontalScroll(rememberScrollState(), MaterialTheme.colorScheme.background), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            // In the order of their names as shown, whatever the language.
            val collator = java.text.Collator.getInstance(LocalConfiguration.current.locales[0])
            Muscle.entries.map { it to muscleLabel(it) }.sortedWith { a, b -> collator.compare(a.second, b.second) }.forEach { (muscle, label) ->
                KalChip(label, muscle in muscles, { onMuscle(muscle) })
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
internal fun CatalogueSearchResults(results: List<CatalogueSearch.Entry>, linked: Set<String>, onClear: (() -> Unit)? = null, onOpen: (CatalogueSearch.Entry) -> Unit) {
    if (results.isEmpty()) {
        Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                stringResource(R.string.no_results),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            onClear?.let { KalTonalButton(stringResource(R.string.catalogue_clear_filters), it) }
        }
        return
    }
    KalListGroup(count = results.size) { i, shapes ->
        val entry = results[i]
        KalListRow(
            headline = entry.name,
            supporting = if (entry.chain.progression) entry.chainName + " · " + stringResource(R.string.progressions_step_of, entry.number, entry.chain.steps.size) else entry.chainName,
            shapes = shapes,
            onClick = { onOpen(entry) },
            leading = { LevelBadge(entry.number) },
            trailing = {
                if (entry.step.id in linked) Icon(AppIcons.Check, contentDescription = stringResource(R.string.catalogue_in_library), tint = MaterialTheme.colorScheme.primary)
            },
        )
    }
}

/** One chain's steps, easiest first; a step opens its details and can be added to the library. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogueChainScreen(viewModel: TrainingViewModel, chainId: String, onNavigateBack: () -> Unit) {
    val chain = Catalogue.chain(chainId)
    // Kept by an older version and gone since: nothing to show, so go back.
    if (chain == null) {
        LaunchedEffect(Unit) { onNavigateBack() }
        return
    }
    val exercises by viewModel.exercises.collectAsState()
    val linked = remember(exercises) { exercises.mapNotNull { it.catalogId }.toSet() }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = chain.steps.firstOrNull { it.id == openId }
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
    val title = if (chain.progression) stringResource(R.string.chain_title, chainName) else chainName
    CatalogueScaffold(title, onNavigateBack) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                KalPatternGlyph(chain.pattern.family().glyph(), chain.pattern.family().icon(), size = 56.dp)
                Text(stringResource(chain.pattern.family().label()), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Following only matters once a step is in the library.
        if (chain.progression && chain.steps.any { it.id in linked }) {
            item { FollowRow(followed = chain.id !in unfollowed) { viewModel.setChainFollowed(chain.id, it) } }
        }
        // The climb so far (#161), once a step has been trained.
        // With everything on one day there is no climb to draw yet, only an empty chart.
        if (chain.progression) climb?.takeIf { it.end > it.start }?.let { item { ClimbChart(it) } }
        // Where you are on the chain: the hardest step you have trained. Steps behind you are spruce, this one
        // is brass, the rest are still ahead. Every step can be started; none of them is a gate.
        val here = if (chain.progression) chain.steps.indexOfLast { it.id in journey } else -1
        if (here >= 0) {
            item {
                // Standard met: the stone moves to the next rung, which fills with ember.
                val ready = remember(exercises, history) {
                    Progressions.chains(exercises, history, emptySet()).firstOrNull { it.chain.id == chainId }?.takeIf { it.mastered && it.next != null }
                }
                val current = if (ready != null) chain.steps.indexOf(ready.step) + 1 else here
                // The chip stands clear of the ladder, with room for its one-time pop.
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    KalStepline(
                        steps = chain.steps.size, reached = current, current = current,
                        description = stringResource(R.string.progressions_step_of, here + 1, chain.steps.size) +
                            if (ready != null) ". " + stringResource(R.string.progressions_ready) else "",
                        sweep = ready != null,
                    )
                    if (ready != null) KalReadyChip(stringResource(R.string.progressions_ready))
                }
            }
        }
        item {
            val locale = LocalConfiguration.current.locales[0]
            val inLibraryLabel = stringResource(R.string.catalogue_in_library)
            val arrow = stepArrow()
            val rungs = chain.steps.mapIndexed { index, step ->
                val j = journey[step.id]
                val name = stringResource(step.name)
                val summary = buildString {
                    append(standardText(step.working, step.kind) + arrow + standardText(step.moveOn, step.kind))
                    // The user's own climb, from stored dates only.
                    if (j != null) {
                        val started = formatStoredDate(j.firstOn, locale)
                        append("\n" + (j.metOn?.let { stringResource(R.string.catalogue_journey_met, started, formatStoredDate(it, locale)) }
                            ?: stringResource(R.string.catalogue_journey_started, started)))
                    }
                }
                LadderRung(
                    name = name,
                    summary = summary,
                    state = when {
                        index == here -> RungState.Current
                        index < here -> RungState.Reached
                        else -> RungState.Ahead
                    },
                    description = stringResource(R.string.progressions_step_of, index + 1, chain.steps.size) + ", " + name,
                    inLibrary = step.id in linked,
                    inLibraryDescription = inLibraryLabel,
                    open = suggestion?.step == step,
                )
            }
            KalLadder(
                rungs = rungs,
                onRungClick = { openId = chain.steps[it].id },
                expanded = { index ->
                    Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
                        if (index == here) Text(stringResource(R.string.catalogue_you_are_here), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        // Why this step has the target it has.
                        suggestion?.takeIf { it.step == chain.steps[index] }?.let {
                            Text(stringResource(R.string.catalogue_aim_for, standardText(it.target, chain.steps[index].kind)), style = MaterialTheme.typography.bodyMedium)
                            Text(suggestionWhy(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
            )
        }
    }

    open?.let { step ->
        StepSheet(viewModel, step, chain.steps.indexOf(step) + 1, chainName, inLibrary = step.id in linked) { openId = null }
    }
}

/** A step's details in a sheet, where it can be added to the library: the same from its chain or a search. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepSheet(viewModel: TrainingViewModel, step: CatalogueStep, number: Int, chainName: String, inLibrary: Boolean, onDismiss: () -> Unit) {
    val name = stringResource(step.name)
    val description = stringResource(step.description)
    KalSheet(onDismiss = onDismiss) {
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
        KalLargeTopBar(
            title = title,
            scrollBehavior = topBarScroll,
            onBack = onNavigateBack,
            backDescription = stringResource(R.string.back),
        )
        LazyColumn(
            Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
            content = content,
        )
    }
}

/** From one step to the next, pointing the way the text runs. */
@Composable
private fun stepArrow() = if (LocalLayoutDirection.current == LayoutDirection.Rtl) " ← " else " → "

@Composable
private fun ChainRow(chain: CatalogueChain, inLibrary: Int, onClick: () -> Unit) {
    val supporting = buildString {
        // Where the chain begins and where it leads; a group says how many exercises it holds.
        append(
            if (chain.progression) stringResource(chain.steps.first().name) + stepArrow() + stringResource(chain.steps.last().name)
            else pluralStringResource(R.plurals.exercise_count, chain.steps.size, chain.steps.size)
        )
        if (inLibrary > 0) append("\n" + stringResource(R.string.catalogue_in_library_count, inLibrary))
    }
    KalListRow(
        headline = stringResource(chain.name),
        supporting = supporting,
        shapes = androidx.compose.material3.ListItemDefaults.segmentedShapes(0, 1),
        onClick = onClick,
        modifier = Modifier.enterStagger(),
        selected = LocalPaneSelection.current == chain.id,
        leading = { KalPatternGlyph(chain.pattern.family().glyph(), chain.pattern.family().icon()) },
        trailing = { Icon(AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
}

@Composable
private fun FollowRow(followed: Boolean, onChange: (Boolean) -> Unit) {
    // A toggle button; the check in it says it is on.
    KalChip(stringResource(R.string.catalogue_follow), followed, { onChange(!followed) })
}

@Composable
private fun LevelBadge(level: Int) {
    val step = stringResource(R.string.catalogue_step_number, level)
    Box(
        Modifier.clearAndSetSemantics { contentDescription = step }.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("$level", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun StepDetails(step: CatalogueStep, number: Int, inLibrary: Boolean, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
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

        // Skills name the steps they build on: a hint, never a lock.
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
            KalOutlinedButton(stringResource(R.string.catalogue_in_library), {}, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), icon = AppIcons.Check, enabled = false)
        } else {
            KalButton(stringResource(R.string.catalogue_add), onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), icon = AppIcons.Add)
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

/** The muscles doing the work in red, as the muscle map will show them; helpers quieter. */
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
