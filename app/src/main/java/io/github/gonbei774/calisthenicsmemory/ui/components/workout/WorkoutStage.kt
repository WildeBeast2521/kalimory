package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalRollingNumber
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar
import androidx.compose.ui.unit.toSize
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.navigation.sharedAcross
import android.graphics.Rect
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.movableContentWithReceiverOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialSlots
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalDialSlots
import io.github.gonbei774.calisthenicsmemory.ui.screens.WorkoutSet
import kotlin.reflect.KProperty
import kotlinx.coroutines.flow.map
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.design.component.NumeralRole
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.HeaderCairnHeight
import io.github.gonbei774.calisthenicsmemory.ui.design.component.cairnStone
import io.github.gonbei774.calisthenicsmemory.ui.design.component.stoneFill
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

/** The workout's toolbar, which sits directly above the phase's main button, near the thumb. */
val LocalWorkoutToolbar = compositionLocalOf<(@Composable () -> Unit)?> { null }

/** The height the stage keeps for the context zone, so the header can tell whether its cue fits; unspecified where it keeps none. */
val LocalContextRoom = compositionLocalOf { Dp.Unspecified }

/** True while the "how many more could you have done?" setting is on, so a tall phone keeps its room. */
val LocalEffortAsked = staticCompositionLocalOf { false }

/** True where the controls take less height, so that the dial gets it: every stage but a tall upright one. */
val LocalCompactStage = compositionLocalOf { false }

/** The way back, for a stage whose screen shows no top bar: the arrow then stands beside the exercise. */
val LocalWorkoutBack = compositionLocalOf<(() -> Unit)?> { null }

/**
 * A workout screen's frame. While its stage is [running] in a short, wide window or over a half-open fold, the
 * top bar's height goes to the dial and the stage shows the way back itself.
 */
