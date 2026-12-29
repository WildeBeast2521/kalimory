package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberBuzzer
import io.github.gonbei774.calisthenicsmemory.workout.SpokenSet
import io.github.gonbei774.calisthenicsmemory.workout.SpokenCue
import io.github.gonbei774.calisthenicsmemory.service.CueSpeaker
import io.github.gonbei774.calisthenicsmemory.service.AndroidSpokenCueLabels
import io.github.gonbei774.calisthenicsmemory.service.AndroidCueSpeaker
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.theme.systemAnimationsOn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NoticeKind
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Notice
import io.github.gonbei774.calisthenicsmemory.data.backupReminderDue
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingChoiceRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingValueRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsGroup
import androidx.compose.runtime.mutableIntStateOf
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import io.github.gonbei774.calisthenicsmemory.workout.text
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentSurface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.BuildConfig
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import io.github.gonbei774.calisthenicsmemory.data.AppLanguage
import io.github.gonbei774.calisthenicsmemory.util.syncSystemAppLanguage
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.LanguagePreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.data.ContrastSetting
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.LocalDisplaySettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenNew(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLicenses: () -> Unit = {},
    onOpenWelcomeGuide: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onBackUpNow: () -> Unit = {},
    onNavigateToCsvDataManagement: () -> Unit = {},
    onNavigateToShareHub: () -> Unit = {},
    currentTheme: AppTheme = AppTheme.SYSTEM,
    onThemeChange: (AppTheme) -> Unit = {},
    dynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    firstDayOfWeek: java.time.DayOfWeek? = null,
    onFirstDayOfWeekChange: (java.time.DayOfWeek?) -> Unit = {}
) {
    val context = LocalContext.current

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.settings), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Spacing.l),
            contentPadding = PaddingValues(vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            // A reminder, never nagging: only when there is history and no backup in 30 days.
            item {
                val history by viewModel.history.collectAsState()
                val lastBackup = remember { BackupPreferences(context).getLastBackupAtMillis() }
                if (backupReminderDue(lastBackup, System.currentTimeMillis(), history.isNotEmpty())) {
                    Notice(
                        stringResource(R.string.backup_reminder),
                        kind = NoticeKind.Warning,
                    )
                }
            }

            // Your data
            item {
                SettingsGroup(stringResource(R.string.data_management)) {
                    DataStatus(viewModel, onBackUp = onBackUpNow)
                    SettingLinkRow(
                        title = stringResource(R.string.section_full_backup),
                        description = stringResource(R.string.section_full_backup_description),
                        icon = AppIcons.Save,
                        onClick = onNavigateToBackup,
                    )
                    SettingLinkRow(
                        title = stringResource(R.string.section_partial_data_management),
                        description = stringResource(R.string.section_partial_data_management_description),
                        icon = AppIcons.List,
                        onClick = onNavigateToCsvDataManagement,
                    )
                    SettingLinkRow(
                        title = stringResource(R.string.share_section_title),
                        icon = AppIcons.Share,
                        onClick = onNavigateToShareHub,
                    )
                    SettingLinkRow(title = stringResource(R.string.recovery_section_title), icon = AppIcons.Download, onClick = onNavigateToBackup)
                }
            }

            // Look
            item {
                val languagePrefs = remember { LanguagePreferences(context) }
                var selectedLanguage by remember { mutableStateOf(languagePrefs.getLanguage()) }
                var showLanguageDialog by remember { mutableStateOf(false) }

                                @Composable
                fun themeName(theme: AppTheme) = when (theme) {
                    AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                    AppTheme.LIGHT -> stringResource(R.string.theme_light)
                    AppTheme.DARK -> stringResource(R.string.theme_dark)
                    AppTheme.AMOLED -> stringResource(R.string.theme_amoled)
                }
                                SettingsGroup(stringResource(R.string.settings_group_look)) {

                    SettingLinkRow(
                        title = stringResource(R.string.language_setting),
                        description = stringResource(
                            R.string.current_language,
                            if (selectedLanguage == AppLanguage.SYSTEM) stringResource(R.string.theme_system) else selectedLanguage.nativeName
                        ),
                        icon = AppIcons.Language,
                        onClick = { showLanguageDialog = true },
                    )

                    SettingChoiceRow(
                        title = stringResource(R.string.theme_setting),
                        description = stringResource(R.string.current_theme, themeName(currentTheme)),
                        icon = AppIcons.Theme,
                    ) {
                        KalConnectedChoice(
                            options = AppTheme.entries,
                            selected = currentTheme,
                            onSelect = { it?.let(onThemeChange) },
                            // Four choices share the row, so "Follow system" is shown as "System" here.
                            label = { if (it == AppTheme.SYSTEM) stringResource(R.string.theme_system_short) else themeName(it) },
                        )
                    }
                    // Wallpaper colours (Material You), Android 12+ only
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        SettingSwitchRow(
                            title = stringResource(R.string.dynamic_color_title),
                            description = stringResource(R.string.dynamic_color_description),
                            checked = dynamicColor,
                            onCheckedChange = onDynamicColorChange,
                            icon = AppIcons.Wallpaper,
                        )
                    }
                    LocalDisplaySettings.current?.let { display ->
                        SettingChoiceRow(
                            title = stringResource(R.string.contrast_setting),
                            description = stringResource(R.string.contrast_setting_description),
                            icon = AppIcons.Contrast,
                        ) {
                            val options = ContrastSetting.entries
                            KalConnectedChoice(
                                options = options,
                                selected = display.contrast,
                                onSelect = { it?.let(display::chooseContrast) },
                                label = {
                                    stringResource(
                                        when (it) {
                                            ContrastSetting.SYSTEM -> R.string.theme_system_short
                                            ContrastSetting.STANDARD -> R.string.contrast_standard
                                            ContrastSetting.MEDIUM -> R.string.contrast_medium
                                            ContrastSetting.HIGH -> R.string.contrast_high
                                        }
                                    )
                                },
                            )
                        }
                        SettingSwitchRow(
                            title = stringResource(R.string.reduce_motion_setting),
                            description = stringResource(if (systemAnimationsOn()) R.string.reduce_motion_description else R.string.reduce_motion_system_off),
                            checked = display.reduceMotion,
                            onCheckedChange = display::chooseReduceMotion,
                            icon = AppIcons.Motion,
                        )
                    }
                                }


                if (showLanguageDialog) {
                    SyncAwareAlertDialog(
                        onDismissRequest = { showLanguageDialog = false },
                        title = {
                            Text(
                                text = stringResource(R.string.language_setting),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            // Eleven choices outgrow a dialog on small screens, so the list scrolls.
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(SegmentGap),
                            ) {
                                AppLanguage.entries.forEachIndexed { index, language ->
                                    SegmentRow(index, AppLanguage.entries.size) {
                                    Card(
                                        shape = rowShape(),
                                        modifier = Modifier.fillMaxWidth().semantics { selected = selectedLanguage == language },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selectedLanguage == language) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        ),
                                        onClick = {
                                            selectedLanguage = language
                                            languagePrefs.setLanguage(language)
                                            syncSystemAppLanguage(context, language)
                                            showLanguageDialog = false
                                            // The activity is recreated so the language applies.
                                            (context as? Activity)?.recreate()
                                        }
                                    ) {
                                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (language == AppLanguage.SYSTEM) stringResource(R.string.theme_system) else language.nativeName,
                                                modifier = Modifier.weight(1f),
                                                color = if (selectedLanguage == language) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            // Not by colour alone.
                                            if (selectedLanguage == language) Icon(AppIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            KalOutlinedButton(stringResource(R.string.cancel), { showLanguageDialog = false })
                        }
                    )
                }
            }

            // Training and cues
            item {
                val locale = LocalConfiguration.current.locales[0]
                val automaticDay = java.time.temporal.WeekFields.of(locale).firstDayOfWeek
                fun dayName(day: java.time.DayOfWeek) = day.getDisplayName(java.time.format.TextStyle.FULL, locale)
                fun shortDay(day: java.time.DayOfWeek) = day.getDisplayName(java.time.format.TextStyle.SHORT, locale)
                val automaticLabel = stringResource(R.string.first_day_of_week_automatic, dayName(automaticDay))
                val current = firstDayOfWeek?.let(::dayName) ?: automaticLabel
                // null stands for "Automatic", which follows the language's own week.
                val options = listOf<java.time.DayOfWeek?>(null, java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.SATURDAY, java.time.DayOfWeek.SUNDAY)
                val weeklyGoal by viewModel.weeklyGoal.collectAsState()
                val showSuggestions by viewModel.showSuggestions.collectAsState()
                @Composable
                fun goalLabel(days: Int?) =
                    if (days == null) stringResource(R.string.weekly_goal_off) else stringResource(R.string.weekly_goal_days, days)

                                val workoutPrefs = remember { WorkoutPreferences(context) }
                var prefillEnabled by remember { mutableStateOf(workoutPrefs.isPrefillPreviousRecordEnabled()) }
                var warmUpMarking by remember { mutableStateOf(workoutPrefs.isWarmUpMarkingEnabled()) }
                var effortRating by remember { mutableStateOf(workoutPrefs.isEffortRatingEnabled()) }
                var tapToStart by remember { mutableStateOf(workoutPrefs.isTapToStartEnabled()) }
                var tapNumber by remember { mutableStateOf(workoutPrefs.isTapNumberToCountEnabled()) }
                var breathing by remember { mutableStateOf(workoutPrefs.isBreathingGuideEnabled()) }
                var startCountdown by remember { mutableIntStateOf(workoutPrefs.getStartCountdown()) }
                var setInterval by remember { mutableIntStateOf(workoutPrefs.getSetInterval()) }
                var startCountdownEnabled by remember { mutableStateOf(workoutPrefs.isStartCountdownEnabled()) }
                var setIntervalEnabled by remember { mutableStateOf(workoutPrefs.isSetIntervalEnabled()) }
                var flashNotificationEnabled by remember { mutableStateOf(workoutPrefs.isFlashNotificationEnabled()) }
                var keepScreenOnEnabled by remember { mutableStateOf(workoutPrefs.isKeepScreenOnEnabled()) }
                var setDoneVibrationEnabled by remember { mutableStateOf(workoutPrefs.isSetDoneVibrationEnabled()) }
                var countdownVibrationEnabled by remember { mutableStateOf(workoutPrefs.isCountdownVibrationEnabled()) }
                var holdSoundEnabled by remember { mutableStateOf(workoutPrefs.isIsometricIntervalSoundEnabled()) }
                var spokenCues by remember { mutableStateOf(workoutPrefs.isSpokenCuesEnabled()) }
                var spokenProblem by remember { mutableStateOf(workoutPrefs.hasSpokenCuesProblem()) }
                val cueScope = rememberCoroutineScope()
                val flash = remember { FlashController(context) }
                val buzzer = rememberBuzzer()
                val testSound = remember { SoundPlayer(context) }
                DisposableEffect(testSound) { onDispose { testSound.release() } }
                var testSpeaker by remember { mutableStateOf<CueSpeaker?>(null) }
                DisposableEffect(Unit) { onDispose { testSpeaker?.shutdown() } }

                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                SettingsGroup(stringResource(R.string.settings_group_training)) {

                    // The first day is used by Today's week strip, the Progress calendar and To Do.
                    SettingChoiceRow(title = stringResource(R.string.first_day_of_week), description = current, icon = AppIcons.Today) {
                        KalConnectedChoice(
                            options = options,
                            selected = firstDayOfWeek,
                            onSelect = { day -> onFirstDayOfWeekChange(day) },
                            label = { day -> day?.let(::shortDay) ?: stringResource(R.string.first_day_of_week_auto) },
                            description = { day -> day?.let(::dayName) ?: automaticLabel },
                        )
                    }
                    // Training days a week, which Today counts against.
                    SettingChoiceRow(title = stringResource(R.string.weekly_goal), description = goalLabel(weeklyGoal), icon = AppIcons.Goal) {
                        KalConnectedChoice(
                            options = listOf<Int?>(null) + ProgressionPreferences.WEEKLY_GOAL_RANGE,
                            selected = weeklyGoal,
                            onSelect = { days -> viewModel.setWeeklyGoal(days) },
                            label = { days -> days?.toString() ?: stringResource(R.string.weekly_goal_off) },
                            description = { days -> goalLabel(days) },
                        )
                    }
                    // On by default, and hidden entirely when off.
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_suggestions),
                        description = stringResource(R.string.settings_suggestions_description),
                        checked = showSuggestions,
                        onCheckedChange = viewModel::setShowSuggestions,
                        icon = AppIcons.Suggestion,
                    )

                    SettingSwitchRow(
                        title = stringResource(R.string.settings_prefill_previous),
                        description = stringResource(R.string.settings_prefill_previous_description),
                        checked = prefillEnabled,
                        onCheckedChange = { enabled ->
                            prefillEnabled = enabled
                            workoutPrefs.setPrefillPreviousRecordEnabled(enabled)
                        },
                        icon = AppIcons.RecordManually,
                    )
                    // Warm-up sets and effort: off by default; turning one off hides its control only.
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_warm_up_sets),
                        description = stringResource(R.string.settings_warm_up_sets_description),
                        checked = warmUpMarking,
                        onCheckedChange = { enabled ->
                            warmUpMarking = enabled
                            workoutPrefs.setWarmUpMarkingEnabled(enabled)
                        },
                        icon = AppIcons.WarmUp,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_effort),
                        description = stringResource(R.string.settings_effort_description),
                        checked = effortRating,
                        onCheckedChange = { enabled ->
                            effortRating = enabled
                            workoutPrefs.setEffortRatingEnabled(enabled)
                        },
                        icon = AppIcons.Effort,
                    )
                    SettingValueRow(
                        title = stringResource(R.string.start_countdown_setting),
                        checked = startCountdownEnabled,
                        onCheckedChange = { enabled ->
                            startCountdownEnabled = enabled
                            workoutPrefs.setStartCountdownEnabled(enabled)
                        },
                        value = startCountdown,
                        onValueChange = { seconds ->
                            startCountdown = seconds
                            workoutPrefs.setStartCountdown(seconds)
                        },
                        unit = stringResource(R.string.unit_seconds_short),
                        icon = AppIcons.Timer,
                        max = 60,
                    )
                    var finishAutomatically by remember { mutableStateOf(workoutPrefs.isAutoMode()) }
                    val countSound = workoutPrefs.isDynamicCountSoundEnabled()
                    SettingSwitchRow(
                        title = stringResource(R.string.auto_mode),
                        description = stringResource(
                            when {
                                !countSound -> R.string.auto_mode_disabled_hint
                                finishAutomatically -> R.string.timer_mode_on_description
                                else -> R.string.timer_mode_off_description
                            }
                        ),
                        checked = finishAutomatically && countSound,
                        enabled = countSound,
                        onCheckedChange = { enabled ->
                            finishAutomatically = enabled
                            workoutPrefs.setAutoMode(enabled)
                        },
                        icon = AppIcons.Done,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_tap_to_start),
                        description = stringResource(R.string.settings_tap_to_start_description),
                        checked = tapToStart,
                        onCheckedChange = { enabled ->
                            tapToStart = enabled
                            workoutPrefs.setTapToStartEnabled(enabled)
                        },
                        icon = AppIcons.Play,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_tap_number),
                        description = stringResource(R.string.settings_tap_number_description),
                        checked = tapNumber,
                        onCheckedChange = { enabled ->
                            tapNumber = enabled
                            workoutPrefs.setTapNumberToCountEnabled(enabled)
                        },
                        icon = AppIcons.Add,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_breathing_guide),
                        description = stringResource(R.string.settings_breathing_guide_description),
                        checked = breathing,
                        onCheckedChange = { enabled ->
                            breathing = enabled
                            workoutPrefs.setBreathingGuideEnabled(enabled)
                        },
                        icon = AppIcons.Breathing,
                    )
                    SettingValueRow(
                        title = stringResource(R.string.set_interval_setting),
                        description = stringResource(R.string.set_interval_note),
                        checked = setIntervalEnabled,
                        onCheckedChange = { enabled ->
                            setIntervalEnabled = enabled
                            workoutPrefs.setSetIntervalEnabled(enabled)
                        },
                        value = setInterval,
                        onValueChange = { seconds ->
                            setInterval = seconds
                            workoutPrefs.setSetInterval(seconds)
                        },
                        unit = stringResource(R.string.unit_seconds_short),
                        icon = AppIcons.Rest,
                        clock = true,
                        step = 5,
                        max = WorkoutPreferences.MAX_SET_INTERVAL,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.keep_screen_on_setting),
                        checked = keepScreenOnEnabled,
                        onCheckedChange = { enabled ->
                            keepScreenOnEnabled = enabled
                            workoutPrefs.setKeepScreenOnEnabled(enabled)
                        },
                        icon = AppIcons.Brightness,
                    )
                }
                SettingsGroup(stringResource(R.string.settings_group_cues)) {
                    SettingSwitchRow(
                        title = stringResource(R.string.flash_notification_setting),
                        description = stringResource(R.string.flash_notification_description),
                        checked = flashNotificationEnabled,
                        onCheckedChange = { enabled ->
                            flashNotificationEnabled = enabled
                            workoutPrefs.setFlashNotificationEnabled(enabled)
                        },
                        icon = AppIcons.Flash,
                        onTest = { cueScope.launch { flash.flashComplete() } },
                        testShown = flash.isFlashAvailable,
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.set_done_vibration_setting),
                        checked = setDoneVibrationEnabled,
                        onCheckedChange = { enabled ->
                            setDoneVibrationEnabled = enabled
                            workoutPrefs.setSetDoneVibrationEnabled(enabled)
                        },
                        icon = AppIcons.Vibration,
                        onTest = { buzzer.play(HapticCue.Confirm) },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.countdown_vibration_setting),
                        description = stringResource(R.string.countdown_vibration_description),
                        checked = countdownVibrationEnabled,
                        onCheckedChange = { enabled ->
                            countdownVibrationEnabled = enabled
                            workoutPrefs.setCountdownVibrationEnabled(enabled)
                        },
                        icon = AppIcons.Vibration,
                        onTest = { buzzer.play(HapticCue.Tick); buzzer.play(HapticCue.Go) },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.isometric_interval_sound_label),
                        description = stringResource(R.string.isometric_interval_sound_description),
                        checked = holdSoundEnabled,
                        onCheckedChange = { enabled ->
                            holdSoundEnabled = enabled
                            workoutPrefs.setIsometricIntervalSoundEnabled(enabled)
                        },
                        icon = AppIcons.Sound,
                        onTest = { testSound.playHoldTick() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.spoken_cues_setting),
                        description = stringResource(R.string.spoken_cues_description),
                        checked = spokenCues,
                        onCheckedChange = { enabled ->
                            spokenCues = enabled
                            workoutPrefs.setSpokenCuesEnabled(enabled)
                        },
                        icon = AppIcons.Comment,
                        onTest = {
                            testSpeaker?.shutdown()
                            val labels = AndroidSpokenCueLabels(context)
                            testSpeaker = AndroidCueSpeaker(context) { problem ->
                                workoutPrefs.setSpokenCuesProblem(problem)
                                spokenProblem = problem
                            }.also { it.speak("${SpokenCue.Rest(60).text(labels)}. ${SpokenCue.Set(SpokenSet(2, 3, null)).text(labels)}") }
                        },
                        testShown = spokenCues,
                        testLabel = stringResource(R.string.spoken_cues_test),
                    )
                    if (spokenCues) {
                        if (spokenProblem) {
                            SegmentSurface { Notice(
                                text = stringResource(R.string.spoken_cues_no_voice),
                                kind = NoticeKind.Warning,
                                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                                action = stringResource(R.string.spoken_cues_voice_settings) to {
                                    try {
                                        context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    } catch (_: ActivityNotFoundException) {
                                        // No system page for it on this phone; the notice stays.
                                    }
                                },
                            ) }
                        }
                    }
                                }
                }
            }

            // Help
            item {
                SettingsGroup(stringResource(R.string.settings_group_help)) {
                    // The welcome guide from the first launch, again.
                    SettingLinkRow(title = stringResource(R.string.settings_welcome_guide), icon = AppIcons.Guide, onClick = onOpenWelcomeGuide)
                    SettingLinkRow(title = stringResource(R.string.whats_new_title), icon = AppIcons.WhatsNew, onClick = onOpenWhatsNew)
                }
            }

            // About
            item {
                SettingsGroup(stringResource(R.string.settings_group_about)) {

                    SegmentSurface { Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.app_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } }
                    SettingRow(title = stringResource(R.string.app_version), description = BuildConfig.VERSION_NAME, icon = AppIcons.Info)
                    SettingLinkRow(
                        title = stringResource(R.string.app_source_code),
                        icon = AppIcons.SourceCode,
                        onClick = { openLink(context, REPOSITORY_URL) },
                    )
                    SettingLinkRow(title = stringResource(R.string.open_source_licenses), icon = AppIcons.Document, onClick = onNavigateToLicenses)
                    SettingLinkRow(
                        title = stringResource(R.string.report_issue_github),
                        icon = AppIcons.Bug,
                        onClick = { openLink(context, "$REPOSITORY_URL/issues") },
                    )
                    // Kalimory's maintainer, then the original author and project (GPL-3.0 attribution).
                    SettingRow(title = "WildeBeast2521", description = stringResource(R.string.app_author), icon = AppIcons.BodyMap)
                    SettingRow(title = "Gonbei774", icon = AppIcons.BodyMap)
                    SettingLinkRow(
                        title = stringResource(R.string.app_original_project),
                        icon = AppIcons.SourceCode,
                        onClick = { openLink(context, UPSTREAM_URL) },
                    )
                                }
            }
        }
    }
}
