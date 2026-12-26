package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    onNavigateBack: () -> Unit
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.open_source_licenses), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
    ) { paddingValues ->
        // Generated at build time by the AboutLibraries Android plugin (res/raw/aboutlibraries).
        // By id, not by name: the resource shrinker drops a file that is only looked up by name.
        val libraries by produceLibraries(R.raw.aboutlibraries)
        val all = libraries?.libraries.orEmpty()
        var shown by remember { mutableStateOf<Library?>(null) }
        KalListGroup(all.size, Modifier.fillMaxSize().padding(paddingValues).verticalScroll(rememberScrollState()).padding(Spacing.l)) { index, shapes ->
            val library = all[index]
            KalListRow(
                library.name,
                shapes,
                onClick = { shown = library },
                supporting = listOfNotNull(library.artifactVersion, library.licenses.joinToString { it.name }.ifEmpty { null }).joinToString(" · "),
            )
        }
        shown?.let { library ->
            KalSheet(onDismiss = { shown = null }) {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Text(library.name, style = MaterialTheme.typography.headlineSmall)
                    library.licenses.forEach { license ->
                        Text(license.name, style = MaterialTheme.typography.titleMedium)
                        Text(license.licenseContent ?: license.url.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