@Composable
fun WorkoutScaffold(
    title: String,
    onBack: () -> Unit,
    running: Boolean = true,
    /** One line about the workout, kept in sight also where the title bar is left out. */
    notice: String? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val bare = running && (rememberTabletopFold() != null || window.height < 480.dp && window.width > window.height)
    CompositionLocalProvider(LocalWorkoutBack provides onBack.takeIf { bare }) {
        val topBar: @Composable () -> Unit = {
            Column {
                if (!bare) KalTopBar(title = title, onBack = onBack)
                if (notice != null) {
                    val inset = if (bare) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)) else Modifier
                    Text(notice, inset.padding(horizontal = KalSpace.m, vertical = KalSpace.xs), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Scaffold(topBar = topBar, content = content)
    }
}

/** How much of the stage the hero zone has, so a dial never grows past it. */
val LocalHeroHeight = compositionLocalOf { Dp.Unspecified }

/**
 * The frame of every workout phase (docs/ux.md): a context zone with the exercise, the set and the
 * cairn; a hero zone with the one big number or dial; an action zone with every control. Landscape phones
 * (under 480 dp high) get two panes: the dial has the whole height of the first, the rest stands in the other.
 */
@Composable
fun WorkoutStage(
    modifier: Modifier = Modifier,
    /** Null where there is nothing to say, so no room is kept for it. */
    context: (@Composable ColumnScope.() -> Unit)?,
    hero: @Composable BoxScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    fold: Rect? = rememberTabletopFold(),
) {
    // Turning the phone lays the zones out afresh. They are moved, not rebuilt, so a typed value,
    // the warm-up choice or an open sheet survives the turn.
    val latestContext by rememberUpdatedState(context)
    val latestHero by rememberUpdatedState(hero)
    val latestActions by rememberUpdatedState(actions)
    val movedContext = remember { movableContentWithReceiverOf<ColumnScope> { latestContext?.invoke(this) } }
    val movedHero = remember { movableContentWithReceiverOf<BoxScope> { latestHero(); EntryNumber() } }
    val movedActions = remember { movableContentWithReceiverOf<ColumnScope> { latestActions() } }
    BoxWithConstraints(modifier.fillMaxSize().padding(start = KalSpace.m, end = KalSpace.m, bottom = KalSpace.xs)) {
        val stageWidth = maxWidth
        val landscape = maxHeight < 480.dp && maxWidth > maxHeight
        var stageTop by remember { mutableFloatStateOf(0f) }
        val header: @Composable () -> Unit = { StageContext(movedContext) }
        if (fold != null) {
            // A foldable half open on a table: the dial or number above the hinge, all the rest on the table.
            val density = LocalDensity.current
            val panes = with(density) { tabletopPanes(stageTop, maxHeight.toPx(), fold.top.toFloat(), fold.bottom.toFloat()) }
            Column(Modifier.fillMaxSize().onGloballyPositioned { stageTop = it.positionInWindow().y }) {
                HeroPane(Modifier.height(with(density) { panes.first.toDp() }), compact = true, movedHero)
                // Nothing is drawn across the hinge itself.
                Spacer(Modifier.height(with(density) { panes.second.toDp() }))
                ControlsPane(Modifier.weight(1f), header, movedActions)
            }
        } else if (landscape) {
            // The panel a set is entered in needs the controls' whole pane, and the number less than a dial does.
            val entering = setEntryOpen()
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(KalSpace.m)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (entering) header()
                    HeroPane(Modifier.weight(1f), compact = true, movedHero)
                }
                ControlsPane(Modifier.width(stageWidth * 0.4f).fillMaxHeight(), if (entering) null else header, movedActions)
            }
        } else {
            // At normal text each zone keeps its height from phase to phase, so the dial and the main button
            // stay put. Elsewhere the hero takes what the other two leave.
            val fixed = maxHeight >= 540.dp && !isLargeFontScale()
            // The effort question is kept room for only where the dial can spare it.
            val asked = LocalEffortAsked.current
            val effortRoom = if (asked && maxHeight >= 700.dp) KalSpace.workoutEffortHeight else 0.dp
            val spare = if (asked) maxHeight - KalSpace.workoutEffortHeight else maxHeight
            // Below these heights the zones around the dial give way, so that its ring keeps at least 264 dp down to a 731 dp phone.
            val compact = !fixed || spare < 740.dp
            val contextRoom = when {
                !fixed || context == null -> 0.dp
                spare >= 660.dp -> KalSpace.workoutContextHeight
                spare >= 620.dp -> KalSpace.workoutShortContextHeight
                else -> KalSpace.workoutCompactContextHeight
            }
            val actionsRoom = if (fixed) (if (compact) KalSpace.workoutCompactActionsHeight else KalSpace.workoutActionsHeight) + effortRoom else 0.dp
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                // The context is never cut, so larger text makes it taller instead.
                Column(Modifier.fillMaxWidth().heightIn(min = contextRoom), horizontalAlignment = Alignment.CenterHorizontally) {
                    CompositionLocalProvider(LocalContextRoom provides if (fixed) contextRoom else Dp.Unspecified) { movedContext() }
                }
                HeroPane(Modifier.weight(1f), compact, movedHero, if (fixed) DialSlots.KeptBelow else DialSlots.Below)
                CompositionLocalProvider(LocalCompactStage provides compact) {
                    Column(
                        Modifier.fillMaxWidth().padding(top = if (compact) KalSpace.xxs else KalSpace.xs).heightIn(min = actionsRoom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(KalSpace.xs, Alignment.Bottom),
                    ) { movedActions() }
                }
            }
        }
    }
}

/** The dial or number, told how high it may be. */
@Composable
private fun HeroPane(modifier: Modifier, compact: Boolean, hero: @Composable BoxScope.() -> Unit, slots: DialSlots = DialSlots.KeptBelow) =
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalHeroHeight provides maxHeight, LocalDialSlots provides slots, LocalCompactStage provides compact) { hero() }
    }

/**
 * Everything but the dial, beside or below it: the header at the top, the controls at the foot. Where they
 * need more than the height the pane scrolls, and starts at its end so the main button is always on screen.
 */
@Composable
private fun ControlsPane(modifier: Modifier, header: (@Composable () -> Unit)?, actions: @Composable ColumnScope.() -> Unit) =
    BoxWithConstraints(modifier) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), reverseScrolling = true).heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box { header?.invoke() }
            CompositionLocalProvider(LocalActionsScroll provides true, LocalCompactStage provides true) {
                Column(
                    Modifier.fillMaxWidth().padding(top = KalSpace.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KalSpace.xs),
                    content = actions,
                )
            }
        }
    }

