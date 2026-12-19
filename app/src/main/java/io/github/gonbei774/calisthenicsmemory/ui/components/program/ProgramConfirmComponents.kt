package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwitchValueRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepButton
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConnectedChoices
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator

// Sealed class to represent items in the confirm list (for grouping loops)
private sealed class ConfirmListItem {
    abstract val sortOrder: Int

    data class StandaloneExercise(
        val exerciseIndex: Int,
        val pe: ProgramExercise,
        val exercise: Exercise
    ) : ConfirmListItem() {
        override val sortOrder: Int get() = pe.sortOrder
    }

    data class Loop(
        val loop: ProgramLoop,
        val exercises: List<Triple<Int, ProgramExercise, Exercise>>  // exerciseIndex, pe, exercise
    ) : ConfirmListItem() {
        override val sortOrder: Int get() = loop.sortOrder
    }
}

@Composable
internal fun ProgramConfirmStep(
    session: ProgramExecutionSession,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int, Int) -> Unit,  // exerciseIndex, newInterval
    onUpdateSetCount: (Int, Int) -> Unit,  // exerciseIndex, newSetCount
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    onUseAllProgramValues: () -> Unit,
    onUseAllChallengeValues: () -> Unit,
    onUseAllPreviousRecordValues: () -> Unit,
    // 前回値プリフィル設定が有効か（タブ初期選択の判定に使用）
    isPrefillEnabled: Boolean,
    // 音声設定
    isAutoMode: Boolean,
    startCountdownSeconds: Int,
    isDynamicCountSoundEnabled: Boolean,
    isIsometricIntervalSoundEnabled: Boolean,
    isometricIntervalSeconds: Int,
    onAutoModeChange: (Boolean) -> Unit,
    onStartCountdownChange: (Int) -> Unit,
    onDynamicCountSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSecondsChange: (Int) -> Unit,
    onStart: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var refreshKey by remember { mutableIntStateOf(0) }
    // 各種目の展開状態を親で管理（スクロール時も状態を保持）
    var expandedExercises by remember { mutableStateOf(session.exercises.indices.toSet()) }
    // 課題設定がある種目が1つでもあるか
    val hasChallengeExercise = session.exercises.any { (_, exercise) -> exercise.targetValue != null }
    // 推定時間を計算
    val estimatedMinutes = remember(session, session.exercises, session.sets, startCountdownSeconds) {
        val seconds = ProgramTimeEstimator.estimateSeconds(session, startCountdownSeconds)
        ProgramTimeEstimator.formatMinutes(seconds)
    }

    // ループの展開状態を管理
    var expandedLoopIds by remember { mutableStateOf(session.loops.map { it.id }.toSet()) }

    // ループとスタンドアロン種目をグループ化
    val confirmListItems = remember(session.exercises, session.loops, refreshKey) {
        val standaloneExercises = session.exercises.mapIndexedNotNull { index, (pe, exercise) ->
            if (pe.loopId == null) {
                ConfirmListItem.StandaloneExercise(index, pe, exercise)
            } else null
        }
        val loops = session.loops.map { loop ->
            val loopExercises = session.exercises.mapIndexedNotNull { index, (pe, exercise) ->
                if (pe.loopId == loop.id) Triple(index, pe, exercise) else null
            }
            ConfirmListItem.Loop(loop, loopExercises)
        }
        (standaloneExercises + loops).sortedBy { it.sortOrder }
    }

    // exerciseIndex → 表示番号のマップを作成（ソート順に基づく）
    val exerciseDisplayNumbers = remember(confirmListItems) {
        var displayNum = 0
        val map = mutableMapOf<Int, Int>()
        confirmListItems.forEach { item ->
            when (item) {
                is ConfirmListItem.StandaloneExercise -> {
                    displayNum++
                    map[item.exerciseIndex] = displayNum
                }
                is ConfirmListItem.Loop -> {
                    item.exercises.forEach { (exerciseIndex, _, _) ->
                        displayNum++
                        map[exerciseIndex] = displayNum
                    }
                }
            }
        }
        map
    }

    // 一括適用タブの選択状態
    // 0=Program, 1=Challenge, 2=Previous（課題種目が無い場合は Previous=1）
    // プリフィル有効かつ実際に前回値を持つセットがある場合、初期値で前回値が表示されているため Previous を選択状態にする
    val initialBulkTab = if (isPrefillEnabled && session.sets.any { it.previousValue != null }) {
        if (hasChallengeExercise) 2 else 1
    } else {
        0
    }
    var selectedBulkTab by remember { mutableIntStateOf(initialBulkTab) }

    // The plan scrolls; Start stays pinned at the bottom, within thumb reach.
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ヘッダー: 種目数 + 推定時間
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.exercise_count, session.exercises.size, session.exercises.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.program_estimated_time, estimatedMinutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // 設定セクション
            item {
                SettingsSection(
                    isAutoMode = isAutoMode,
                    startCountdownSeconds = startCountdownSeconds,
                    isDynamicCountSoundEnabled = isDynamicCountSoundEnabled,
                    isIsometricIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                    isometricIntervalSeconds = isometricIntervalSeconds,
                    onAutoModeChange = onAutoModeChange,
                    onStartCountdownChange = onStartCountdownChange,
                    onDynamicCountSoundChange = onDynamicCountSoundChange,
                    onIsometricIntervalSoundChange = onIsometricIntervalSoundChange,
                    onIsometricIntervalSecondsChange = onIsometricIntervalSecondsChange
                )
            }

            // 一括適用タブ
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.auto_fill_target_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    // An Expressive connected group, whose labels always read on their own fill.
                    val bulkOptions = buildList {
                        add(0)
                        if (hasChallengeExercise) add(1)
                        add(2)
                    }
                    val selectedOption = when {
                        selectedBulkTab == 0 -> 0
                        hasChallengeExercise && selectedBulkTab == 1 -> 1
                        else -> 2
                    }
                    ConnectedChoices(
                        options = bulkOptions,
                        selected = selectedOption,
                        onSelect = { option ->
                            when (option) {
                                0 -> {
                                    selectedBulkTab = 0
                                    onUseAllProgramValues()
                                }
                                1 -> {
                                    selectedBulkTab = 1
                                    onUseAllChallengeValues()
                                }
                                else -> {
                                    selectedBulkTab = if (hasChallengeExercise) 2 else 1
                                    onUseAllPreviousRecordValues()
                                }
                            }
                            refreshKey++
                        },
                        label = { option ->
                            stringResource(
                                when (option) {
                                    0 -> R.string.program_use_program
                                    1 -> R.string.program_use_challenge
                                    else -> R.string.program_use_previous
                                }
                            )
                        },
                    )
                    // 選択中の一括適用方法の説明
                    Text(
                        text = stringResource(
                            when {
                                selectedBulkTab == 0 -> R.string.program_use_program_desc
                                hasChallengeExercise && selectedBulkTab == 1 -> R.string.program_use_challenge_desc
                                else -> R.string.program_use_previous_desc
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }

            // 種目リスト
            items(
                    items = confirmListItems,
                    key = { item ->
                        when (item) {
                            is ConfirmListItem.StandaloneExercise -> "exercise-${item.exerciseIndex}-$refreshKey"
                            is ConfirmListItem.Loop -> "loop-${item.loop.id}-$refreshKey"
                        }
                    }
                ) { item ->
                    when (item) {
                        is ConfirmListItem.StandaloneExercise -> {
                            val (exerciseIndex, pe, exercise) = Triple(item.exerciseIndex, item.pe, item.exercise)
                            val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex }
                            val firstRoundSets = setsForExercise.filter { it.roundNumber == 1 }
                            val displaySets = if (exercise.laterality == "Unilateral") {
                                firstRoundSets.filter { it.side == "Right" }
                            } else {
                                firstRoundSets
                            }

                            ProgramConfirmExerciseCard(
                                exerciseIndex = exerciseIndex,
                                displayNumber = exerciseDisplayNumbers[exerciseIndex] ?: (exerciseIndex + 1),
                                exercise = exercise,
                                programExercise = pe,
                                sets = displaySets,
                                allSets = session.sets,
                                isExpanded = exerciseIndex in expandedExercises,
                                loopRounds = null,
                                onToggleExpanded = {
                                    expandedExercises = if (exerciseIndex in expandedExercises) {
                                        expandedExercises - exerciseIndex
                                    } else {
                                        expandedExercises + exerciseIndex
                                    }
                                },
                                onUpdateValue = onUpdateTargetValue,
                                onUpdateInterval = { newInterval ->
                                    onUpdateInterval(exerciseIndex, newInterval)
                                },
                                onUpdateSetCount = { newSetCount ->
                                    onUpdateSetCount(exerciseIndex, newSetCount)
                                },
                                onUpdateWeightG = onUpdateSetWeightG,
                                onUpdateDistanceCm = onUpdateSetDistanceCm,
                                onUpdateAssistanceG = onUpdateSetAssistanceG
                            )
                        }
                        is ConfirmListItem.Loop -> {
                            val loop = item.loop
                            val isLoopExpanded = loop.id in expandedLoopIds

                            ProgramConfirmLoopBlock(
                                loop = loop,
                                exercises = item.exercises,
                                session = session,
                                exerciseDisplayNumbers = exerciseDisplayNumbers,
                                isExpanded = isLoopExpanded,
                                expandedExercises = expandedExercises,
                                onToggleLoopExpanded = {
                                    expandedLoopIds = if (loop.id in expandedLoopIds) {
                                        expandedLoopIds - loop.id
                                    } else {
                                        expandedLoopIds + loop.id
                                    }
                                },
                                onToggleExerciseExpanded = { exerciseIndex ->
                                    expandedExercises = if (exerciseIndex in expandedExercises) {
                                        expandedExercises - exerciseIndex
                                    } else {
                                        expandedExercises + exerciseIndex
                                    }
                                },
                                onUpdateTargetValue = onUpdateTargetValue,
                                onUpdateInterval = onUpdateInterval,
                                onUpdateSetCount = onUpdateSetCount,
                                onUpdateSetWeightG = onUpdateSetWeightG,
                                onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                                onUpdateSetAssistanceG = onUpdateSetAssistanceG
                            )
                        }
                    }
                }
        }

        WorkoutPrimaryButton(
            text = stringResource(R.string.program_start),
            onClick = onStart,
            icon = AppIcons.Play,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

// 設定セクション（ProgramConfirmStep内）折りたたみ式
@Composable
internal fun SettingsSection(
    isAutoMode: Boolean,
    startCountdownSeconds: Int,
    isDynamicCountSoundEnabled: Boolean,
    isIsometricIntervalSoundEnabled: Boolean,
    isometricIntervalSeconds: Int,
    onAutoModeChange: (Boolean) -> Unit,
    onStartCountdownChange: (Int) -> Unit,
    onDynamicCountSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSecondsChange: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    // 折りたたみ状態（デフォルトは展開状態）
    // Collapsed by default: the defaults usually fit, and Start stays in view.
    var isExpanded by remember { mutableStateOf(false) }
    // シェブロンの回転アニメーション
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "chevron"
    )
    // ローカル状態（間隔秒数入力用）

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            // 折りたたみヘッダー
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.Settings, contentDescription = null, modifier = Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
                Icon(
                    AppIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // 折りたたみコンテンツ
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // タイマーモード
            SwitchRow(
                title = stringResource(R.string.auto_mode),
                description = stringResource(if (isAutoMode) R.string.timer_mode_on_description else R.string.timer_mode_off_description),
                checked = isAutoMode,
                onCheckedChange = onAutoModeChange,
            )

            // 開始カウントダウン
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.start_countdown),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NumberStepButton(increment = false, contentDescription = null, enabled = startCountdownSeconds > 0, size = 32.dp) {
                        if (startCountdownSeconds > 0) onStartCountdownChange(startCountdownSeconds - 1)
                        false
                    }
                    Text(
                        text = startCountdownSeconds.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(24.dp)
                    )
                    NumberStepButton(increment = true, contentDescription = null, size = 32.dp) {
                        onStartCountdownChange(startCountdownSeconds + 1)
                        false
                    }
                    Text(
                        text = stringResource(R.string.unit_seconds_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // 数え上げ音（ダイナミック種目）
            SwitchRow(
                title = stringResource(R.string.dynamic_count_sound_label),
                description = stringResource(R.string.dynamic_count_sound_description),
                checked = isDynamicCountSoundEnabled,
                onCheckedChange = onDynamicCountSoundChange,
            )

            // 間隔通知（アイソメトリック種目）
            SwitchValueRow(
                title = stringResource(R.string.isometric_interval_sound_label),
                description = stringResource(R.string.isometric_interval_sound_description),
                checked = isIsometricIntervalSoundEnabled,
                onCheckedChange = onIsometricIntervalSoundChange,
                value = isometricIntervalSeconds,
                onValueChange = onIsometricIntervalSecondsChange,
                unit = stringResource(R.string.unit_seconds_short),
            )
                }
            }
        }
    }
}

