package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.foundation.shape.CircleShape
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.shortWindow
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalCompactStage
import io.github.gonbei774.calisthenicsmemory.ui.design.shape.KalShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace

/** Work and Finish are filled; WorkTonal is "Skip countdown" and Rest is "Skip rest" (docs/ux.md). */
enum class WorkoutButtonTone { Work, WorkTonal, Finish, Rest }

/**
 * The one big button of a workout: full width and 96 dp tall so a sweaty thumb cannot miss it. It
 * commits on release, so a slip can be cancelled by sliding off, and a second tap within 600 ms of a
 * commit is ignored so one tap never logs two sets (docs/ux.md).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalWorkoutButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: WorkoutButtonTone = WorkoutButtonTone.Work,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val kal = LocalKalColors.current
    val colors = when (tone) {
        WorkoutButtonTone.Work -> ButtonDefaults.buttonColors(containerColor = kal.workNumeral, contentColor = kal.workSurface)
        WorkoutButtonTone.Finish -> ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
        WorkoutButtonTone.WorkTonal -> ButtonDefaults.buttonColors(containerColor = kal.workTrack, contentColor = kal.workNumeral)
        WorkoutButtonTone.Rest -> ButtonDefaults.buttonColors(containerColor = kal.restNumeral, contentColor = kal.restSurface)
    }
    val lastCommit = remember { LongArray(1) }
    Button(
        onClick = {
            val now = System.nanoTime()
            if (now - lastCommit[0] >= DEBOUNCE_NANOS) { lastCommit[0] = now; onClick() }
        },
        modifier = modifier.fillMaxWidth().heightIn(min = if (isLargeFontScale()) 64.dp else if (LocalCompactStage.current || shortWindow()) 72.dp else KalSpace.workoutPrimaryHeight),
        enabled = enabled,
        // The pill squares its corners under the thumb (docs/ux.md).
        shapes = ButtonShapes(shape = CircleShape, pressedShape = KalShapes.extraLarge),
        colors = colors,
        contentPadding = if (isLargeFontScale()) ButtonDefaults.ContentPadding else PaddingValues(horizontal = 40.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (isLargeFontScale()) 24.dp else 40.dp))
            Spacer(Modifier.size(KalSpace.s))
        }
        Text(label, style = if (isLargeFontScale()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLargeEmphasized)
    }
}

private const val DEBOUNCE_NANOS = 600_000_000L