/** The context zone, with the way back beside it where the screen shows no top bar. */
@Composable
private fun StageContext(context: @Composable ColumnScope.() -> Unit) = Row(Modifier.fillMaxWidth()) {
    LocalWorkoutBack.current?.let { KalIconButton(AppIcons.Back, stringResource(R.string.back), it) }
    Column(Modifier.weight(1f), content = context)
}

/** The header's cairn is never higher than the room the context zone keeps, so a growing pile does not push the dial. */
@Composable
internal fun headerCairnHeight(): Dp = LocalContextRoom.current.let { if (it == Dp.Unspecified) HeaderCairnHeight else minOf(HeaderCairnHeight, it - KalSpace.m) }

/**
 * The cairn of what is done, in the context zone. It registers its slot for the stone in flight and squashes
 * a little when a stone lands. While a stone is in the air, or a best turns into its burst, the
 * newest stone is held back.
 */
@Composable
fun WorkoutCairn(done: List<StoneSpec>, description: String, modifier: Modifier = Modifier, seed: Long = 0L, cairnSize: CairnSize = CairnSize.Small) {
    val flight = LocalStoneFlight.current
    val squash = remember { Animatable(0f) }
    val motion = motionEnabled()
    LaunchedEffect(flight?.landings) {
        if (flight == null || flight.landings == 0 || !motion) return@LaunchedEffect
        squash.snapTo(1f)
        squash.animateTo(0f, KalMotion.landing())
    }
    val shown = if (flight?.inFlight == true) done.dropLast(1) else done
    // The outline on top is the set still to come; the stone in flight takes its shape.
    val stones = remember(shown, seed) { (shown + StoneSpec(0, StoneKind.Next)).mapIndexed { i, stone -> stone.copy(seed = seed * 31 + i) } }
    val stoneSize = cairnStone(cairnSize, stones.size, headerCairnHeight())
    val stonePx = with(LocalDensity.current) { stoneSize.toPx() }
    SideEffect { flight?.stoneSeed = seed * 31 + shown.size }
    Box(
        modifier
            .onGloballyPositioned { c ->
                flight?.target = c.positionInWindow() + topStoneCentre(c.size.width.toFloat(), stonePx, stones.last().seed)
                flight?.stoneSize = stoneSize
            }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleY = 1f - 0.18f * squash.value
                scaleX = 1f + 0.12f * squash.value
            },
    ) {
        // The stones under the newest one; while a best turns into its burst, the newest is not in the pile yet.
        val below = if (flight?.bursting == true) shown.size else shown.size - 1
        KalCairn(stones, description, cairnSize = cairnSize, maxHeight = headerCairnHeight(), placeholder = false, dipped = below, dip = { squash.value })
        if (flight?.bursting == true) StoneBurst(flight, stoneSize, Modifier.matchParentSize())
    }
}

/** The stones of a session's sets, in order, for [WorkoutCairn], which gives them their seeds. */
fun stoneKinds(sets: List<WorkoutSet>): List<StoneSpec> =
    sets.filter { it.isCompleted || it.isSkipped }.map {
        val kind = when {
            it.isSkipped && !it.isCompleted -> StoneKind.Skipped
            it.isWarmUp -> StoneKind.WarmUp
            it.isPersonalBest -> StoneKind.PersonalBest
            else -> StoneKind.Work
        }
        StoneSpec(0, kind, stoneFill(it.actualValue, it.targetValue))
    }

/** True on a tall portrait phone, where the cairn fits; otherwise the segments show the plan. */
@Composable
fun tallEnoughForCairn(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 700.dp

/**
 * Pause or resume, undo the last set, the program's overview, and more: the workout toolbar of
 * docs/ux.md. [undo] is false where there is no undo (intervals); [onUndo] is null when
 * there is nothing to undo yet.
 */
@Composable
fun WorkoutToolbar(
    paused: Boolean,
    onTogglePause: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    undo: Boolean = true,
    onUndo: (() -> Unit)? = null,
    onOverview: (() -> Unit)? = null,
    // False where no timer runs, such as between two exercises.
    canPause: Boolean = true,
) {
    KalWorkoutToolbar(modifier) {
        ToolbarAction(if (paused) AppIcons.Play else AppIcons.Pause, stringResource(if (paused) R.string.resume_button else R.string.pause_button), onTogglePause, enabled = canPause)
        if (undo) ToolbarAction(AppIcons.Undo, stringResource(R.string.undo), onUndo ?: {}, enabled = onUndo != null)
        if (onOverview != null) ToolbarAction(AppIcons.Menu, stringResource(R.string.nav_program_overview), onOverview)
        ToolbarAction(AppIcons.More, stringResource(R.string.workout_options), onMore)
    }
}

@Composable
private fun ToolbarAction(icon: ImageVector, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick, Modifier.size(if (LocalCompactStage.current) KalSpace.workoutCompactSecondaryHeight else KalSpace.workoutSecondaryHeight).semantics { contentDescription = description }, enabled) {
        Icon(icon, contentDescription = null)
    }
}

