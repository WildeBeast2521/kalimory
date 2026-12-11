package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.ui.screens.exercise.ExerciseScreen
import androidx.compose.runtime.DisposableEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryNavigationBarHeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardVisible
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalSharedTransitionScope
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalScreenAnimationScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.SeekableTransitionState
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.DatabaseQuarantine
import io.github.gonbei774.calisthenicsmemory.data.DatabaseStartupCheck
import io.github.gonbei774.calisthenicsmemory.data.DatabaseStartupState
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.ThemePreferences
import io.github.gonbei774.calisthenicsmemory.data.OnboardingPreferences
import androidx.compose.runtime.produceState
import io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding.ReleaseTourScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.whatsnew.WhatsNewSheet
import io.github.gonbei774.calisthenicsmemory.data.ReleaseTour
import io.github.gonbei774.calisthenicsmemory.data.CrashReports
import io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding.WelcomeGuide
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryNavigationBar
import io.github.gonbei774.calisthenicsmemory.ui.navigation.depth
import io.github.gonbei774.calisthenicsmemory.ui.navigation.stateKey
import io.github.gonbei774.calisthenicsmemory.ui.navigation.ignoreInputWhileLeaving
import io.github.gonbei774.calisthenicsmemory.ui.navigation.screenTransition
import io.github.gonbei774.calisthenicsmemory.ui.navigation.tabTransition
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.CatalogueChainScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.CatalogueScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.library.LibraryScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.ResumableWorkout
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.TodayScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.summary.WorkoutSummaryScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.climb.ClimbScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.RecordScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.CreateScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.SettingsScreenNew
import io.github.gonbei774.calisthenicsmemory.ui.screens.LicensesScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.WeeklyReviewScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.year.YearScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.BodyMapScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.BodyWeightScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.WorkoutScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.ViewScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ToDoScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProgramListScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.RestTimerScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProgramEditScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProgramExecutionScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.IntervalListScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.IntervalEditScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.IntervalExecutionScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.CommunityShareExportScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.BackupScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.DatabaseUnavailableScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.CrashReportOffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.gonbei774.calisthenicsmemory.ui.screens.CsvDataManagementScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ShareHubScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.LocalFirstDayOfWeekSetting
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        systemDarkMode.value =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val themePrefs = ThemePreferences(this)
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
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    // The dark scrim is used only where the system cannot draw dark icons (API 26).
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b))
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            // Open the database before any screen uses it; failures show a recovery screen.
            var startupState by remember { mutableStateOf<DatabaseStartupState?>(null) }
            LaunchedEffect(Unit) {
                startupState = withContext(Dispatchers.IO) { DatabaseStartupCheck.run(applicationContext) }
            }

            CalisthenicsMemoryTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, trueBlack = currentTheme == AppTheme.AMOLED) {
              CompositionLocalProvider(LocalFirstDayOfWeekSetting provides firstDayOfWeek) {
                when (val state = startupState) {
                    null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    DatabaseStartupState.Ready -> CalisthenicsMemoryApp(
                        currentTheme = currentTheme,
                        onThemeChange = { newTheme ->
                            themePrefs.setTheme(newTheme)
                            currentTheme = newTheme
                        },
                        dynamicColor = dynamicColor,
                        onDynamicColorChange = { enabled ->
                            themePrefs.setDynamicColor(enabled)
                            dynamicColor = enabled
                        },
                        launchRequest = launchRequest.value,
                        onLaunchHandled = { launchRequest.value = null; intent?.removeExtra(EXTRA_TYPE) },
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

    /**
     * Context の言語設定を更新する（全Androidバージョン対応）
     */
}

/**
 * UiMessageを現在の言語の文字列に変換
 * UI層で文字列リソースを取得することで、言語変更に即座に対応
 */
@Composable
fun UiMessage.toMessageString(): String {
    return when (this) {
        is UiMessage.ExerciseAdded -> stringResource(R.string.exercise_added)
        is UiMessage.ExerciseUpdated -> stringResource(R.string.exercise_updated)
        is UiMessage.ExerciseDeleted -> stringResource(R.string.exercise_deleted)
        is UiMessage.ExerciseAlreadyExists -> stringResource(R.string.exercise_already_exists)
        is UiMessage.AlreadyRegistered -> {
            val typeLabel = stringResource(if (type == "Dynamic") R.string.dynamic_label else R.string.isometric_label)
            stringResource(R.string.already_registered_format, name, typeLabel)
        }
        is UiMessage.AlreadyInUse -> {
            val typeLabel = stringResource(if (type == "Dynamic") R.string.dynamic_label else R.string.isometric_label)
            stringResource(R.string.already_in_use_format, name, typeLabel)
        }
        is UiMessage.SetsRecorded -> countText(R.plurals.sets_recorded, count)
        is UiMessage.RecordUpdated -> stringResource(R.string.record_updated)
        is UiMessage.RecordDeleted -> stringResource(R.string.record_deleted)
        is UiMessage.GroupCreated -> stringResource(R.string.group_created)
        is UiMessage.GroupRenamed -> stringResource(R.string.group_renamed)
        is UiMessage.GroupDeleted -> stringResource(R.string.group_deleted)
        is UiMessage.GroupAlreadyExists -> stringResource(R.string.group_already_exists)
        is UiMessage.ExportComplete -> stringResource(
            R.string.export_complete,
            countText(R.plurals.group_count, groupCount),
            countText(R.plurals.exercise_count, exerciseCount),
            countText(R.plurals.set_count, setCount),
        )
        is UiMessage.ImportComplete -> stringResource(
            R.string.import_complete,
            countText(R.plurals.group_count, groupCount),
            countText(R.plurals.exercise_count, exerciseCount),
            countText(R.plurals.set_count, setCount),
        )
        is UiMessage.ExportError -> stringResource(R.string.export_error, errorMessage)
        is UiMessage.ImportError -> stringResource(R.string.import_error, errorMessage)
        is UiMessage.CsvExportSuccess -> stringResource(R.string.csv_export_success, type, countText(R.plurals.count_items, count))
        is UiMessage.CsvTemplateExported -> stringResource(R.string.csv_template_exported, countText(R.plurals.exercise_count, exerciseCount))
        is UiMessage.CsvEmpty -> stringResource(R.string.csv_empty)
        is UiMessage.CsvImportSuccess -> stringResource(R.string.csv_import_success, countText(R.plurals.count_records, successCount))
        is UiMessage.CsvImportPartial -> stringResource(
            R.string.csv_import_partial,
            countText(R.plurals.count_records, successCount),
            countText(R.plurals.csv_error_count, errorCount),
        )
        is UiMessage.BackupSaved -> stringResource(R.string.backup_saved_successfully)
        is UiMessage.BackupFailed -> stringResource(R.string.backup_failed)
        is UiMessage.CopiedToClipboard -> stringResource(R.string.copied_to_clipboard)
        is UiMessage.ProgramDuplicated -> stringResource(R.string.program_duplicated)
        is UiMessage.StarterAdded -> stringResource(R.string.starter_added, name)
        is UiMessage.PrintUnavailable -> stringResource(R.string.print_unavailable)
        is UiMessage.PrintFailed -> stringResource(R.string.print_failed)
        is UiMessage.CommunityShareExportComplete ->
            stringResource(R.string.share_export_complete, exerciseCount, programCount, intervalProgramCount)
        is UiMessage.CommunityShareImportComplete -> {
            val r = report
            stringResource(R.string.share_import_complete, r.exercisesAdded, r.exercisesSkipped, r.programsAdded, r.intervalProgramsAdded)
        }
        is UiMessage.CommunityShareImportError ->
            stringResource(R.string.share_import_error, issue.text(androidx.compose.ui.platform.LocalContext.current))
        is UiMessage.FileTooLarge -> stringResource(R.string.file_too_large, sizeMb, limitMb)
        is UiMessage.WrongFileType -> stringResource(R.string.wrong_file_type, detected, expected)
        is UiMessage.CatalogueAdded -> stringResource(R.string.catalogue_added, name)
        is UiMessage.CatalogueLinked -> stringResource(R.string.catalogue_linked, name)
        is UiMessage.CatalogueNameTaken -> stringResource(R.string.catalogue_name_taken, name)
        is UiMessage.ErrorOccurred -> stringResource(R.string.error_occurred)
    }
}

@Composable
fun CalisthenicsMemoryApp(
    currentTheme: AppTheme = AppTheme.SYSTEM,
    onThemeChange: (AppTheme) -> Unit = {},
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    launchRequest: LaunchRequest? = null,
    onLaunchHandled: () -> Unit = {},
    firstDayOfWeek: java.time.DayOfWeek? = null,
    onFirstDayOfWeekChange: (java.time.DayOfWeek?) -> Unit = {}
) {
    val viewModel: TrainingViewModel = viewModel()
    val context = androidx.compose.ui.platform.LocalContext.current
    var currentScreen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.Home) }
    // Screen.Home shows this destination, so "back to Home" returns to the tab the user came from.
    var primaryDestination by rememberSaveable { mutableStateOf(PrimaryDestination.TODAY) }
    // A day Today asked Progress to show; Progress clears it once shown.
    var progressFocus by remember { mutableStateOf<java.time.LocalDate?>(null) }
    // The Progress tab shown, kept while a screen opened from it is on top.
    var progressPage by rememberSaveable { mutableIntStateOf(0) }
    var progressFocusExercise by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // After a live workout is saved, its summary opens on top of wherever the workout returned.
    var summaryReturn by remember { mutableStateOf<Screen>(Screen.Home) }
    val finishedWorkout by viewModel.finishedWorkout.collectAsState()
    LaunchedEffect(finishedWorkout) {
        val sessionId = finishedWorkout ?: return@LaunchedEffect
        if (currentScreen is Screen.WorkoutSummary) return@LaunchedEffect
        // The save can land before the workout screen has left.
        summaryReturn = currentScreen.workoutExit() ?: currentScreen
        currentScreen = Screen.WorkoutSummary(sessionId)
    }

    // A workout the widget asked for opens only from the home screen, never over a workout under way, and only
    // when its target still exists (this activity is exported, so the request is checked like any input).
    LaunchedEffect(launchRequest) {
        val request = launchRequest ?: return@LaunchedEffect
        if (currentScreen !is Screen.Home) { onLaunchHandled(); return@LaunchedEffect }
        val db = AppDatabase.getDatabase(context)
        val exists = withContext(Dispatchers.IO) {
            when (request.type) {
                TodoTask.TYPE_EXERCISE -> db.exerciseDao().getExerciseById(request.id) != null
                TodoTask.TYPE_PROGRAM -> db.programDao().getProgramById(request.id) != null
                TodoTask.TYPE_INTERVAL -> db.intervalProgramDao().getProgramById(request.id) != null
                MainActivity.TYPE_REST, MainActivity.TYPE_TODAY -> true
                else -> false
            }
        }
        if (exists && currentScreen is Screen.Home) {
            if (request.type == MainActivity.TYPE_TODAY) primaryDestination = PrimaryDestination.TODAY
            else currentScreen = when (request.type) {
                MainActivity.TYPE_REST -> Screen.RestTimer
                TodoTask.TYPE_EXERCISE -> Screen.Workout(exerciseId = request.id, fromToDo = true, fromToday = true)
                TodoTask.TYPE_PROGRAM -> Screen.ProgramExecution(request.id, fromToDo = true, fromToday = true)
                else -> Screen.IntervalExecution(request.id, fromToDo = true, fromToday = true)
            }
        }
        onLaunchHandled()
    }

    // Snackbar message handling
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    // UiMessageを文字列に変換（Composable関数内で実行）
    val messageString = snackbarMessage?.toMessageString()

    LaunchedEffect(snackbarMessage) {
        messageString?.let { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSnackbarMessage()
        }
    }

    // Back for every screen in one place. Handlers inside a screen (dialogs, workout steps) are
    // registered later and still take precedence.
    val backTarget: Screen? = when (val screen = currentScreen) {
        Screen.Home -> null
        Screen.ToDo, Screen.Create, Screen.Settings, Screen.ProgramList, Screen.IntervalList, Screen.Catalogue, Screen.WeeklyReview, Screen.Year, Screen.BodyMap, Screen.BodyWeight, Screen.RestTimer -> Screen.Home
        is Screen.CatalogueChain -> screen.returnTo
        is Screen.ExerciseDetail -> if (screen.fromLibrary) Screen.Create else Screen.Home
        Screen.Licenses, Screen.Backup, Screen.CsvDataManagement, Screen.ShareHub -> Screen.Settings
        Screen.CommunityShareExport -> Screen.ShareHub
        is Screen.Record -> if (screen.fromToDo) Screen.ToDo else Screen.Home
        is Screen.ProgramEdit -> Screen.ProgramList
        is Screen.IntervalEdit -> Screen.IntervalList
        is Screen.Workout, is Screen.ProgramExecution, is Screen.IntervalExecution -> screen.workoutExit()
        is Screen.WorkoutSummary -> summaryReturn
    }
    val goBack: (Screen) -> Unit = { target ->
        when (currentScreen) {
            Screen.Create -> viewModel.saveGroupOrder()
            is Screen.WorkoutSummary -> viewModel.dismissWorkoutSummary()
            else -> Unit
        }
        currentScreen = target
    }
    val screenState = remember { SeekableTransitionState(currentScreen) }
    val screens = rememberTransition(screenState, label = "screen")
    LaunchedEffect(currentScreen) { screenState.animateTo(currentScreen) }
    val backScope = rememberCoroutineScope()
    PredictiveBackHandler(enabled = backTarget != null) { progress ->
        val target = backTarget ?: return@PredictiveBackHandler
        try {
            progress.collect { event -> screenState.seekTo(event.progress, target) }
            goBack(target)
        } catch (e: CancellationException) {
            // The gesture was abandoned: settle back on the screen that is still current.
            backScope.launch { screenState.animateTo(screenState.currentState) }
            throw e
        }
    }

    // The welcome guide: once on first launch, and again from Settings.
    val onboarding = remember { OnboardingPreferences(context) }
    var showWelcome by rememberSaveable { mutableStateOf(!onboarding.isWelcomeSeen()) }
    if (showWelcome) {
        val close: (Screen) -> Unit = { next ->
            onboarding.markWelcomeSeen()
            showWelcome = false
            primaryDestination = PrimaryDestination.TODAY
            currentScreen = next
        }
        WelcomeGuide(onFinish = { close(Screen.Home) }, onAddExercise = { close(Screen.Create) }, onOpenCatalogue = { close(Screen.Catalogue) }, onPlace = { viewModel.addPlacedSteps(it) })
        return
    }

    // After a crash, the kept report is offered once (never over the welcome guide).
    CrashReportOffer()

    // After an update: what changed, once, over Home and never over a crash report; and again from Settings.
    val lastSeenVersion = rememberSaveable { mutableStateOf(onboarding.lastSeenVersionName()) }.value
    var whatsNew by rememberSaveable {
        mutableIntStateOf(
            when {
                !onboarding.isWhatsNewDue() -> WHATS_NEW_NONE
                ReleaseTour.entriesFor(lastSeenVersion, BuildConfig.VERSION_NAME).isNotEmpty() -> WHATS_NEW_TOUR_UPDATE
                else -> WHATS_NEW_UPDATE
            }
        )
    }
    val crashReportsClear by produceState(false) { value = withContext(Dispatchers.IO) { CrashReports.forApp(context).pending().isEmpty() } }
    val afterUpdate = whatsNew == WHATS_NEW_UPDATE || whatsNew == WHATS_NEW_TOUR_UPDATE
    // The release tour: full screen, in place of the sheet when the update brings pages of its own; from the sheet it shows the installed version's pages again.
    if (whatsNew == WHATS_NEW_TOUR_SETTINGS || (whatsNew == WHATS_NEW_TOUR_UPDATE && currentScreen is Screen.Home && crashReportsClear)) {
        val pages = if (whatsNew == WHATS_NEW_TOUR_SETTINGS) ReleaseTour.entriesOf(BuildConfig.VERSION_NAME) else ReleaseTour.entriesFor(lastSeenVersion, BuildConfig.VERSION_NAME)
        ReleaseTourScreen(
            pages = pages,
            onClose = {
                if (afterUpdate) onboarding.markWhatsNewSeen()
                whatsNew = WHATS_NEW_NONE
            },
            onAllChanges = {
                if (afterUpdate) onboarding.markWhatsNewSeen()
                whatsNew = WHATS_NEW_SETTINGS
            },
        )
        return
    }
    if (whatsNew == WHATS_NEW_SETTINGS || (whatsNew == WHATS_NEW_UPDATE && currentScreen is Screen.Home && crashReportsClear)) {
        WhatsNewSheet(
            lastSeenVersion = lastSeenVersion,
            celebrate = whatsNew == WHATS_NEW_UPDATE,
            onDismiss = {
                if (whatsNew == WHATS_NEW_UPDATE) onboarding.markWhatsNewSeen()
                whatsNew = WHATS_NEW_NONE
            },
            onOpenTour = if (ReleaseTour.entriesOf(BuildConfig.VERSION_NAME).isEmpty()) null else {
                {
                    if (whatsNew == WHATS_NEW_UPDATE) onboarding.markWhatsNewSeen()
                    whatsNew = WHATS_NEW_TOUR_SETTINGS
                }
            },
        )
    }

    val showPrimaryNavigation = currentScreen is Screen.Home

    // Android 13+ blocks notifications until allowed. The workout timer shows one, so the app
    // asks once, when the first workout opens, where the reason is clear.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(currentScreen) {
        val inWorkout = currentScreen is Screen.Workout || currentScreen is Screen.ProgramExecution || currentScreen is Screen.IntervalExecution
        if (inWorkout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !onboarding.isNotificationAsked() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            onboarding.markNotificationAsked()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Screens keep their saved state, such as a list's scroll position, while they are on the way
    // back: returning from a chain shows the catalogue where it was left. Opening a screen afresh,
    // or leaving it by going back, clears what it had saved.
    val screenStates = rememberSaveableStateHolder()
    val keptScreens = remember { mutableMapOf<String, Int>() }
    val lastScreen = remember { arrayOfNulls<Screen>(1) }
    lastScreen[0]?.let { previous ->
        if (previous != currentScreen) {
            val forward = currentScreen.depth() >= previous.depth()
            val newKey = currentScreen.stateKey()
            val stale = keptScreens.filter { (key, depth) ->
                if (forward) depth >= currentScreen.depth() else depth > currentScreen.depth() && key != newKey
            }.keys
            stale.forEach { key ->
                screenStates.removeState(key)
                keptScreens.remove(key)
            }
        }
    }
    lastScreen[0] = currentScreen
    Scaffold(
        // Insets are applied below, top and sides only, so the bottom stays unconsumed for the
        // navigation bar and each screen's own bottom padding.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                // Above the keyboard or the system bar, and above the navigation bar on the home
                // screens while it shows.
                modifier = Modifier.padding(
                    bottom = screenBottomPadding() +
                        if (showPrimaryNavigation && !keyboardVisible()) PrimaryNavigationBarHeight else 0.dp
                )
            )
        }
    ) { paddingValues ->
        // The bottom is left to each screen: the home screens end with the navigation bar, other
        // screens clear the system bar, or the keyboard while it is open (#280). Nothing resizes when
        // a screen opens, so a pushed screen only slides in; it does not also shift as the bar leaves.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        ) {
            // The screen being left keeps its own state while it animates out, so each branch reads
            // `screen`, never `currentScreen`. The transition is seekable, so the back gesture can
            // drag the slide and let go to finish or cancel it.
            // Shared elements (a chain's name gliding into its screen) ride on the same transition.
            SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            screens.AnimatedContent(
                transitionSpec = { screenTransition(forward = targetState.depth() >= initialState.depth()) },
                modifier = Modifier.fillMaxSize(),
            ) { screen ->
                CompositionLocalProvider(LocalScreenAnimationScope provides this) {
                keptScreens[screen.stateKey()] = screen.depth()
                screenStates.SaveableStateProvider(screen.stateKey()) {
                Box(
                    (if (screen is Screen.Home) Modifier.fillMaxSize().keyboardInsets() else Modifier.fillMaxSize().screenBottomInsets())
                        .ignoreInputWhileLeaving(this@AnimatedContent)
                ) {
                when (screen) {
                    is Screen.Home -> Column(Modifier.fillMaxSize()) {
                        BackHandler(enabled = primaryDestination != PrimaryDestination.TODAY) {
                            primaryDestination = PrimaryDestination.TODAY
                        }
                        Box(Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = primaryDestination,
                            transitionSpec = { tabTransition() },
                            label = "primary destination",
                        ) { destination ->
                            screenStates.SaveableStateProvider("tab-${destination.name}") {
                            when (destination) {
                                PrimaryDestination.TODAY -> TodayScreen(
                                    viewModel = viewModel,
                                    onStartWorkout = { currentScreen = Screen.Workout(fromToday = true) },
                                    onStartProgram = { currentScreen = Screen.ProgramList },
                                    onStartInterval = { currentScreen = Screen.IntervalList },
                                    onLogPast = { currentScreen = Screen.Record() },
                                    onStartExercise = { id, target -> currentScreen = Screen.Workout(exerciseId = id, fromToday = true, suggestedTarget = target) },
                                    onOpenChain = { chainId -> currentScreen = Screen.CatalogueChain(chainId, fromHome = true) },
                                    onOpenWeeklyReview = { currentScreen = Screen.WeeklyReview },
                                    onResume = { workout ->
                                        currentScreen = when (workout) {
                                            // The single-workout screen offers its checkpoint whenever it opens.
                                            is ResumableWorkout.Single -> Screen.Workout(fromToday = true)
                                            is ResumableWorkout.Program -> Screen.ProgramExecution(
                                                workout.programId,
                                                resumeSavedState = workout.savedByUser,
                                                fromToday = true
                                            )
                                            is ResumableWorkout.Interval -> Screen.IntervalExecution(workout.programId, fromToday = true)
                                        }
                                    },
                                    onOpenTask = { task ->
                                        currentScreen = when (task.type) {
                                            TodoTask.TYPE_EXERCISE ->
                                                Screen.Workout(exerciseId = task.referenceId, fromToDo = true, fromToday = true)
                                            TodoTask.TYPE_PROGRAM ->
                                                Screen.ProgramExecution(task.referenceId, fromToDo = true, fromToday = true)
                                            TodoTask.TYPE_INTERVAL ->
                                                Screen.IntervalExecution(task.referenceId, fromToDo = true, fromToday = true)
                                            // A group needs an exercise chosen first, which the To Do screen offers.
                                            else -> Screen.ToDo
                                        }
                                    },
                                    onOpenToDo = { currentScreen = Screen.ToDo },
                                    onOpenHistory = { primaryDestination = PrimaryDestination.PROGRESS },
                                    onOpenSettings = { currentScreen = Screen.Settings },
                                    onOpenDay = { day ->
                                        progressFocus = day
                                        primaryDestination = PrimaryDestination.PROGRESS
                                    }
                                )
                                PrimaryDestination.CLIMB -> ClimbScreen(
                                    viewModel = viewModel,
                                    onOpenChain = { chainId -> currentScreen = Screen.CatalogueChain(chainId, fromHome = true) },
                                    onOpenCatalogue = { currentScreen = Screen.Catalogue },
                                    // A target's exercise opens on its own page.
                                    onOpenExercise = { id -> currentScreen = Screen.ExerciseDetail(id) },
                                )
                                PrimaryDestination.PROGRESS -> ViewScreen(
                                    viewModel = viewModel,
                                    focusDate = progressFocus,
                                    onFocusShown = { progressFocus = null },
                                    page = progressPage,
                                    onPageChange = { progressPage = it },
                                    focusExerciseId = progressFocusExercise,
                                    onFocusExerciseShown = { progressFocusExercise = null },
                                    onOpenBodyMap = { currentScreen = Screen.BodyMap },
                                    onOpenBodyWeight = { currentScreen = Screen.BodyWeight },
                                    onOpenWeeklyReview = { currentScreen = Screen.WeeklyReview },
                                    onOpenYear = { currentScreen = Screen.Year },
                                    onOpenLibrary = { currentScreen = Screen.Create },
                                    onOpenExercise = { id -> currentScreen = Screen.ExerciseDetail(id) },
                                )
                                PrimaryDestination.LIBRARY -> LibraryScreen(
                                    viewModel = viewModel,
                                    onOpenExercises = { currentScreen = Screen.Create },
                                    onOpenPrograms = { currentScreen = Screen.ProgramList },
                                    onOpenIntervals = { currentScreen = Screen.IntervalList },
                                    onOpenToDo = { currentScreen = Screen.ToDo },
                                    onOpenCatalogue = { currentScreen = Screen.Catalogue },
                                    onOpenSettings = { currentScreen = Screen.Settings }
                                )
                            }
                            }
                        }
                        }
                        // The navigation bar belongs to the home screens and slides with them. It steps
                        // aside while the keyboard is open, where it would only take room from the
                        // field being typed in.
                        if (!keyboardVisible()) {
                            PrimaryNavigationBar(
                                selected = primaryDestination,
                                onSelect = { primaryDestination = it }
                            )
                        }
                    }
                    is Screen.ToDo -> {
                        ToDoScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onNavigateToRecord = { exerciseId ->
                                currentScreen = Screen.Record(exerciseId = exerciseId, fromToDo = true)
                            },
                            onNavigateToWorkout = { exerciseId ->
                                currentScreen = Screen.Workout(exerciseId = exerciseId, fromToDo = true)
                            },
                            onNavigateToProgramPreview = { programId ->
                                currentScreen = Screen.ProgramExecution(programId = programId, fromToDo = true)
                            },
                            onNavigateToIntervalPreview = { programId ->
                                currentScreen = Screen.IntervalExecution(programId = programId, fromToDo = true)
                            }
                        )
                    }
                    is Screen.Create -> {
                        CreateScreen(
                            viewModel = viewModel,
                            onOpenExercise = { id -> currentScreen = Screen.ExerciseDetail(id, fromLibrary = true) },
                            onNavigateBack = {
                                viewModel.saveGroupOrder()
                                currentScreen = Screen.Home
                            }
                        )
                    }
                    is Screen.Settings -> {
                        SettingsScreenNew(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onNavigateToLicenses = { currentScreen = Screen.Licenses },
                            onOpenWelcomeGuide = { showWelcome = true },
                            onOpenWhatsNew = { whatsNew = WHATS_NEW_SETTINGS },
                            onNavigateToBackup = { currentScreen = Screen.Backup },
                            onNavigateToCsvDataManagement = { currentScreen = Screen.CsvDataManagement },
                            onNavigateToShareHub = { currentScreen = Screen.ShareHub },
                            currentTheme = currentTheme,
                            onThemeChange = onThemeChange,
                            dynamicColor = dynamicColor,
                            onDynamicColorChange = onDynamicColorChange,
                            firstDayOfWeek = firstDayOfWeek,
                            onFirstDayOfWeekChange = onFirstDayOfWeekChange
                        )
                    }
                    is Screen.Licenses -> {
                        LicensesScreen(
                            onNavigateBack = { currentScreen = Screen.Settings }
                        )
                    }
                    is Screen.Record -> {
                        val recordScreen = screen
                        val backDestination = if (recordScreen.fromToDo) Screen.ToDo else Screen.Home
                        RecordScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = backDestination },
                            onOpenLibrary = { currentScreen = Screen.Create },
                            initialExerciseId = recordScreen.exerciseId,
                            fromToDo = recordScreen.fromToDo
                        )
                    }
                    is Screen.Workout -> {
                        val workoutScreen = screen
                        val backDestination = screen.workoutExit()!!
                        WorkoutScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = backDestination },
                            initialExerciseId = workoutScreen.exerciseId,
                            fromToDo = workoutScreen.fromToDo,
                            suggestedTarget = workoutScreen.suggestedTarget
                        )
                    }
                    is Screen.Catalogue -> {
                        CatalogueScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onOpenChain = { chainId -> currentScreen = Screen.CatalogueChain(chainId) }
                        )
                    }
                    is Screen.WeeklyReview -> {
                        WeeklyReviewScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onOpenChain = { chainId -> currentScreen = Screen.CatalogueChain(chainId, fromReview = true) },
                        )
                    }
                    is Screen.Year -> {
                        YearScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onOpenDay = { day ->
                                progressFocus = day
                                primaryDestination = PrimaryDestination.PROGRESS
                                currentScreen = Screen.Home
                            },
                        )
                    }
                    is Screen.BodyMap -> {
                        BodyMapScreen(viewModel = viewModel, onNavigateBack = { currentScreen = Screen.Home })
                    }
                    is Screen.RestTimer -> {
                        RestTimerScreen(onClose = { currentScreen = Screen.Home })
                    }
                    is Screen.BodyWeight -> {
                        BodyWeightScreen(viewModel = viewModel, onNavigateBack = { currentScreen = Screen.Home })
                    }
                    is Screen.ExerciseDetail -> {
                        ExerciseScreen(
                            viewModel = viewModel,
                            exerciseId = screen.exerciseId,
                            onNavigateBack = { currentScreen = if (screen.fromLibrary) Screen.Create else Screen.Home },
                            onStart = { id -> currentScreen = Screen.Workout(exerciseId = id, fromToday = true) },
                            onOpenChain = { chainId -> currentScreen = Screen.CatalogueChain(chainId, fromHome = true) },
                            onOpenGraph = { id ->
                                progressFocusExercise = id
                                progressPage = 2
                                primaryDestination = PrimaryDestination.PROGRESS
                                currentScreen = Screen.Home
                            },
                        )
                    }
                    is Screen.CatalogueChain -> {
                        CatalogueChainScreen(
                            viewModel = viewModel,
                            chainId = screen.chainId,
                            onNavigateBack = { currentScreen = screen.returnTo }
                        )
                    }
                    is Screen.ProgramList -> {
                        ProgramListScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onNavigateToEdit = { programId -> currentScreen = Screen.ProgramEdit(programId) },
                            onNavigateToExecute = { programId ->
                                currentScreen = Screen.ProgramExecution(programId)
                            },
                            onNavigateToResume = { programId ->
                                currentScreen = Screen.ProgramExecution(programId, resumeSavedState = true)
                            }
                        )
                    }
                    is Screen.ProgramEdit -> {
                        val editScreen = screen
                        ProgramEditScreen(
                            viewModel = viewModel,
                            programId = editScreen.programId,
                            onNavigateBack = { currentScreen = Screen.ProgramList },
                            onSaved = { currentScreen = Screen.ProgramList }
                        )
                    }
                    is Screen.ProgramExecution -> {
                        val execScreen = screen
                        val backDestination = screen.workoutExit()!!
                        ProgramExecutionScreen(
                            viewModel = viewModel,
                            programId = execScreen.programId,
                            resumeSavedState = execScreen.resumeSavedState,
                            onNavigateBack = { currentScreen = backDestination },
                            onComplete = {
                                if (execScreen.fromToDo) {
                                    viewModel.completeTodoTaskByReference(TodoTask.TYPE_PROGRAM, execScreen.programId)
                                }
                                currentScreen = backDestination
                            }
                        )
                    }
                    is Screen.IntervalList -> {
                        IntervalListScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Home },
                            onNavigateToEdit = { programId -> currentScreen = Screen.IntervalEdit(programId) },
                            onNavigateToExecute = { programId ->
                                currentScreen = Screen.IntervalExecution(programId)
                            }
                        )
                    }
                    is Screen.IntervalEdit -> {
                        val editScreen = screen
                        IntervalEditScreen(
                            viewModel = viewModel,
                            programId = editScreen.programId,
                            onNavigateBack = { currentScreen = Screen.IntervalList },
                            onSaved = { currentScreen = Screen.IntervalList }
                        )
                    }
                    is Screen.IntervalExecution -> {
                        val execScreen = screen
                        val backDestination = screen.workoutExit()!!
                        IntervalExecutionScreen(
                            viewModel = viewModel,
                            programId = execScreen.programId,
                            onNavigateBack = { currentScreen = backDestination },
                            onComplete = {
                                if (execScreen.fromToDo) {
                                    viewModel.completeTodoTaskByReference(TodoTask.TYPE_INTERVAL, execScreen.programId)
                                }
                                currentScreen = backDestination
                            }
                        )
                    }
                    is Screen.CommunityShareExport -> {
                        CommunityShareExportScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.ShareHub }
                        )
                    }
                    is Screen.Backup -> {
                        BackupScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Settings }
                        )
                    }
                    is Screen.CsvDataManagement -> {
                        CsvDataManagementScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Settings }
                        )
                    }
                    is Screen.ShareHub -> {
                        ShareHubScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = Screen.Settings },
                            onNavigateToCommunityShareExport = { currentScreen = Screen.CommunityShareExport }
                        )
                    }
                    is Screen.WorkoutSummary -> {
                        val finish = {
                            viewModel.dismissWorkoutSummary()
                            currentScreen = summaryReturn
                        }
                        WorkoutSummaryScreen(viewModel = viewModel, sessionId = screen.sessionId, onDone = finish)
                    }
                }
                }
                }
                }
            }
            }
            }
        }
    }
}

