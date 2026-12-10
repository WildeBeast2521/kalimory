package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.EquipmentPreferences
import io.github.gonbei774.calisthenicsmemory.data.ResolvedStarter
import io.github.gonbei774.calisthenicsmemory.data.StarterProgram
import io.github.gonbei774.calisthenicsmemory.data.StarterPrograms
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.standardText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * Ready-made programs built from the catalogue (#171). A starter is previewed with the steps chosen for
 * the equipment in the profile, then added as ordinary programs the user can edit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarterProgramsSheet(viewModel: TrainingViewModel, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf<StarterProgram?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    val current = selected
    AppSheet(
        onDismissRequest = onDismiss,
        title = stringResource(current?.name ?: R.string.starter_programs_title),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l).padding(bottom = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (current == null) StarterList(onPick = { selected = it }) else StarterPreview(
                current,
                onAdd = { name, days, suffix -> viewModel.addStarterPrograms(name, days, suffix); onDismiss() },
            )
        }
    }
}

@Composable
internal fun StarterList(onPick: (StarterProgram) -> Unit) {
    Text(stringResource(R.string.starter_programs_intro), style = MaterialTheme.typography.bodyMedium)
    RowGroup {
        StarterPrograms.all.forEach { starter ->
            ListRow(stringResource(starter.name), supporting = stringResource(starter.forWhom), onClick = { onPick(starter) })
        }
    }
}

@Composable
internal fun StarterPreview(starter: StarterProgram, onAdd: (name: String, days: List<ResolvedStarter>, copySuffix: String) -> Unit) {
    val owned = EquipmentPreferences(LocalContext.current).owned()
    val ownsSomething = !owned.isNullOrEmpty()
    val days = starter.days.map { day ->
        val name = stringResource(day.name ?: starter.name)
        name to day.items.map { item -> item.slots.map { StarterPrograms.resolve(it, owned) } }
    }
    // Resolved where resources are available, as the welcome guide does for the steps it adds.
    val resolved = days.map { (name, items) ->
        ResolvedStarter(
            name,
            items.map { steps ->
                steps.map { step ->
                    step to CatalogueStepText(
                        stringResource(step.name), stringResource(step.description), stringResource(Catalogue.chain(step.chainId)!!.name),
                    )
                }
            },
        )
    }
    val copySuffix = stringResource(R.string.program_copy_suffix)
    val starterName = stringResource(starter.name)
    var adding by remember { mutableStateOf(false) }

    Text(stringResource(starter.forWhom), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(if (ownsSomething) R.string.starter_equipment_owned else R.string.starter_equipment_none),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    resolved.forEach { day ->
        if (resolved.size > 1) SectionHeading(day.name)
        RowGroup {
            day.items.forEach { members ->
                if (members.size == 1) {
                    val (step, text) = members.single()
                    ListRow(text.name, supporting = standardText(step.working, step.kind))
                } else {
                    ListRow(members.joinToString(" + ") { it.second.name }, supporting = stringResource(R.string.superset_label))
                }
            }
        }
    }
    Button(
        onClick = {
            adding = true
            onAdd(starterName, resolved, copySuffix)
        },
        enabled = !adding,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.starter_add)) }
}
