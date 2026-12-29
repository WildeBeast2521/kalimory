package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.sync.KalimorySync
import android.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.DisplaySettings
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.LocalDisplaySettings
import androidx.compose.runtime.DisposableEffect
import androidx.activity.enableEdgeToEdge
import android.app.UiModeManager
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import androidx.activity.SystemBarStyle
import android.os.Build
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.DatabaseQuarantine
import io.github.gonbei774.calisthenicsmemory.data.DatabaseStartupCheck
import io.github.gonbei774.calisthenicsmemory.data.DatabaseStartupState
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.ThemePreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.gonbei774.calisthenicsmemory.ui.screens.DatabaseUnavailableScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.LocalFirstDayOfWeekSetting
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage

class MainActivity : ComponentActivity() {
    private val systemDarkMode = mutableStateOf(false)

    /** A workout the widget asked to start, until the app has opened it. */
    private val launchRequest = mutableStateOf<LaunchRequest?>(null)

    private fun requestFrom(intent: Intent?): LaunchRequest? {
        val type = intent?.getStringExtra(EXTRA_TYPE) ?: return null
        val id = intent.getLongExtra(EXTRA_ID, -1L).takeIf { it >= 0 } ?: return null
        return LaunchRequest(type, id)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchRequest.value = requestFrom(intent)
    }

    companion object {
        const val EXTRA_TYPE = "launch_type"
        const val EXTRA_ID = "launch_id"
        /** A launch request that opens the rest timer, from the Quick Settings tile. */
        const val TYPE_REST = "REST"
        /** A launch request that shows Today, from the widget when nothing is planned. */
        const val TYPE_TODAY = "TODAY"
    }

    // The language override wraps the base in a context that no longer knows its activity, and PrintManager
    // refuses to print from one; print uses the activity's original base.
    private var originalBase: Context? = null

    override fun attachBaseContext(newBase: Context) {
        originalBase = newBase
        super.attachBaseContext(withAppLanguage(newBase))
    }

    override fun getSystemService(name: String): Any? =
        if (name == Context.PRINT_SERVICE) originalBase?.getSystemService(name) ?: super.getSystemService(name) else super.getSystemService(name)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        systemDarkMode.value =
            (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * The window's own colour follows the app's theme. From Android 12 the system is told too, so the
     * next launch screen is already dark; earlier versions draw that one from the phone's setting.
     */
    private fun applyWindowTheme(theme: AppTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (theme) {
                    AppTheme.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                    AppTheme.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    AppTheme.DARK, AppTheme.AMOLED -> UiModeManager.MODE_NIGHT_YES
                },
            )
        }
        val color = when (theme) {
            AppTheme.SYSTEM -> getColor(R.color.window_surface)
            AppTheme.LIGHT -> BrandSchemes.light.surface.toArgb()
            AppTheme.DARK -> BrandSchemes.dark.surface.toArgb()
            AppTheme.AMOLED -> Color.BLACK
        }
        window.setBackgroundDrawable(color.toDrawable())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        systemDarkMode.value =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val themePrefs = ThemePreferences(this)
        // Before the first frame: a theme chosen in the app, which the manifest theme cannot know.
        applyWindowTheme(themePrefs.getTheme())
        // A restored activity keeps its old intent: only a fresh start may open a workout.
        if (savedInstanceState == null) launchRequest.value = requestFrom(intent)

        setContent {
            val isSystemDark by systemDarkMode
            val savedTheme = remember { themePrefs.getTheme() }
            var currentTheme by remember { mutableStateOf(savedTheme) }
            var dynamicColor by remember { mutableStateOf(themePrefs.isDynamicColor()) }
            var firstDayOfWeek by remember { mutableStateOf(themePrefs.getFirstDayOfWeek()) }

            val darkTheme = when (currentTheme) {
                AppTheme.SYSTEM -> isSystemDark
                AppTheme.LIGHT -> false
                AppTheme.DARK, AppTheme.AMOLED -> true
            }
            // System bar icons follow the app's theme, not the system's: a light app on a dark
            // system (or the window default) otherwise drew white icons on a light status bar.
            DisposableEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    // The dark scrim is used only where the system cannot draw dark icons (API 26).
                    SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x80, 0x1b, 0x1b, 0x1b))
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            // Open the database before any screen uses it; failures show a recovery screen.
            var startupState by remember { mutableStateOf<DatabaseStartupState?>(null) }
            LaunchedEffect(Unit) {
                startupState = withContext(Dispatchers.IO) { DatabaseStartupCheck.run(applicationContext) }
            }

            val displaySettings = remember { DisplaySettings(themePrefs) }
            val appContext = LocalContext.current
            CompositionLocalProvider(LocalDisplaySettings provides displaySettings) {
            CalisthenicsMemoryTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, trueBlack = currentTheme == AppTheme.AMOLED, contrast = displaySettings.let { it.contrast; it.level(appContext) }) {
              CompositionLocalProvider(LocalFirstDayOfWeekSetting provides firstDayOfWeek) {
                when (val state = startupState) {
                    null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    DatabaseStartupState.Ready -> CalisthenicsMemoryApp(
                        currentTheme = currentTheme,
                        onThemeChange = { newTheme ->
                            themePrefs.setTheme(newTheme)
                            applyWindowTheme(newTheme)
                            currentTheme = newTheme
                        },
                        dynamicColor = dynamicColor,
                        onDynamicColorChange = { enabled ->
                            themePrefs.setDynamicColor(enabled)
                            dynamicColor = enabled
                        },
                        launchRequest = launchRequest.value,
                        onLaunchHandled = { launchRequest.value = null; intent?.removeExtra(EXTRA_TYPE) },
                        folderSync = KalimorySync.engine(applicationContext),
                        firstDayOfWeek = firstDayOfWeek,
                        onFirstDayOfWeekChange = { day ->
                            themePrefs.setFirstDayOfWeek(day)
                            firstDayOfWeek = day
                        }
                    )
                    else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        DatabaseUnavailableScreen(
                            state = state,
                            onContinue = {
                                DatabaseQuarantine.acknowledge(getDatabasePath(AppDatabase.DATABASE_NAME))
                                startupState = DatabaseStartupState.Ready
                            }
                        )
                    }
                }
            }
          }
            }
            }
    }

    /**
     * Updates the Context's language (all Android versions).
     */
}

/** A To Do type and the id of its target, as the widget sends them. */
data class LaunchRequest(val type: String, val id: Long)
