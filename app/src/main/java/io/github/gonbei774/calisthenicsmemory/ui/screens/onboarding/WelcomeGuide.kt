package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Placement
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.material3.FilterChip
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.ShapeBadge
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

private const val BASE_PAGES = 4
private val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * A short welcome: what the app is, its four places, how a workout runs, and that the data stays
 * on the phone. Shown once on first launch and again from Settings. It asks for nothing, and
 * Skip is always there.
 */
@Composable
fun WelcomeGuide(
    onFinish: () -> Unit,
    onAddExercise: () -> Unit,
    onOpenCatalogue: () -> Unit = {},
    /** When set, a last page asks for best sets and this adds the steps they place the user on. */
    onPlace: ((List<Pair<CatalogueStep, CatalogueStepText>>) -> Unit)? = null,
) {
    val pageCount = BASE_PAGES + if (onPlace != null) 1 else 0
    val pager = rememberPagerState(pageCount = { pageCount })
    val answers = rememberSaveable(
        saver = Saver<SnapshotStateMap<String, Int>, HashMap<String, Int>>(
            save = { HashMap(it) },
            restore = { saved -> mutableStateMapOf<String, Int>().apply { putAll(saved) } },
        ),
    ) { mutableStateMapOf() }
    // The steps the answers place the user on, with their texts read here where resources are resolved.
    val placed = Placement.steps(answers).map { step ->
        val chain = Catalogue.chain(step.chainId)!!
        step to CatalogueStepText(stringResource(step.name), stringResource(step.description), stringResource(chain.name))
    }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pageCount - 1
    // Back steps to the previous page; on the first page it leaves as usual.
    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) KalOutlinedButton(stringResource(R.string.guide_skip), onFinish)
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val position = stringResource(R.string.guide_page_position, page + 1, pageCount)
            GuidePage(visible = pager.currentPage == page, position = position) {
                when (page) {
                    0 -> WelcomePage()
                    1 -> PlacesPage()
                    2 -> WorkoutPage()
                    3 -> DataPage()
                    else -> PlacementPage(answers)
                }
            }
        }
        // The dots keep a row of their own, clear of text scrolling above them.
        Spacer(Modifier.height(Spacing.m))
        PageDots(pager.currentPage, pageCount)
        Spacer(Modifier.height(Spacing.l))
        if (last) {
            if (onPlace != null) {
                KalButton(stringResource(R.string.placement_confirm), {
                        onPlace(placed)
                        onFinish()
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = placed.isNotEmpty())
            } else {
                KalButton(stringResource(R.string.guide_add_exercise), onAddExercise, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp))
            }
            Spacer(Modifier.height(Spacing.s))
            // Another way in: pick a progression such as Push-up and follow it, instead of starting from nothing.
            KalTonalButton(stringResource(R.string.library_catalogue), onOpenCatalogue, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp))
            Spacer(Modifier.height(Spacing.s))
            KalOutlinedButton(stringResource(R.string.guide_go_to_today), onFinish, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp))
        } else {
            KalButton(stringResource(R.string.guide_next), { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp))
        }
    }
}

/** A page whose picture settles in when the page arrives; shared with the release tour. */
@Composable
internal fun GuidePage(visible: Boolean, position: String, content: @Composable () -> Unit) {
    val arrival = remember { Animatable(0f) }
    LaunchedEffect(visible) { if (visible) arrival.animateTo(1f, tween(450, easing = Decelerate)) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .semantics { contentDescription = position }
            .graphicsLayer {
                alpha = 0.4f + 0.6f * arrival.value
                translationY = (1f - arrival.value) * 16.dp.toPx()
            },
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Spacer(Modifier.height(Spacing.s))
        content()
        // Room at the end, so the last line stops clear of the page dots.
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
internal fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Emblem(icon: ImageVector) {
    Box(
        Modifier
            .size(96.dp)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(44.dp))
    }
}

@Composable
private fun Item(icon: ImageVector, name: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ShapeBadge(icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WelcomePage() {
    BrandMark()
    Title(stringResource(R.string.guide_welcome_title))
    Body(stringResource(R.string.guide_welcome_body))
}

@Composable
private fun PlacesPage() {
    Title(stringResource(R.string.guide_places_title))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Item(AppIcons.Today, stringResource(R.string.nav_today), stringResource(R.string.guide_place_today))
        Item(AppIcons.Climb, stringResource(R.string.nav_climb), stringResource(R.string.guide_place_climb))
        Item(AppIcons.Progress, stringResource(R.string.nav_progress), stringResource(R.string.guide_place_progress))
        Item(AppIcons.Library, stringResource(R.string.nav_library), stringResource(R.string.guide_place_library))
    }
}

@Composable
private fun WorkoutPage() {
    // The real timer ring, as a picture: the same thing the user will see in a workout.
    Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        TimerDial(progress = 0.7f, value = "12", accent = WorkoutTone.work, paused = false, onToggle = {}, size = 200.dp)
    }
    Title(stringResource(R.string.guide_workout_title))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Item(AppIcons.Timer, stringResource(R.string.guide_workout_sets_title), stringResource(R.string.guide_workout_sets))
        Item(AppIcons.Play, stringResource(R.string.guide_workout_pause_title), stringResource(R.string.guide_workout_pause))
        Item(AppIcons.Check, stringResource(R.string.guide_workout_summary_title), stringResource(R.string.guide_workout_summary))
    }
}