sealed class Screen {
    object Home : Screen()
    object ToDo : Screen()
    object Create : Screen()
    object Settings : Screen()
    object Licenses : Screen()
    object WeeklyReview : Screen()
    object Year : Screen()
    object BodyMap : Screen()
    object BodyWeight : Screen()
    object RestTimer : Screen()
    data class Record(val exerciseId: Long? = null, val fromToDo: Boolean = false) : Screen()
    // fromToday: opened from the Today destination, so back returns there.
    // suggestedTarget: sets and value from Today's suggestion, which the settings step starts at.
    data class Workout(
        val exerciseId: Long? = null,
        val fromToDo: Boolean = false,
        val fromToday: Boolean = false,
        val suggestedTarget: Standard? = null
    ) : Screen()
    object ProgramList : Screen()
    data class ProgramEdit(val programId: Long?) : Screen()
    data class ProgramExecution(
        val programId: Long,
        val resumeSavedState: Boolean = false,
        val fromToDo: Boolean = false,
        val fromToday: Boolean = false
    ) : Screen()
    object IntervalList : Screen()
    data class IntervalEdit(val programId: Long?) : Screen()
    data class IntervalExecution(val programId: Long, val fromToDo: Boolean = false, val fromToday: Boolean = false) : Screen()
    object CommunityShareExport : Screen()
    object Backup : Screen()
    object CsvDataManagement : Screen()
    object ShareHub : Screen()
    data class WorkoutSummary(val sessionId: Long) : Screen()
    object Catalogue : Screen()
    // fromHome: opened from Today or Progressions, so back returns there.
    // fromHome: opened from Today or Progress; fromReview: opened from the weekly review.
    data class ExerciseDetail(val exerciseId: Long, val fromLibrary: Boolean = false) : Screen()
    data class CatalogueChain(val chainId: String, val fromHome: Boolean = false, val fromReview: Boolean = false) : Screen() {
        val returnTo: Screen get() = when {
            fromReview -> WeeklyReview
            fromHome -> Home
            else -> Catalogue
        }
    }
}