/** "Personal best · 15 reps (was 12)": the medal chip under the count, until the next set. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrChip(newValue: String, oldValue: String, modifier: Modifier = Modifier) {
    val colors = LocalKalColors.current
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = colors.medalContainer, contentColor = colors.onMedalContainer) {
        Row(Modifier.padding(horizontal = KalSpace.m, vertical = KalSpace.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
            Surface(shape = MaterialShapes.SoftBurst.toShape(), color = colors.medal, modifier = Modifier.size(20.dp)) {}
            Text(stringResource(R.string.workout_personal_best, newValue, oldValue), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** A rest numeral: plain seconds under a minute, then m:ss. */
fun formatCountdown(seconds: Int): String = if (seconds < 60) "$seconds" else formatClock(seconds)

/** m:ss, for the "of 1:30" target under a dial. */
fun formatClock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** The main button while a set runs: "Done", or "Finish" on the last set. */
@Composable
fun doneLabel(lastSet: Boolean): String = stringResource(if (lastSet) R.string.workout_finish else R.string.summary_done)

/** Whether the whole action zone already scrolls (a short, wide window). */
val LocalActionsScroll = compositionLocalOf { false }

/**
 * True while the value of a set is being entered in place: the dial, count and extra buttons step
 * aside so the entry panel has the room, and the exercise and set stay in view.
 */
@Stable
class SetEntryState {
    var open by mutableStateOf(false)
    // What is being entered, for the big number in the hero zone.
    var value by mutableIntStateOf(0)
    var unit by mutableStateOf("")
}

val LocalSetEntry = staticCompositionLocalOf<SetEntryState?> { null }

@Composable
fun setEntryOpen(): Boolean = LocalSetEntry.current?.open == true

