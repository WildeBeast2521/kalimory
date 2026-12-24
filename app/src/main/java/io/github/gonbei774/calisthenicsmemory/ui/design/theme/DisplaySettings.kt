package io.github.gonbei774.calisthenicsmemory.ui.design.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.ContrastSetting
import io.github.gonbei774.calisthenicsmemory.data.ThemePreferences

/** The colours' contrast level (docs/ux.md). */
enum class ContrastLevel { Standard, Medium, High }

/**
 * The contrast and reduced-motion settings. State lives here so
 * the theme, the motion helper and the settings screen read and change the same values.
 */
class DisplaySettings(private val prefs: ThemePreferences) {
    var contrast by mutableStateOf(prefs.getContrast())
        private set
    var reduceMotion by mutableStateOf(prefs.isReduceMotion())
        private set

    fun chooseContrast(value: ContrastSetting) { prefs.setContrast(value); contrast = value }
    fun chooseReduceMotion(value: Boolean) { prefs.setReduceMotion(value); reduceMotion = value }

    /** The level to draw with: the chosen one, or the system's on Android 14+, else Standard. */
    fun level(context: Context): ContrastLevel = when (contrast) {
        ContrastSetting.STANDARD -> ContrastLevel.Standard
        ContrastSetting.MEDIUM -> ContrastLevel.Medium
        ContrastSetting.HIGH -> ContrastLevel.High
        ContrastSetting.SYSTEM -> systemContrast(context)
    }
}

/** Android 14's contrast setting (0 to 1) mapped to the three levels; Standard before then. */
fun systemContrast(context: Context): ContrastLevel {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return ContrastLevel.Standard
    val value = (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.contrast ?: 0f
    return when {
        value >= 0.66f -> ContrastLevel.High
        value >= 0.33f -> ContrastLevel.Medium
        else -> ContrastLevel.Standard
    }
}

val LocalDisplaySettings = staticCompositionLocalOf<DisplaySettings?> { null }

@Composable
fun rememberContrastLevel(): ContrastLevel {
    val context = LocalContext.current
    return LocalDisplaySettings.current?.let { settings -> settings.contrast.let { settings.level(context) } } ?: systemContrast(context)
}