/** Where a workout screen goes when it ends or the user leaves it; null for other screens. */
internal fun Screen.workoutExit(): Screen? = when (this) {
    is Screen.Workout -> if (fromToDo && !fromToday) Screen.ToDo else Screen.Home
    is Screen.ProgramExecution -> when {
        fromToday -> Screen.Home
        fromToDo -> Screen.ToDo
        else -> Screen.ProgramList
    }
    is Screen.IntervalExecution -> when {
        fromToday -> Screen.Home
        fromToDo -> Screen.ToDo
        else -> Screen.IntervalList
    }
    else -> null
}

private val ScreenSaver = mapSaver(
    save = { screen: Screen ->
        buildMap {
            when (screen) {
                Screen.Home -> put("type", "Home")
                Screen.ToDo -> put("type", "ToDo")
                Screen.Create -> put("type", "Create")
                Screen.Settings -> put("type", "Settings")
                Screen.Licenses -> put("type", "Licenses")
                Screen.WeeklyReview -> put("type", "WeeklyReview")
                Screen.Year -> put("type", "Year")
                Screen.BodyMap -> put("type", "BodyMap")
                Screen.BodyWeight -> put("type", "BodyWeight")
                Screen.RestTimer -> put("type", "RestTimer")
                Screen.ProgramList -> put("type", "ProgramList")
                Screen.IntervalList -> put("type", "IntervalList")
                is Screen.Record -> {
                    put("type", "Record")
                    put("exerciseId", screen.exerciseId ?: -1L)
                    put("fromToDo", screen.fromToDo)
                }
                is Screen.Workout -> {
                    put("type", "Workout")
                    put("exerciseId", screen.exerciseId ?: -1L)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                    put("suggestedSets", screen.suggestedTarget?.sets ?: -1)
                    put("suggestedValue", screen.suggestedTarget?.value ?: -1)
                }
                is Screen.ProgramEdit -> {
                    put("type", "ProgramEdit")
                    put("programId", screen.programId ?: -1L)
                }
                is Screen.ProgramExecution -> {
                    put("type", "ProgramExecution")
                    put("programId", screen.programId)
                    put("resumeSavedState", screen.resumeSavedState)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                }
                is Screen.IntervalEdit -> {
                    put("type", "IntervalEdit")
                    put("programId", screen.programId ?: -1L)
                }
                is Screen.IntervalExecution -> {
                    put("type", "IntervalExecution")
                    put("programId", screen.programId)
                    put("fromToDo", screen.fromToDo)
                    put("fromToday", screen.fromToday)
                }
                Screen.CommunityShareExport -> put("type", "CommunityShareExport")
                Screen.Backup -> put("type", "Backup")
                Screen.CsvDataManagement -> put("type", "CsvDataManagement")
                Screen.ShareHub -> put("type", "ShareHub")
                is Screen.WorkoutSummary -> {
                    put("type", "WorkoutSummary")
                    put("sessionId", screen.sessionId)
                }
                Screen.Catalogue -> put("type", "Catalogue")
                is Screen.ExerciseDetail -> {
                    put("type", "ExerciseDetail")
                    put("exerciseId", screen.exerciseId)
                    put("fromLibrary", screen.fromLibrary)
                }
                is Screen.CatalogueChain -> {
                    put("type", "CatalogueChain")
                    put("chainId", screen.chainId)
                    put("fromHome", screen.fromHome)
                    put("fromReview", screen.fromReview)
                }
            }
        }
    },
    restore = { map ->
        when (map["type"] as String) {
            "ToDo" -> Screen.ToDo
            "Create" -> Screen.Create
            "Settings" -> Screen.Settings
            "Licenses" -> Screen.Licenses
            "WeeklyReview" -> Screen.WeeklyReview
            "Year" -> Screen.Year
            "BodyMap" -> Screen.BodyMap
            "BodyWeight" -> Screen.BodyWeight
            "RestTimer" -> Screen.RestTimer
            "ProgramList" -> Screen.ProgramList
            "IntervalList" -> Screen.IntervalList
            "Record" -> Screen.Record(
                exerciseId = (map["exerciseId"] as Long).takeIf { it != -1L },
                fromToDo = map["fromToDo"] as Boolean
            )
            "Workout" -> Screen.Workout(
                exerciseId = (map["exerciseId"] as Long).takeIf { it != -1L },
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false,
                suggestedTarget = (map["suggestedSets"] as? Int)?.takeIf { it > 0 }?.let { sets ->
                    (map["suggestedValue"] as? Int)?.takeIf { it > 0 }?.let { Standard(sets, it) }
                }
            )
            "ProgramEdit" -> Screen.ProgramEdit(
                programId = (map["programId"] as Long).takeIf { it != -1L }
            )
            "ProgramExecution" -> Screen.ProgramExecution(
                programId = map["programId"] as Long,
                resumeSavedState = map["resumeSavedState"] as Boolean,
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false
            )
            "IntervalEdit" -> Screen.IntervalEdit(
                programId = (map["programId"] as Long).takeIf { it != -1L }
            )
            "IntervalExecution" -> Screen.IntervalExecution(
                programId = map["programId"] as Long,
                fromToDo = map["fromToDo"] as Boolean,
                fromToday = map["fromToday"] as? Boolean ?: false
            )
            "CommunityShareExport" -> Screen.CommunityShareExport
            "Backup" -> Screen.Backup
            "CsvDataManagement" -> Screen.CsvDataManagement
            "ShareHub" -> Screen.ShareHub
            "WorkoutSummary" -> Screen.WorkoutSummary(map["sessionId"] as Long)
            "Catalogue" -> Screen.Catalogue
            "ExerciseDetail" -> Screen.ExerciseDetail(map["exerciseId"] as Long, map["fromLibrary"] as? Boolean ?: false)
            "CatalogueChain" -> Screen.CatalogueChain(
                map["chainId"] as String,
                fromHome = map["fromHome"] as? Boolean ?: false,
                fromReview = map["fromReview"] as? Boolean ?: false,
            )
            else -> Screen.Home
        }
    }
)

private const val WHATS_NEW_NONE = 0
private const val WHATS_NEW_UPDATE = 1
private const val WHATS_NEW_SETTINGS = 2
private const val WHATS_NEW_TOUR_UPDATE = 3
private const val WHATS_NEW_TOUR_SETTINGS = 4

/** A To Do type and the id of its target, as the widget sends them. */
data class LaunchRequest(val type: String, val id: Long)