@Composable
private fun DataPage() {
    Emblem(AppIcons.Save)
    Title(stringResource(R.string.guide_data_title))
    // The path uses the labels the user will actually see there.
    val backupLabel = stringResource(R.string.data_back_up_now)
    Body(stringResource(R.string.guide_data_body, stringResource(R.string.settings) + " › " + backupLabel))
}

/** Best single sets, to place the user on the matching step of four progressions; 0 means not yet. */
@Composable
private fun PlacementPage(answers: MutableMap<String, Int>) {
    Title(stringResource(R.string.placement_title))
    Body(stringResource(R.string.placement_body))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Placement.questions.forEach { q ->
            val label = when (q.chainId) {
                "push" -> R.string.placement_push
                "pull" -> R.string.placement_pull
                "squat" -> R.string.placement_squat
                else -> R.string.placement_plank
            }
            val notYet = answers[q.chainId] == Placement.NOT_YET
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                LabelledNumberStepper(
                    label = stringResource(label),
                    value = (if (notYet) 0 else answers[q.chainId] ?: 0).toString(),
                    // Typing a number answers the question; "Not yet" is an answer of its own.
                    onValueChange = { answers[q.chainId] = it.toIntOrNull() ?: 0 },
                    range = 0..300,
                    unit = stringResource(if (q.kind == ExerciseKind.ISOMETRIC) R.string.unit_seconds else R.string.unit_reps),
                    step = if (q.kind == ExerciseKind.ISOMETRIC) 5 else 1,
                )
                FilterChip(
                    selected = notYet,
                    onClick = { answers[q.chainId] = if (notYet) 0 else Placement.NOT_YET },
                    label = { Text(stringResource(R.string.placement_not_yet)) },
                )
            }
        }
    }
}

@Composable
internal fun PageDots(current: Int, count: Int) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(width = if (index == current) 24.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (index == current) MaterialTheme.colorScheme.primary else LocalKalColors.current.border)
            )
        }
    }
}

/**
 * The brand mark assembling (docs/ux.md): three treads rise one after another, then a stone drops
 * onto the top one and settles. With animations off it simply shows the finished mark.
 */
@Composable
private fun BrandMark() {
    val animate = motionEnabled()
    val treads = remember { List(3) { androidx.compose.animation.core.Animatable(if (animate) 0f else 1f) } }
    val stone = remember { androidx.compose.animation.core.Animatable(if (animate) 0f else 1f) }
    androidx.compose.runtime.LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        treads.forEachIndexed { i, a ->
            kotlinx.coroutines.delay(if (i == 0) 0L else 120L)
            launch { a.animateTo(1f, androidx.compose.animation.core.spring(0.7f, 380f)) }
        }
        kotlinx.coroutines.delay(240)
        stone.animateTo(1f, androidx.compose.animation.core.spring(0.45f, 300f))
    }
    val tread = MaterialTheme.colorScheme.primaryContainer
    val top = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(Modifier.size(width = 168.dp, height = 132.dp).clearAndSetSemantics {}) {
        val w = size.width / 3
        repeat(3) { i ->
            val full = size.height * (0.28f + 0.2f * i)
            val h = full * treads[i].value
            drawRoundRect(tread, androidx.compose.ui.geometry.Offset(w * i + 3.dp.toPx(), size.height - h), androidx.compose.ui.geometry.Size(w - 6.dp.toPx(), h), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        }
        val r = 11.dp.toPx()
        val restY = size.height - size.height * 0.68f - r
        drawCircle(top, r, androidx.compose.ui.geometry.Offset(w * 2.5f, restY - (1f - stone.value) * 40.dp.toPx()), alpha = stone.value.coerceIn(0f, 1f))
    }
}