@Composable
internal fun ProgramConfirmExerciseCard(
    exerciseIndex: Int,
    displayNumber: Int,  // 表示用番号（ソート順）
    exercise: Exercise,
    programExercise: ProgramExercise,
    sets: List<ProgramWorkoutSet>,
    allSets: List<ProgramWorkoutSet>,
    isExpanded: Boolean,
    loopRounds: Int? = null,  // ループ内種目の場合はラウンド数
    onToggleExpanded: () -> Unit,
    onUpdateValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int) -> Unit,
    onUpdateSetCount: (Int) -> Unit,
    onUpdateWeightG: (Int, Int?) -> Unit,
    onUpdateDistanceCm: (Int, Int?) -> Unit,
    onUpdateAssistanceG: (Int, Int?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    // 現在のセット数とインターバルを取得
    val currentSetCount = sets.maxOfOrNull { it.setNumber } ?: programExercise.sets
    val sessionInterval = sets.firstOrNull()?.intervalSeconds ?: programExercise.intervalSeconds
    // The session changes in place, so this card is not redrawn by a change to it: the stepper keeps the
    // value it shows itself, and passes each change on.
    var currentInterval by remember(exerciseIndex, sessionInterval) { mutableIntStateOf(sessionInterval) }

    // シェブロン回転アニメーション（状態は親から渡される）
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "chevron"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            // ヘッダー: 番号バッジ + 種目名 + セット数バッジ + シェブロン
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 番号バッジ
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 28.dp, minHeight = 28.dp)
                        .background(cs.tertiary, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayNumber.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onTertiary
                    )
                }

                // 種目名
                Text(
                    text = exercise.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f)
                )

                // セット数バッジ
                Box(
                    modifier = Modifier
                        .background(cs.surfaceContainerHigh, MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = countText(R.plurals.set_count, currentSetCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }

                // ループ内種目の場合はラウンド数バッジを表示
                if (loopRounds != null) {
                    Box(
                        modifier = Modifier
                            .background(cs.secondary.copy(alpha = 0.3f), MaterialTheme.shapes.small)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.loop_round_count, loopRounds, loopRounds),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.secondary
                        )
                    }
                }

                // シェブロン
                Icon(
                    AppIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // コンテンツ（折りたたみ可能）
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    // Sets, then the rest between them: the same stepper line for both.
                    StepperLine(
                        label = stringResource(R.string.sets_label_short),
                        value = currentSetCount.toString(),
                        canDecrement = currentSetCount > 1,
                        onMinus = { if (currentSetCount > 1) onUpdateSetCount(currentSetCount - 1); false },
                        onPlus = { onUpdateSetCount(currentSetCount + 1); false },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    StepperLine(
                        label = stringResource(R.string.interval_short),
                        value = "$currentInterval ${stringResource(R.string.unit_seconds_short)}",
                        canDecrement = currentInterval > 0,
                        onMinus = { val next = (currentInterval - REST_STEP_SECONDS).coerceAtLeast(0); currentInterval = next; onUpdateInterval(next); next > 0 },
                        onPlus = { currentInterval += REST_STEP_SECONDS; onUpdateInterval(currentInterval); true },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )

                    // セットごとの値（統一行レイアウト）
                    sets.forEachIndexed { index, set ->
                        // オブジェクト参照ではなくセマンティックに検索（copy()で参照が変わるため）
                        // roundNumberも含めて正確にマッチング（ループ内種目の重複防止）
                        val setIndex = allSets.indexOfFirst {
                            it.exerciseIndex == set.exerciseIndex &&
                            it.setNumber == set.setNumber &&
                            it.side == set.side &&
                            it.roundNumber == set.roundNumber
                        }
                        if (setIndex < 0) return@forEachIndexed
                        val currentSet = allSets[setIndex]
                        // A one-sided exercise has the left side's own values too, as rows of its Left set.
                        val leftIndex = if (exercise.laterality == "Unilateral") allSets.indexOfFirst {
                            it.exerciseIndex == set.exerciseIndex && it.setNumber == set.setNumber &&
                                it.side == "Left" && it.roundNumber == set.roundNumber
                        } else -1
                        val leftSet = allSets.getOrNull(leftIndex)
                        val rightPrefix = if (leftSet != null) stringResource(R.string.right_colon) + " " else ""
                        val leftPrefix = stringResource(R.string.left_colon) + " "

                        if (index > 0) Spacer(modifier = Modifier.height(10.dp))

                        // セット見出し（1セット目だけ右に「前回値」カラムラベル）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.set_number_format, set.setNumber),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (index == 0) {
                                Text(
                                    text = stringResource(R.string.program_use_previous),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.End
                                )
                            }
                        }

                        // 回数 / 時間
                        var repsText by remember(setIndex, currentSet.targetValue) {
                            mutableStateOf(if (currentSet.targetValue > 0) currentSet.targetValue.toString() else "")
                        }
                        UnifiedStepperRow(
                            label = stringResource(
                                if (exercise.type == "Isometric") R.string.time_label
                                else R.string.reps_label
                            ),
                            valueText = repsText,
                            onValueTextChange = { newValue ->
                                if (newValue.isEmpty() || newValue.all { it.isDigit() }) {
                                    repsText = newValue
                                    newValue.toIntOrNull()?.let { onUpdateValue(setIndex, it) }
                                }
                            },
                            keyboardType = KeyboardType.Number,
                            previousText = set.previousValue?.toString() ?: "-",
                            onMinus = {
                                val newValue = (currentSet.targetValue - 1).coerceAtLeast(0)
                                onUpdateValue(setIndex, newValue)
                            },
                            onPlus = {
                                onUpdateValue(setIndex, currentSet.targetValue + 1)
                            },
                            minusEnabled = currentSet.targetValue > 0
                        )

                        // 距離（cm）
                        if (exercise.distanceTrackingEnabled) {
                            var distanceStr by remember(setIndex, currentSet.distanceCm) {
                                mutableStateOf(currentSet.distanceCm?.toString() ?: "")
                            }
                            UnifiedStepperRow(
                                label = rightPrefix + stringResource(R.string.distance_input_label),
                                valueText = distanceStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".").replace("－", "-")
                                    if (normalized.isEmpty() || normalized == "-" || normalized.toIntOrNull() != null) {
                                        distanceStr = normalized
                                        onUpdateDistanceCm(setIndex, parseProgramDistanceCmValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Number,
                                previousText = currentSet.previousDistanceCm?.toString() ?: "-",
                                onMinus = {
                                    val newCm = ((currentSet.distanceCm ?: 0) - 1).coerceAtLeast(0)
                                    onUpdateDistanceCm(setIndex, newCm)
                                },
                                onPlus = {
                                    val newCm = ((currentSet.distanceCm ?: 0) + 1).coerceAtLeast(0)
                                    onUpdateDistanceCm(setIndex, newCm)
                                },
                                minusEnabled = (currentSet.distanceCm ?: 0) > 0
                            )
                        }

                        if (exercise.distanceTrackingEnabled && leftSet != null) {
                            var distanceStr by remember(leftIndex, leftSet!!.distanceCm) {
                                mutableStateOf(leftSet!!.distanceCm?.toString() ?: "")
                            }
                            UnifiedStepperRow(
                                label = leftPrefix + stringResource(R.string.distance_input_label),
                                valueText = distanceStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".").replace("－", "-")
                                    if (normalized.isEmpty() || normalized == "-" || normalized.toIntOrNull() != null) {
                                        distanceStr = normalized
                                        onUpdateDistanceCm(leftIndex, parseProgramDistanceCmValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Number,
                                previousText = leftSet!!.previousDistanceCm?.toString() ?: "-",
                                onMinus = {
                                    val newCm = ((leftSet!!.distanceCm ?: 0) - 1).coerceAtLeast(0)
                                    onUpdateDistanceCm(leftIndex, newCm)
                                },
                                onPlus = {
                                    val newCm = ((leftSet!!.distanceCm ?: 0) + 1).coerceAtLeast(0)
                                    onUpdateDistanceCm(leftIndex, newCm)
                                },
                                minusEnabled = (leftSet!!.distanceCm ?: 0) > 0
                            )
                        }

                        // 荷重（kg）
                        if (exercise.weightTrackingEnabled) {
                            var weightStr by remember(setIndex, currentSet.weightG) {
                                mutableStateOf(currentSet.weightG?.let { "%.1f".format(it / 1000.0) } ?: "")
                            }
                            UnifiedStepperRow(
                                label = rightPrefix + stringResource(R.string.weight_input_label),
                                valueText = weightStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".")
                                    val isValid = normalized.isEmpty() || normalized == "." ||
                                        normalized.matches(Regex("^\\d*\\.?\\d?$"))
                                    if (isValid) {
                                        weightStr = normalized
                                        onUpdateWeightG(setIndex, parseProgramWeightGValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Decimal,
                                previousText = currentSet.previousWeightG?.let { "%.1f".format(it / 1000.0) } ?: "-",
                                onMinus = {
                                    val newG = ((currentSet.weightG ?: 0) - 1000).coerceAtLeast(0)
                                    onUpdateWeightG(setIndex, newG)
                                },
                                onPlus = {
                                    val newG = ((currentSet.weightG ?: 0) + 1000).coerceAtLeast(0)
                                    onUpdateWeightG(setIndex, newG)
                                },
                                minusEnabled = (currentSet.weightG ?: 0) > 0
                            )
                        }

                        if (exercise.weightTrackingEnabled && leftSet != null) {
                            var weightStr by remember(leftIndex, leftSet!!.weightG) {
                                mutableStateOf(leftSet!!.weightG?.let { "%.1f".format(it / 1000.0) } ?: "")
                            }
                            UnifiedStepperRow(
                                label = leftPrefix + stringResource(R.string.weight_input_label),
                                valueText = weightStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".")
                                    val isValid = normalized.isEmpty() || normalized == "." ||
                                        normalized.matches(Regex("^\\d*\\.?\\d?$"))
                                    if (isValid) {
                                        weightStr = normalized
                                        onUpdateWeightG(leftIndex, parseProgramWeightGValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Decimal,
                                previousText = leftSet!!.previousWeightG?.let { "%.1f".format(it / 1000.0) } ?: "-",
                                onMinus = {
                                    val newG = ((leftSet!!.weightG ?: 0) - 1000).coerceAtLeast(0)
                                    onUpdateWeightG(leftIndex, newG)
                                },
                                onPlus = {
                                    val newG = ((leftSet!!.weightG ?: 0) + 1000).coerceAtLeast(0)
                                    onUpdateWeightG(leftIndex, newG)
                                },
                                minusEnabled = (leftSet!!.weightG ?: 0) > 0
                            )
                        }

                        // アシスト（kg）
                        if (exercise.assistanceTrackingEnabled) {
                            var assistanceStr by remember(setIndex, currentSet.assistanceG) {
                                mutableStateOf(currentSet.assistanceG?.let { "%.1f".format(it / 1000.0) } ?: "")
                            }
                            UnifiedStepperRow(
                                label = rightPrefix + stringResource(R.string.assistance_input_label),
                                valueText = assistanceStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".")
                                    val isValid = normalized.isEmpty() || normalized == "." ||
                                        normalized.matches(Regex("^\\d*\\.?\\d?$"))
                                    if (isValid) {
                                        assistanceStr = normalized
                                        onUpdateAssistanceG(setIndex, parseProgramWeightGValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Decimal,
                                previousText = currentSet.previousAssistanceG?.let { "%.1f".format(it / 1000.0) } ?: "-",
                                onMinus = {
                                    val newG = ((currentSet.assistanceG ?: 0) - 1000).coerceAtLeast(0)
                                    onUpdateAssistanceG(setIndex, newG)
                                },
                                onPlus = {
                                    val newG = ((currentSet.assistanceG ?: 0) + 1000).coerceAtLeast(0)
                                    onUpdateAssistanceG(setIndex, newG)
                                },
                                minusEnabled = (currentSet.assistanceG ?: 0) > 0
                            )
                        }

                        if (exercise.assistanceTrackingEnabled && leftSet != null) {
                            var assistanceStr by remember(leftIndex, leftSet!!.assistanceG) {
                                mutableStateOf(leftSet!!.assistanceG?.let { "%.1f".format(it / 1000.0) } ?: "")
                            }
                            UnifiedStepperRow(
                                label = leftPrefix + stringResource(R.string.assistance_input_label),
                                valueText = assistanceStr,
                                onValueTextChange = { value ->
                                    val normalized = value
                                        .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                        .replace("．", ".")
                                    val isValid = normalized.isEmpty() || normalized == "." ||
                                        normalized.matches(Regex("^\\d*\\.?\\d?$"))
                                    if (isValid) {
                                        assistanceStr = normalized
                                        onUpdateAssistanceG(leftIndex, parseProgramWeightGValue(normalized))
                                    }
                                },
                                keyboardType = KeyboardType.Decimal,
                                previousText = leftSet!!.previousAssistanceG?.let { "%.1f".format(it / 1000.0) } ?: "-",
                                onMinus = {
                                    val newG = ((leftSet!!.assistanceG ?: 0) - 1000).coerceAtLeast(0)
                                    onUpdateAssistanceG(leftIndex, newG)
                                },
                                onPlus = {
                                    val newG = ((leftSet!!.assistanceG ?: 0) + 1000).coerceAtLeast(0)
                                    onUpdateAssistanceG(leftIndex, newG)
                                },
                                minusEnabled = (leftSet!!.assistanceG ?: 0) > 0
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 一括設定タブ（pill型ボタン）
 */


/**
 * ループブロック（オレンジ枠で囲まれたグループ）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramConfirmLoopBlock(
    loop: ProgramLoop,
    exercises: List<Triple<Int, ProgramExercise, Exercise>>,  // exerciseIndex, pe, exercise
    session: ProgramExecutionSession,
    exerciseDisplayNumbers: Map<Int, Int>,
    isExpanded: Boolean,
    expandedExercises: Set<Int>,
    onToggleLoopExpanded: () -> Unit,
    onToggleExerciseExpanded: (Int) -> Unit,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int, Int) -> Unit,
    onUpdateSetCount: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isSuperset = isSupersetShape(exercises.map { it.second.sets })
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "loopChevron"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, cs.tertiary, MaterialTheme.shapes.small),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            // Loop header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleLoopExpanded() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Loop icon
                Icon(if (isSuperset) AppIcons.Invert else AppIcons.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))

                // Label and badges wrap together when text is large; the chevron stays at the end.
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                Text(
                    text = stringResource(if (isSuperset) R.string.superset_label else R.string.loop_label),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.tertiary
                )

                // Rounds badge
                Box(
                    modifier = Modifier
                        .background(cs.secondary.copy(alpha = 0.3f), MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        // The label beside it already says superset.
                        text = if (isSuperset) {
                            pluralStringResource(R.plurals.set_count, loop.rounds, loop.rounds)
                        } else {
                            pluralStringResource(R.plurals.loop_round_count, loop.rounds, loop.rounds)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.secondary
                    )
                }

                // Rest between rounds badge
                if (loop.restBetweenRounds > 0) {
                    Box(
                        modifier = Modifier
                            .background(cs.surfaceContainerHigh, MaterialTheme.shapes.small)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.loop_rest_format, loop.restBetweenRounds),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                }

                // Chevron
                Icon(
                    AppIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // Exercises in the loop (collapsible)
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    exercises.forEach { (exerciseIndex, pe, exercise) ->
                        val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex }
                        val firstRoundSets = setsForExercise.filter { it.roundNumber == 1 }
                        val displaySets = if (exercise.laterality == "Unilateral") {
                            firstRoundSets.filter { it.side == "Right" }
                        } else {
                            firstRoundSets
                        }

                        // ループ内種目カード（左ボーダー付き）
                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // 左のオレンジボーダー
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(cs.tertiary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            // 種目カード
                            ProgramConfirmExerciseCard(
                                exerciseIndex = exerciseIndex,
                                displayNumber = exerciseDisplayNumbers[exerciseIndex] ?: (exerciseIndex + 1),
                                exercise = exercise,
                                programExercise = pe,
                                sets = displaySets,
                                allSets = session.sets,
                                isExpanded = exerciseIndex in expandedExercises,
                                loopRounds = null,  // ループヘッダーで表示するのでここでは不要
                                onToggleExpanded = { onToggleExerciseExpanded(exerciseIndex) },
                                onUpdateValue = onUpdateTargetValue,
                                onUpdateInterval = { newInterval ->
                                    onUpdateInterval(exerciseIndex, newInterval)
                                },
                                onUpdateSetCount = { newSetCount ->
                                    onUpdateSetCount(exerciseIndex, newSetCount)
                                },
                                onUpdateWeightG = onUpdateSetWeightG,
                                onUpdateDistanceCm = onUpdateSetDistanceCm,
                                onUpdateAssistanceG = onUpdateSetAssistanceG
                            )
                        }
                    }
                }
            }
        }
    }
}


private fun parseProgramDistanceCmValue(input: String): Int? {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed == "-") return null
    return trimmed.toIntOrNull()
}

private fun parseProgramWeightGValue(input: String): Int? {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed == ".") return null
    val kg = trimmed.toDoubleOrNull() ?: return null
    return (kg * 1000).toInt()
}

private const val REST_STEP_SECONDS = 5

/**
 * One labelled stepper line: the label, then "− value +". At large text the stepper wraps below the label as a
 * whole, so the label and the value never break into separate words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepperLine(
    label: String,
    value: String,
    canDecrement: Boolean,
    onMinus: () -> Boolean,
    onPlus: () -> Boolean,
    modifier: Modifier = Modifier,
    valueWidth: Dp = 56.dp,
) {
    val cs = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 13.sp, color = cs.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberStepButton(increment = false, contentDescription = null, enabled = canDecrement, size = 32.dp, onStep = onMinus)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(valueWidth),
            )
            NumberStepButton(increment = true, contentDescription = null, size = 32.dp, onStep = onPlus)
        }
    }
}

@Composable
private fun OrangeCircleStepButton(
    label: String,
    enabled: Boolean = true,
    onStep: () -> Unit
) {
    NumberStepButton(increment = label == "+", contentDescription = null, enabled = enabled) { onStep(); enabled }
}

/**
 * A label, a − value + stepper and, at the end, last time's value. The label takes whatever width is
 * left and may wrap; at large text it moves above the stepper, so nothing is squeezed or cut off.
 */
@Composable
private fun UnifiedStepperRow(
    label: String,
    valueText: String,
    onValueTextChange: (String) -> Unit,
    keyboardType: KeyboardType,
    previousText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    val labelText: @Composable (Modifier) -> Unit = { modifier ->
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = modifier)
    }
    val stepper: @Composable () -> Unit = {
        OrangeCircleStepButton(label = "−", enabled = minusEnabled, onStep = onMinus)
        BasicTextField(
            value = valueText,
            onValueChange = onValueTextChange,
            // A fixed width: an unweighted text field would take all the room the label needs.
            modifier = Modifier.width(if (isLargeFontScale()) 96.dp else 56.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = cs.onSurface
            )
        )
        OrangeCircleStepButton(label = "+", onStep = onPlus)
    }
    val previous: @Composable () -> Unit = {
        Text(
            text = previousText,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 32.dp)
        )
    }
    if (isLargeFontScale()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            labelText(Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                stepper()
                Spacer(Modifier.weight(1f))
                previous()
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            labelText(Modifier.weight(1f))
            stepper()
            previous()
        }
    }
}
