package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.FiniteAnimationSpec
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.LocalDisplaySettings

/**
 * The app's motion, in one place. Motion has a job: a press answers a touch, a state change shows
 * what changed, a page shows where you went, a rung fills when work is done. Nothing loops except a
 * running clock, no list staggers, and nothing bounces on data. With the system's animations off
 * ([motionEnabled] is false) everything shows its end state at once.
 */
object Motion {
    /** Entering content decelerates and leaving content accelerates (Material's emphasized curves). */
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** A change of state: a switch, a selection, a chip. */
    const val STATE_MS = 200

    /** A rung or segment filling when work is done. */
    const val RUNG_MS = 250

    const val PAGE_ENTER_MS = 400
    const val PAGE_FADE_IN_MS = 250
    const val PAGE_FADE_IN_DELAY_MS = 50
    const val PAGE_EXIT_MS = 250
    const val PAGE_FADE_OUT_MS = 150

    /** Peer tabs fade through instead of sliding. */
    const val TAB_IN_MS = 210
    const val TAB_IN_DELAY_MS = 90
    const val TAB_OUT_MS = 90
}

/**
 * Whether the system's animations are on: false when "Remove animations" or the animator duration
 * scale is 0. Read once per composition site; this is the only place the setting is read.
 */
@Composable
fun motionEnabled(): Boolean {
    val systemOn = systemAnimationsOn()
    // The app's own "Reduce motion" holds everything still too, whatever the system says.
    return systemOn && LocalDisplaySettings.current?.reduceMotion != true
}

/** False when the phone itself has animations off (Remove animations, or a battery saver that does the same). */
@Composable
fun systemAnimationsOn(): Boolean =
    Settings.Global.getFloat(LocalContext.current.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

/** A screen's list entrance: its first eight rows fade up 8 dp, 30 ms apart, once. */
class ListEntrance(var open: Boolean) {
    private var rows = 0

    /** This row's place in the entrance, or null when it arrives without one. */
    fun claim(): Int? = if (open && rows < 8) rows++ else null
}

val LocalListEntrance = staticCompositionLocalOf<ListEntrance?> { null }

/** Provides [LocalListEntrance] to one screen; a screen returned to does not play it again. */
@Composable
fun ProvideListEntrance(content: @Composable () -> Unit) {
    var played by rememberSaveable { mutableStateOf(false) }
    val entrance = remember { ListEntrance(open = !played) }
    LaunchedEffect(Unit) {
        delay(500)
        entrance.open = false
        played = true
    }
    CompositionLocalProvider(LocalListEntrance provides entrance, content = content)
}

@Composable
fun Modifier.enterStagger(): Modifier {
    val entrance = LocalListEntrance.current
    val place = remember { entrance?.claim() } ?: return this
    if (!motionEnabled()) return this
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(place * 30L)
        shown.animateTo(1f, tween(200, easing = LinearOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 8.dp.toPx()
    }
}

/** The scheme's spring for full-screen movement. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> slowSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()
