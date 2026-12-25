package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.heightIn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec

/**
 * The week so far, one mark per day: filled where you trained, outlined where you did not,
 * today ringed. Reading it takes a glance, which is all Today should ask. [todayFill] runs from
 * 0 to 1 to grow today's mark into place as a moment (the workout summary); elsewhere it is 1.
 * With [onDayClick], each day up to today opens that day's history.
 */
@Composable
internal fun WeekStrip(
    days: List<LocalDate>,
    trained: Set<LocalDate>,
    today: LocalDate,
    locale: Locale,
    description: String,
    todayFill: Float = 1f,
    onDayClick: ((LocalDate) -> Unit)? = null,
    // Days on which a repeating To Do is planned; one still to come is marked with a dot in its ring.
    planned: Set<LocalDate> = emptySet(),
    // Sets trained per day: each day with some carries a small cairn of them under its mark.
    sets: Map<LocalDate, Int> = emptyMap(),
) {
    val trainedLabel = stringResource(R.string.today_day_trained)
    val plannedLabel = stringResource(R.string.today_day_planned)
    Row(
        // Without taps the strip reads as one summary; with them, each day speaks for itself.
        modifier = Modifier.fillMaxWidth().then(
            if (onDayClick == null) {
                Modifier.clearAndSetSemantics { contentDescription = description }
            } else {
                // Days that can be tapped reach 4 dp into the screen's margin on each side, so on a
                // 360 dp phone every day's touch target is 48 dp wide.
                Modifier.bleed(DAY_TARGET_BLEED)
            }
        ),
    ) {
        days.forEach { day ->
            val done = day in trained
            val isToday = day == today
            val future = day.isAfter(today)
            // A plan is something still to come: a day missed keeps no mark.
            val stillPlanned = day in planned && !done && !day.isBefore(today)
            val tap = if (onDayClick != null && !future) {
                val date = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
                Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { onDayClick(day) }
                    .clearAndSetSemantics {
                        contentDescription = if (done) String.format(trainedLabel, date) else if (stillPlanned) String.format(plannedLabel, date) else date
                        role = Role.Button
                        onClick { onDayClick(day); true }
                    }
            } else if (stillPlanned) {
                // A day still to come has no tap; it still says what is planned.
                val date = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
                Modifier.clearAndSetSemantics { contentDescription = String.format(plannedLabel, date) }
            } else Modifier
            // Equal cells, so each day's touch target is as wide as the row allows.
            Column(Modifier.weight(1f).then(tap).padding(vertical = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.s))
                // Today carries a brass ring; days still to come are only outlined.
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .then(
                            when {
                                done && isToday -> todayFill.coerceIn(0f, 1f).let { fill ->
                                    Modifier
                                        .graphicsLayer { scaleX = 0.5f + 0.5f * fill; scaleY = scaleX }
                                        .background(lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.primary, fill))
                                }
                                done -> Modifier.background(MaterialTheme.colorScheme.primary)
                                future -> Modifier.border(1.5.dp, LocalKalColors.current.border, CircleShape)
                                else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Shrinks rather than clips when text is large.
                    FitText(
                        day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                val stones = sets[day] ?: 0
                // Every day keeps the room, so the cells stay the same height.
                Box(Modifier.padding(top = Spacing.xs).height(CAIRN_ROOM), contentAlignment = Alignment.TopCenter) {
                    // The plan: a repeating To Do falls on this day and it is not done.
                    if (stones == 0 && stillPlanned) {
                        Box(Modifier.size(Sizes.rung + Spacing.xs).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    } else if (stones > 0) {
                        KalCairn(
                            List(stones.coerceAtMost(5)) { StoneSpec(it + 1L, StoneKind.Work) },
                            description = "",
                            cairnSize = CairnSize.Mini,
                        )
                    }
                }
            }
        }
    }
}

/** The days with any training, from the dates of their sets and interval records; unreadable dates are skipped. */
internal fun trainedDays(dates: List<String>): Set<LocalDate> =
    dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()

/** The days of the week containing [today], starting on the locale's first day. */
internal fun weekOf(today: LocalDate, firstDay: DayOfWeek): List<LocalDate> {
    val shift = (today.dayOfWeek.value - firstDay.value + 7) % 7
    val start = today.minusDays(shift.toLong())
    return (0L until 7L).map { start.plusDays(it) }
}

/** An icon set in one of Material 3 Expressive's organic shapes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ShapeBadge(icon: ImageVector, container: Color, content: Color, organic: Boolean = true) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(if (organic) MaterialShapes.Cookie9Sided.toShape() else CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
    }
}

/** One tappable row: badge, name and what it is. */
@Composable
internal fun TodayRow(icon: ImageVector, name: String, kind: String, trailing: ImageVector? = null, note: String? = null, glyph: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .startsWorkout()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) glyph() else ShapeBadge(icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(kind, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            Icon(trailing, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The one thing to do next, large: a workout to resume, or the first thing due. Everything
 * else on Today stays quiet around it. A program shows one rung per exercise ([rungs]), and a
 * second button ([secondaryLabel]) offers the other ways to start.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeroCard(
    label: String,
    title: String,
    detail: String,
    action: String,
    icon: ImageVector,
    onClick: () -> Unit,
    rungs: Int = 0,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // One card for every "what to do now" moment (resume, next up, start from scratch), on Today
    // and Train alike: one raised container, and the primary on the badge and button.
    val container = scheme.surfaceContainerHigh
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        contentColor = scheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(icon, container = scheme.primary, content = scheme.onPrimary)
                Spacer(Modifier.width(Spacing.m))
                Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            }
            Spacer(Modifier.height(Spacing.l))
            Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(Spacing.xs))
            Text(detail, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
            if (rungs > 1) {
                Spacer(Modifier.height(Spacing.l))
                Rungs(rungStates(rungs, done = 0), pluralStringResource(R.plurals.exercise_count, rungs, rungs))
            }
            Spacer(Modifier.height(Spacing.l))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                KalButton(action, onClick, Modifier.startsWorkout(), icon = AppIcons.Play)
                if (secondaryLabel != null && onSecondary != null) {
                    KalTonalButton(secondaryLabel, onSecondary)
                }
            }
        }
    }
}

/** A heading kept close to its rows, with a way to see and edit everything in it when there is one. */
@Composable
internal fun Section(title: String, onOpenAll: (() -> Unit)?, actionLabel: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            // The action follows its title, clear of the Start button's corner.
            SectionHeading(title, Modifier.weight(1f, fill = false))
            if (onOpenAll != null) {
                KalTextButton(actionLabel ?: stringResource(R.string.train_see_all), onOpenAll, Modifier.padding(start = Spacing.s))
            }
        }
        content()
    }
}

private val DAY_TARGET_BLEED = 4.dp
private val CAIRN_ROOM = 24.dp

/** Lays the content out [each] wider on both sides than the space it was given, centred on it. */
private fun Modifier.bleed(each: Dp) = layout { measurable, constraints ->
    val extra = (each * 2).roundToPx()
    val wider = if (constraints.hasBoundedWidth) {
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra)
    } else constraints
    val placeable = measurable.measure(wider)
    val width = if (constraints.hasBoundedWidth) placeable.width - extra else placeable.width
    layout(width, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** The day's work is done: today's sets as a cairn and a quiet word. It pushes no new task (docs/ux.md). */
@Composable
internal fun AllDoneCard(sets: Int, description: String) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(Spacing.xl), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            KalCairn(
                List(sets.coerceIn(1, 8)) { StoneSpec(it + 1L, StoneKind.Work) },
                description = description,
                cairnSize = CairnSize.Medium,
            )
            Text(stringResource(R.string.today_all_done), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).semantics { heading() })
        }
    }
}