/** The value being saved, where the count or the dial was. */
@Composable
private fun BoxScope.EntryNumber() {
    val entry = LocalSetEntry.current?.takeIf { it.open } ?: return
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        val unitLine = with(LocalDensity.current) { MaterialTheme.typography.titleMedium.lineHeight.toDp() }
        KalRollingNumber(
            value = entry.value, role = NumeralRole.Hero, spokenAs = "${entry.value} ${unitFor(entry.value, entry.unit)}",
            color = WorkoutTone.work, fontSize = heroNumeralSize(entry.value.toString(), below = unitLine),
        )
        Text(unitFor(entry.value, entry.unit), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Marks the entry panel open while [open] is true and the composable is shown. */
@Composable
fun SetEntryEffect(open: Boolean) {
    val entry = LocalSetEntry.current ?: return
    DisposableEffect(open) {
        entry.open = open
        onDispose { entry.open = false }
    }
}

/** The pause switch of whatever step is on screen, so the workout toolbar can pause and resume it. */
@Stable
class PauseHost {
    var active by mutableStateOf<MutableState<Boolean>?>(null)

    /**
     * Set by Undo to the set it goes back to, which then waits, paused, until the person is ready.
     * Cleared by the next step that has a clock, so a set counted by hand leaves nothing frozen.
     */
    var startPausedKey: Any? = null
}

val LocalPauseHost = staticCompositionLocalOf<PauseHost?> { null }

/** A step's paused flag, registered with the toolbar while the step is on screen. */
@Composable
fun rememberPaused(key: Any? = null): MutableState<Boolean> {
    val host = LocalPauseHost.current
    val state = remember(key) { mutableStateOf(key != null && host?.startPausedKey == key) }
    DisposableEffect(state) {
        host?.active = state
        host?.startPausedKey = null
        onDispose { if (host?.active === state) host.active = null }
    }
    return state
}

/** [rememberPaused] for a step that keeps "running" instead of "paused". */
class RunningFlag(private val paused: MutableState<Boolean>) {
    operator fun getValue(thisRef: Any?, property: KProperty<*>): Boolean = !paused.value
    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) { paused.value = !value }
}

@Composable
fun rememberRunning(): RunningFlag = RunningFlag(rememberPaused())

enum class ShortcutKind { Primary, Plus, Minus }

/** What the keys do on this screen: Space is the main button, + and − count, P pauses. */
@Stable
class Shortcuts {
    internal val actions = mutableMapOf<ShortcutKind, () -> Unit>()
}

val LocalShortcuts = staticCompositionLocalOf<Shortcuts?> { null }

@Composable
internal fun RegisterShortcut(kind: ShortcutKind, action: () -> Unit, enabled: Boolean) {
    val shortcuts = LocalShortcuts.current ?: return
    val current by rememberUpdatedState(action)
    DisposableEffect(kind, enabled) {
        val mine: () -> Unit = { current() }
        if (enabled) shortcuts.actions[kind] = mine
        onDispose { if (shortcuts.actions[kind] === mine) shortcuts.actions.remove(kind) }
    }
}

/** The keys the focused control did not take: Space on a focused button presses that button, not the main one. */
internal fun Modifier.shortcutKeys(shortcuts: Shortcuts, pause: PauseHost): Modifier = this.onKeyEvent { event ->
    if (event.type != KeyEventType.KeyUp) return@onKeyEvent false
    val kind = when (event.key) {
        Key.Spacebar -> ShortcutKind.Primary
        Key.Plus, Key.Equals, Key.NumPadAdd -> ShortcutKind.Plus
        Key.Minus, Key.NumPadSubtract -> ShortcutKind.Minus
        Key.P -> { pause.active?.let { it.value = !it.value }; return@onKeyEvent pause.active != null }
        else -> return@onKeyEvent false
    }
    shortcuts.actions[kind]?.invoke() != null
}

/** A half-open fold with a horizontal hinge: the phone stands like a laptop (docs/ux.md). */
fun isTabletop(state: FoldingFeature.State, orientation: FoldingFeature.Orientation): Boolean =
    state == FoldingFeature.State.HALF_OPENED && orientation == FoldingFeature.Orientation.HORIZONTAL

/**
 * The heights of the pane above the hinge and of the gap the hinge takes, for a stage that starts at
 * [stageTop] in the window. Each half keeps at least a quarter of the stage, wherever the fold is said to be.
 */
fun tabletopPanes(stageTop: Float, stageHeight: Float, foldTop: Float, foldBottom: Float): Pair<Float, Float> {
    val above = (foldTop - stageTop).coerceIn(stageHeight * 0.25f, stageHeight * 0.75f)
    val gap = (foldBottom - stageTop - above).coerceIn(0f, stageHeight * 0.75f - above)
    return above to gap
}

/** Where the hinge is in the window while the phone stands half open on a table, else null. */
@Composable
fun rememberTabletopFold(): Rect? {
    val activity = LocalActivity.current ?: return null
    if (LocalInspectionMode.current) return null
    val fold by remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
            .map { info -> info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull { isTabletop(it.state, it.orientation) }?.bounds }
    }.collectAsState(null)
    return fold
}

/** An exercise's cairn on a review screen, which the summary then takes over. */
@Composable
internal fun ReviewCairn(exerciseId: Long, stones: List<StoneSpec>, exerciseName: String, occurrence: Int = 0) =
    // Named, so that one lone stone does not read as a stray dot.
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        KalCairn(
            stones.mapIndexed { i, stone -> stone.copy(seed = exerciseId * 31 + i) },
            "$exerciseName: ${pluralStringResource(R.plurals.sets_recorded, stones.size, stones.size)}",
            cairnSize = CairnSize.Small,
            modifier = Modifier.sharedAcross("cairn-$exerciseId-$occurrence"),
        )
        Text(
            exerciseName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = KalSpace.xs).widthIn(max = 96.dp).clearAndSetSemantics {},
        )
    }
