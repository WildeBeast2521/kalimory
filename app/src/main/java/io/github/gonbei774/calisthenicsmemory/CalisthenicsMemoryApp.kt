package io.github.gonbei774.calisthenicsmemory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.data.ThemePreferences
import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncHistorySection
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncEngine
import io.github.gonbei774.calisthenicsmemory.ui.navigation.forgetsWorkoutOrigin
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import io.github.gonbei774.calisthenicsmemory.ui.theme.ProvideListEntrance
import io.github.gonbei774.calisthenicsmemory.ui.navigation.workoutOrigin
import io.github.gonbei774.calisthenicsmemory.ui.navigation.sharedAcross
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutBackdrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.ui.navigation.SplitPageMaxWidth
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PageMaxWidth
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.StartPickerSheet
import io.github.gonbei774.calisthenicsmemory.ui.screens.exercise.ExerciseScreen
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryNavigationBarHeight
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LeaveGuard
import io.github.gonbei774.calisthenicsmemory.ui.navigation.ListDetailSceneStrategy
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalLeaveGuard
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryRail
import io.github.gonbei774.calisthenicsmemory.ui.navigation.isImmersive
import io.github.gonbei774.calisthenicsmemory.ui.navigation.pageColumn
import io.github.gonbei774.calisthenicsmemory.ui.navigation.paneMetadata
import io.github.gonbei774.calisthenicsmemory.ui.navigation.showsRail
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardVisible
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomPadding
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalSharedTransitionScope
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalScreenAnimationScope
import androidx.compose.animation.SharedTransitionLayout
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.OnboardingPreferences
import androidx.compose.runtime.produceState
import io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding.ReleaseTourScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.whatsnew.WhatsNewSheet
import io.github.gonbei774.calisthenicsmemory.data.ReleaseTour
import io.github.gonbei774.calisthenicsmemory.data.CrashReports
import io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding.WelcomeGuide
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryShell
import io.github.gonbei774.calisthenicsmemory.ui.navigation.WidthClass
import io.github.gonbei774.calisthenicsmemory.ui.navigation.rememberWidthClass
import io.github.gonbei774.calisthenicsmemory.ui.navigation.startActions
import io.github.gonbei774.calisthenicsmemory.ui.navigation.stateKey
import io.github.gonbei774.calisthenicsmemory.ui.navigation.ignoreInputWhileLeaving
import io.github.gonbei774.calisthenicsmemory.ui.navigation.screenTransition
import io.github.gonbei774.calisthenicsmemory.ui.navigation.tabTransition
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
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseHost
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
import io.github.gonbei774.calisthenicsmemory.ui.screens.CrashReportOffer
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.gonbei774.calisthenicsmemory.ui.screens.CsvDataManagementScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.ShareHubScreen
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSync
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSyncViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.FolderSyncApplyGuard
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalFolderSyncApplyGuard
import io.github.gonbei774.calisthenicsmemory.ui.screens.FolderSyncEffects
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProfileSyncSection

@Composable
fun CalisthenicsMemoryApp(
    currentTheme: AppTheme = AppTheme.SYSTEM,
    onThemeChange: (AppTheme) -> Unit = {},
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    launchRequest: LaunchRequest? = null,
    onLaunchHandled: () -> Unit = {},
    firstDayOfWeek: DayOfWeek? = null,
    onFirstDayOfWeekChange: (DayOfWeek?) -> Unit = {},
    // The feature becomes available when the sync engine is supplied.
    folderSync: FolderSync? = null,
) {
    val syncApplyGuard = remember(folderSync) { folderSync?.let { FolderSyncApplyGuard() } }
    CompositionLocalProvider(LocalFolderSyncApplyGuard provides syncApplyGuard) {
        AppContent(
            currentTheme, onThemeChange, dynamicColor, onDynamicColorChange, launchRequest,
            onLaunchHandled, firstDayOfWeek, onFirstDayOfWeekChange, folderSync,
        )
    }
}

@Composable
private fun AppContent(
    currentTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    launchRequest: LaunchRequest?,
    onLaunchHandled: () -> Unit,
    firstDayOfWeek: DayOfWeek?,
    onFirstDayOfWeekChange: (DayOfWeek?) -> Unit,
    folderSync: FolderSync?,
) {
    val viewModel: TrainingViewModel = viewModel()
    val context = LocalContext.current
    var currentScreen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.Home) }
    // Screen.Home shows this destination, so "back to Home" returns to the tab the user came from.
    var primaryDestination by rememberSaveable { mutableStateOf(PrimaryDestination.TODAY) }
    // A day Today asked Progress to show; Progress clears it once shown.
    var progressFocus by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    // The Progress tab shown, kept while a screen opened from it is on top.
    var progressPage by rememberSaveable { mutableIntStateOf(0) }
    var progressFocusExercise by rememberSaveable { mutableStateOf<Long?>(null) }
    // Set by an exercise's own Edit so the list opens that exercise's editor.
    var editExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val appScope = rememberCoroutineScope()
    val syncController = if (folderSync == null) null else {
        val syncViewModel: FolderSyncViewModel = viewModel()
        remember(syncViewModel, folderSync) { syncViewModel.controllerFor(folderSync) }
    }
    val syncApplyGuard = LocalFolderSyncApplyGuard.current
    // Synced data brings shared settings with it, which are otherwise read once.
    if (folderSync is SyncEngine) {
        val applied by folderSync.applied.collectAsState()
        LaunchedEffect(applied) {
            if (applied > 0) {
                viewModel.reloadSettings()
                onFirstDayOfWeekChange(ThemePreferences(context).getFirstDayOfWeek())
            }
        }
    }
    if (syncController != null && syncApplyGuard != null) {
        FolderSyncEffects(syncController, snackbarHostState) {
            !syncApplyGuard.isBlocked && when (currentScreen) {
                is Screen.Workout, is Screen.ProgramExecution, is Screen.IntervalExecution,
                is Screen.ProgramEdit, is Screen.IntervalEdit, is Screen.Record,
                Screen.Create, Screen.BodyWeight, Screen.RestTimer -> false
                else -> true
            }
        }
    }

    // After a live workout is saved, its summary opens on top of wherever the workout returned.
    var backupNow by rememberSaveable { mutableStateOf(false) }
    var summaryReturn by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.Home) }
    val finishedWorkout by viewModel.finishedWorkout.collectAsState()
    LaunchedEffect(finishedWorkout) {
        val sessionId = finishedWorkout ?: return@LaunchedEffect
        if (currentScreen is Screen.WorkoutSummary) return@LaunchedEffect
        // The save can land before the workout screen has left.
        summaryReturn = currentScreen.workoutExit() ?: currentScreen
        currentScreen = Screen.WorkoutSummary(sessionId)
    }

    // The rail, its Start button and the widget leave an editor only after its question about unsaved input.
    val leaveGuard = remember { LeaveGuard() }

    // A workout the widget asked for never opens over a workout or a rest under way, and only
    // when its target still exists (this activity is exported, so the request is checked like any input).
    LaunchedEffect(launchRequest) {
        val request = launchRequest ?: return@LaunchedEffect
        fun busy() = currentScreen.isWorkout() || currentScreen is Screen.RestTimer
        if (busy()) { onLaunchHandled(); return@LaunchedEffect }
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
        if (exists && !busy()) leaveGuard.leave {
            if (currentScreen is Screen.WorkoutSummary) viewModel.dismissWorkoutSummary()
            if (request.type == MainActivity.TYPE_TODAY) primaryDestination = PrimaryDestination.TODAY
            currentScreen = when (request.type) {
                MainActivity.TYPE_TODAY -> Screen.Home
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
    fun parentOf(screen: Screen): Screen? = when (screen) {
        Screen.Home -> null
        Screen.ToDo, Screen.Create, Screen.Settings, Screen.ProgramList, Screen.IntervalList, Screen.Catalogue, Screen.WeeklyReview, Screen.Year, Screen.BodyWeight, Screen.RestTimer -> Screen.Home
        is Screen.CatalogueChain -> screen.returnTo
        is Screen.BodyMap -> if (screen.fromReview) Screen.WeeklyReview else Screen.Home
        is Screen.ExerciseDetail -> if (screen.fromLibrary) Screen.Create else Screen.Home
        Screen.Licenses, Screen.Backup, Screen.CsvDataManagement, Screen.ShareHub -> Screen.Settings
        Screen.CommunityShareExport -> Screen.ShareHub
        is Screen.Record -> if (screen.fromToDo) Screen.ToDo else Screen.Home
        is Screen.ProgramEdit -> Screen.ProgramList
        is Screen.IntervalEdit -> Screen.IntervalList
        is Screen.Workout, is Screen.ProgramExecution, is Screen.IntervalExecution -> screen.workoutExit()
        is Screen.WorkoutSummary -> summaryReturn
    }
    val backTarget = parentOf(currentScreen)
    // Navigation 3 shows the stack: the chain of parents above Home, so going back is always one step up.
    val backStack = remember(currentScreen, summaryReturn) {
        buildList<Screen> {
            var next: Screen? = currentScreen
            while (next != null && size < 8 && next !in this) { add(0, next); next = parentOf(next) }
        }
    }
    // The rail and the Start menu can leave the exercise list without going back through it.
    LaunchedEffect(backStack) { if (Screen.Create !in backStack) viewModel.saveGroupOrder() }
    val goBack: (Screen) -> Unit = { target ->
        when (currentScreen) {
            Screen.Create -> viewModel.saveGroupOrder()
            is Screen.WorkoutSummary -> viewModel.dismissWorkoutSummary()
            else -> Unit
        }
        currentScreen = target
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
        // Opened again from Settings, Back returns there instead of leaving the app.
        BackHandler(enabled = onboarding.isWelcomeSeen()) { showWelcome = false }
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
        val inWorkout = currentScreen.isWorkout()
        if (inWorkout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !onboarding.isNotificationAsked() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            onboarding.markNotificationAsked()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // A phone turns only during a workout or the rest timer; a tablet turns everywhere. The manifest handles the turn
    // without recreating the activity, so a running set, its clock and an open value survive it.
    val smallestWidth = LocalConfiguration.current.smallestScreenWidthDp
    val orientation = screenOrientationFor(currentScreen.isWorkout() || currentScreen == Screen.RestTimer || currentScreen is Screen.WorkoutSummary, smallestWidth)
    LaunchedEffect(orientation) { context.findActivity()?.requestedOrientation = orientation }

    // Navigation 3 keeps each screen's saved state, such as a list's scroll position, while it is under
    // another; the tabs of Home keep theirs here.
    val screenStates = rememberSaveableStateHolder()
    // Start opens a list to pick from; with nothing to pick yet, the screen that makes one.
    val programs by viewModel.programs.collectAsState()
    val intervalPrograms by viewModel.intervalPrograms.collectAsState()
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    val pickProgram = { if (programs.isEmpty()) currentScreen = Screen.ProgramList else picking = "program" }
    val pickInterval = { if (intervalPrograms.isEmpty()) currentScreen = Screen.IntervalList else picking = "interval" }
    when (picking) {
        "program" -> StartPickerSheet(
            stringResource(R.string.today_kind_program), programs.map { it.id to it.name },
            { currentScreen = Screen.ProgramExecution(it, fromToday = true) }, { picking = null },
        )
        "interval" -> StartPickerSheet(
            stringResource(R.string.interval_kind), intervalPrograms.map { it.id to it.name },
            { currentScreen = Screen.IntervalExecution(it, fromToday = true) }, { picking = null },
        )
    }
    val startActions = startActions(
        onExercise = { leaveGuard.leave { currentScreen = Screen.Workout(fromToday = true) } },
        onProgram = { leaveGuard.leave { pickProgram() } },
        onInterval = { leaveGuard.leave { pickInterval() } },
        onLogPast = { leaveGuard.leave { currentScreen = Screen.Record() } },
    )
    val widthClass = rememberWidthClass()
    val twoPane = widthClass >= WidthClass.Expanded
    val sceneStrategies = remember(twoPane) { listOf(ListDetailSceneStrategy<Screen>(twoPane)) }
    val workoutBackdrop = remember { mutableStateOf<Color?>(null) }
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
                        (if (showPrimaryNavigation && !keyboardVisible() && widthClass == WidthClass.Compact) PrimaryNavigationBarHeight else 0.dp) +
                        // And above the floating button, on the screens that have one.
                        (if (currentScreen is Screen.Home || currentScreen == Screen.Create || currentScreen == Screen.ProgramList || currentScreen == Screen.IntervalList) KalSpace.giant + KalSpace.xs else 0.dp)
                )
            )
        }
    ) { paddingValues ->
        // The bottom is left to each screen: the home screens end with the navigation bar, other
        // screens clear the system bar, or the keyboard while it is open (#280). Nothing resizes when
        // a screen opens, so a pushed screen only slides in; it does not also shift as the bar leaves.
        val rootColor = MaterialTheme.colorScheme.background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(workoutBackdrop.value ?: rootColor) }
                // Any tap outside a workout forgets the last origin; a tagged control then sets its own.
                .forgetsWorkoutOrigin { !currentScreen.isWorkout() }
                .padding(paddingValues)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        ) {
            // The screen being left keeps its own state while it animates out, so each branch reads
            // `screen`, never `currentScreen`. The transition is seekable, so the back gesture can
            // drag the slide and let go to finish or cancel it.
            // Shared elements (a chain's name gliding into its screen) ride on the same transition.
            // Outside NavDisplay, so the rail stays put while screens slide beside it.
            PrimaryRail(
                show = currentScreen.showsRail(),
                selected = primaryDestination,
                onSelect = {
                    leaveGuard.leave {
                        primaryDestination = it
                        goBack(Screen.Home)
                    }
                },
                startActions = startActions,
            ) {
            SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this, LocalLeaveGuard provides leaveGuard, LocalWorkoutBackdrop provides workoutBackdrop) {
            // Built here and only called from the entries: Navigation 3 keeps an entry until the back stack
            // changes, so content written inside it would go on showing the values it was created with.
            val screenContent: @Composable (Screen) -> Unit = { screen ->
                val animation = LocalNavAnimatedContentScope.current
                CompositionLocalProvider(LocalScreenAnimationScope provides animation) { ProvideListEntrance {
                // Read here: an entry is kept until the back stack changes, so a value captured
                // from outside would go stale when the window is resized or turned.
                val entryWidth = rememberWidthClass()
                val wide = entryWidth != WidthClass.Compact
                Box(
                    (if (screen is Screen.Home && !wide) Modifier.fillMaxSize().keyboardInsets() else Modifier.fillMaxSize().screenBottomInsets())
                        .ignoreInputWhileLeaving(animation)
                        // Home sets the column tab by tab: Today has two columns of its own.
                        .pageColumn(wide && screen != Screen.Home && !screen.isImmersive())
                ) {
                when (screen) {
                    is Screen.Home -> PrimaryShell(
                        selected = primaryDestination,
                        onSelect = { primaryDestination = it },
                        // The navigation bar belongs to the home screens and slides with them. It steps
                        // aside while the keyboard is open, where it would only take room from the
                        // field being typed in.
                        showNavigation = !wide && !keyboardVisible(),
                        startActions = startActions,
                    ) {
                        BackHandler(enabled = primaryDestination != PrimaryDestination.TODAY) {
                            primaryDestination = PrimaryDestination.TODAY
                        }
                        Box(Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = primaryDestination,
                            transitionSpec = { tabTransition() },
                            label = "primary destination",
                        ) { destination ->
                            Box(Modifier.pageColumn(
                                wide && !(entryWidth >= WidthClass.Expanded && destination == PrimaryDestination.TODAY),
                                if (destination == PrimaryDestination.PROGRESS) SplitPageMaxWidth else PageMaxWidth,
                            )) {
                            screenStates.SaveableStateProvider("tab-${destination.name}") { ProvideListEntrance {
                            when (destination) {
                                PrimaryDestination.TODAY -> TodayScreen(
                                    viewModel = viewModel,
                                    onStartWorkout = { currentScreen = Screen.Workout(fromToday = true) },
                                    onStartProgram = pickProgram,
                                    onStartInterval = pickInterval,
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
                                    onStartExercise = { id -> currentScreen = Screen.Workout(exerciseId = id, fromToday = true) },
                                )
                                PrimaryDestination.PROGRESS -> ViewScreen(
                                    viewModel = viewModel,
                                    focusDate = progressFocus,
                                    onFocusShown = { progressFocus = null },
                                    page = progressPage,
                                    onPageChange = { progressPage = it },
                                    focusExerciseId = progressFocusExercise,
                                    onFocusExerciseShown = { progressFocusExercise = null },
                                    onOpenBodyMap = { currentScreen = Screen.BodyMap() },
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
                                    onOpenSettings = { currentScreen = Screen.Settings },
                                    onOpenBackup = { currentScreen = Screen.Backup },
                                )
                            }
                            } }
                            }
                        }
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
                            editExerciseId = editExerciseId,
                            onEditShown = { editExerciseId = null },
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
                            onBackUpNow = { backupNow = true; currentScreen = Screen.Backup },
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
                        WorkoutGrows { WorkoutPhaseHost { WorkoutScreen(
                            viewModel = viewModel,
                            onNavigateBack = { currentScreen = backDestination },
                            initialExerciseId = workoutScreen.exerciseId,
                            fromToDo = workoutScreen.fromToDo,
                            suggestedTarget = workoutScreen.suggestedTarget
                        ) } }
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
                            onOpenBodyMap = { currentScreen = Screen.BodyMap(fromReview = true) },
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
                        BodyMapScreen(viewModel = viewModel, onNavigateBack = { currentScreen = if (screen.fromReview) Screen.WeeklyReview else Screen.Home })
                    }
                    is Screen.RestTimer -> {
                        WorkoutGrows { WorkoutPhaseHost { RestTimerScreen(onClose = { currentScreen = Screen.Home }) } }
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
                            onEdit = { editExerciseId = screen.exerciseId; currentScreen = Screen.Create },
                            onAddToProgram = { programId -> currentScreen = Screen.ProgramEdit(programId, screen.exerciseId) },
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
                            addExerciseId = editScreen.addExerciseId,
                            onNavigateBack = { currentScreen = Screen.ProgramList },
                            onSaved = { currentScreen = Screen.ProgramList }
                        )
                    }
                    is Screen.ProgramExecution -> {
                        val execScreen = screen
                        val backDestination = screen.workoutExit()!!
                        WorkoutGrows { WorkoutPhaseHost { ProgramExecutionScreen(
                            viewModel = viewModel,
                            programId = execScreen.programId,
                            resumeSavedState = execScreen.resumeSavedState,
                            fromToDo = execScreen.fromToDo,
                            onNavigateBack = { currentScreen = backDestination },
                            onComplete = { save ->
                                // A saved run opens its summary from here; only without one does the screen go back.
                                appScope.launch {
                                    if (!save.await()) return@launch
                                    if (viewModel.finishedWorkout.value == null) currentScreen = backDestination
                                }
                            }
                        ) } }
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
                        WorkoutGrows { WorkoutPhaseHost { IntervalExecutionScreen(
                            viewModel = viewModel,
                            programId = execScreen.programId,
                            onNavigateBack = { currentScreen = backDestination },
                            fromToDo = execScreen.fromToDo,
                            onComplete = { currentScreen = backDestination }
                        ) } }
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
                            exportNow = backupNow,
                            onExportStarted = { backupNow = false },
                            profileSyncSection = if (syncController == null) null else {
                                { onRestore ->
                                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        ProfileSyncSection(syncController, appScope)
                                        if (folderSync is SyncEngine) SyncHistorySection(folderSync, onRestore)
                                    }
                                }
                            },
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
            } }
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                sharedTransitionScope = this,
                sceneStrategies = sceneStrategies,
                onBack = { backTarget?.let(goBack) },
                transitionSpec = { if (currentScreen.isWorkout()) tabTransition() else screenTransition(forward = true) },
                popTransitionSpec = { screenTransition(forward = false) },
                predictivePopTransitionSpec = { screenTransition(forward = false) },
                entryProvider = { screen -> NavEntry(screen, contentKey = screen.stateKey(), metadata = screen.paneMetadata()) { screenContent(screen) } }
            )
            }
            }
            }
        }
    }
}

private fun Screen.isWorkout() = this is Screen.Workout || this is Screen.ProgramExecution || this is Screen.IntervalExecution

internal fun screenOrientationFor(inWorkout: Boolean, smallestScreenWidthDp: Int): Int =
    if (inWorkout || smallestScreenWidthDp >= 600) ActivityInfo.SCREEN_ORIENTATION_USER else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

private tailrec fun Context.findActivity(): Activity? =
    this as? Activity ?: (this as? ContextWrapper)?.baseContext?.findActivity()

private const val WHATS_NEW_NONE = 0

private const val WHATS_NEW_UPDATE = 1

private const val WHATS_NEW_SETTINGS = 2

private const val WHATS_NEW_TOUR_UPDATE = 3

private const val WHATS_NEW_TOUR_SETTINGS = 4

@Composable
private fun WorkoutGrows(content: @Composable () -> Unit) {
    val moving = LocalSharedTransitionScope.current?.isTransitionActive == true
    val surface = if (moving) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier
    Box(Modifier.sharedAcross(workoutOrigin, MaterialTheme.shapes.extraLarge).then(surface), propagateMinConstraints = true) { content() }
}
