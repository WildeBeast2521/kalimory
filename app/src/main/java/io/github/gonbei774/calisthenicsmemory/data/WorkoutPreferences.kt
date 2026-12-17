package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * ワークアウト設定の保存・読み込みを管理するクラス
 */
class WorkoutPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * 開始カウントダウンの秒数を取得
     * @return 開始カウントダウン秒数（デフォルト: 5秒）
     */
    fun getStartCountdown(): Int {
        return prefs.getInt(KEY_START_COUNTDOWN, DEFAULT_START_COUNTDOWN)
    }

    /**
     * 開始カウントダウンの秒数を保存
     * @param seconds 保存する秒数
     */
    /** The countdown before a set, honouring the switch: 0 (no countdown) when it is off. */
    fun effectiveStartCountdown(): Int = if (isStartCountdownEnabled()) getStartCountdown() else 0

    fun setStartCountdown(seconds: Int) {
        prefs.edit { putInt(KEY_START_COUNTDOWN, seconds) }
    }

    /**
     * セット間インターバルの秒数を取得
     * @return セット間インターバル秒数（デフォルト: 240秒）
     */
    fun getSetInterval(): Int {
        return prefs.getInt(KEY_SET_INTERVAL, DEFAULT_SET_INTERVAL)
    }

    /**
     * セット間インターバルの秒数を保存
     * @param seconds 保存する秒数
     */
    fun setSetInterval(seconds: Int) {
        prefs.edit { putInt(KEY_SET_INTERVAL, seconds) }
    }

    /**
     * 開始カウントダウンの有効/無効を取得
     * @return 有効: true, 無効: false（デフォルト: true）
     */
    fun isStartCountdownEnabled(): Boolean {
        return prefs.getBoolean(KEY_START_COUNTDOWN_ENABLED, true)
    }

    /**
     * 開始カウントダウンの有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setStartCountdownEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_START_COUNTDOWN_ENABLED, enabled) }
    }

    /**
     * セット間インターバルの有効/無効を取得
     * @return 有効: true, 無効: false（デフォルト: true）
     */
    fun isSetIntervalEnabled(): Boolean {
        return prefs.getBoolean(KEY_SET_INTERVAL_ENABLED, true)
    }

    /**
     * セット間インターバルの有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setSetIntervalEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SET_INTERVAL_ENABLED, enabled) }
    }

    /**
     * LEDフラッシュ通知の有効/無効を取得
     * @return 有効: true, 無効: false（デフォルト: false）
     */
    fun isFlashNotificationEnabled(): Boolean {
        return prefs.getBoolean(KEY_FLASH_NOTIFICATION_ENABLED, false)
    }

    /**
     * LEDフラッシュ通知の有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setFlashNotificationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_FLASH_NOTIFICATION_ENABLED, enabled) }
    }

    /**
     * 画面オン維持の有効/無効を取得
     * @return 有効: true, 無効: false. On by default: a workout timer should stay visible.
     */
    fun isKeepScreenOnEnabled(): Boolean {
        return prefs.getBoolean(KEY_KEEP_SCREEN_ON_ENABLED, true)
    }

    /**
     * 画面オン維持の有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setKeepScreenOnEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_SCREEN_ON_ENABLED, enabled) }
    }

    /** A timed set waits for a tap before its clock starts (default: off). */
    fun isTapToStartEnabled(): Boolean = prefs.getBoolean(KEY_TAP_TO_START, false)

    fun setTapToStartEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_TAP_TO_START, enabled) }
    }

    /** A short vibration when a set is done (default: on). The system's touch feedback setting still applies. */
    fun isSetDoneVibrationEnabled(): Boolean {
        return prefs.getBoolean(KEY_SET_DONE_VIBRATION_ENABLED, true)
    }

    fun setSetDoneVibrationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SET_DONE_VIBRATION_ENABLED, enabled) }
    }

    /** A short vibration with each countdown beep and the go cue (default: off). Touch feedback still applies. */
    fun isCountdownVibrationEnabled(): Boolean {
        return prefs.getBoolean(KEY_COUNTDOWN_VIBRATION_ENABLED, false)
    }

    fun setCountdownVibrationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_COUNTDOWN_VIBRATION_ENABLED, enabled) }
    }

    /**
     * 前回記録のプリフィルの有効/無効を取得
     * 記録画面とワークアウト画面の両方に適用される
     * @return 有効: true, 無効: false（デフォルト: true）
     */
    fun isPrefillPreviousRecordEnabled(): Boolean {
        return prefs.getBoolean(KEY_PREFILL_PREVIOUS_RECORD, true)
    }

    /**
     * 前回記録のプリフィルの有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setPrefillPreviousRecordEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PREFILL_PREVIOUS_RECORD, enabled) }
    }

    /** Whether sets can be marked as warm-ups (ADR 0012); off by default. Turning it off hides the control only. */
    fun isWarmUpMarkingEnabled(): Boolean = prefs.getBoolean(KEY_WARM_UP_MARKING, false)

    fun setWarmUpMarkingEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_WARM_UP_MARKING, enabled) }
    }

    /** Whether a set's effort can be rated (ADR 0012); off by default. Turning it off hides the control only. */
    /** Whether the phone says the set and the rest time aloud (#174); off until the person turns it on. */
    fun isSpokenCuesEnabled(): Boolean = prefs.getBoolean(KEY_SPOKEN_CUES, false)

    fun setSpokenCuesEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SPOKEN_CUES, enabled) }
    }

    /** Set when the last try to speak found no offline voice for the language, so Settings can say why it is silent. */
    fun hasSpokenCuesProblem(): Boolean = prefs.getBoolean(KEY_SPOKEN_CUES_PROBLEM, false)

    fun setSpokenCuesProblem(problem: Boolean) {
        prefs.edit { putBoolean(KEY_SPOKEN_CUES_PROBLEM, problem) }
    }

    fun isEffortRatingEnabled(): Boolean = prefs.getBoolean(KEY_EFFORT_RATING, false)

    fun setEffortRatingEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_EFFORT_RATING, enabled) }
    }

    /**
     * オートモード（自動/手動）を取得
     * @return 自動: true, 手動: false（デフォルト: false）
     */
    fun isAutoMode(): Boolean {
        return prefs.getBoolean(KEY_TIMER_MODE_AUTO, false)
    }

    /**
     * オートモード（自動/手動）を保存
     * @param auto 自動: true, 手動: false
     */
    fun setAutoMode(auto: Boolean) {
        prefs.edit { putBoolean(KEY_TIMER_MODE_AUTO, auto) }
    }

    /**
     * ダイナミック種目の数え上げ音の有効/無効を取得
     * @return 有効: true, 無効: false（デフォルト: true）
     */
    fun isDynamicCountSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_DYNAMIC_COUNT_SOUND_ENABLED, true)
    }

    /**
     * ダイナミック種目の数え上げ音の有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setDynamicCountSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COUNT_SOUND_ENABLED, enabled) }
    }

    /**
     * アイソメトリック種目の間隔通知音の有効/無効を取得
     * @return 有効: true, 無効: false（デフォルト: true）
     */
    fun isIsometricIntervalSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED, true)
    }

    /**
     * アイソメトリック種目の間隔通知音の有効/無効を保存
     * @param enabled 有効: true, 無効: false
     */
    fun setIsometricIntervalSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED, enabled) }
    }

    /**
     * アイソメトリック種目の間隔通知秒数を取得
     * @return 間隔秒数（デフォルト: 10秒）
     */
    fun getIsometricIntervalSeconds(): Int {
        return prefs.getInt(KEY_ISOMETRIC_INTERVAL_SECONDS, DEFAULT_ISOMETRIC_INTERVAL_SECONDS)
    }

    /**
     * アイソメトリック種目の間隔通知秒数を保存
     * @param seconds 間隔秒数
     */
    fun setIsometricIntervalSeconds(seconds: Int) {
        prefs.edit { putInt(KEY_ISOMETRIC_INTERVAL_SECONDS, seconds) }
    }

    companion object {
        private const val PREFS_NAME = "workout_preferences"
        private const val KEY_START_COUNTDOWN = "start_countdown"
        private const val KEY_SET_INTERVAL = "set_interval"
        private const val KEY_START_COUNTDOWN_ENABLED = "start_countdown_enabled"
        private const val KEY_SET_INTERVAL_ENABLED = "set_interval_enabled"
        private const val KEY_FLASH_NOTIFICATION_ENABLED = "flash_notification_enabled"
        private const val KEY_KEEP_SCREEN_ON_ENABLED = "keep_screen_on_enabled"
        private const val KEY_SET_DONE_VIBRATION_ENABLED = "set_done_vibration_enabled"
        private const val KEY_COUNTDOWN_VIBRATION_ENABLED = "countdown_vibration_enabled"
        private const val KEY_PREFILL_PREVIOUS_RECORD = "prefill_previous_record"
        private const val KEY_WARM_UP_MARKING = "warmup_sets_enabled"
        private const val KEY_EFFORT_RATING = "effort_rating_enabled"
        private const val KEY_TAP_TO_START = "timed_tap_to_start"
        private const val KEY_SPOKEN_CUES = "spoken_cues_enabled"
        private const val KEY_SPOKEN_CUES_PROBLEM = "spoken_cues_problem"
        private const val KEY_TIMER_MODE_AUTO = "timer_mode_auto"
        private const val KEY_DYNAMIC_COUNT_SOUND_ENABLED = "dynamic_count_sound_enabled"
        private const val KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED = "isometric_interval_sound_enabled"
        private const val KEY_ISOMETRIC_INTERVAL_SECONDS = "isometric_interval_seconds"

        const val DEFAULT_START_COUNTDOWN = 5
        const val DEFAULT_SET_INTERVAL = 240
        const val MAX_SET_INTERVAL = 600  // 10分
        const val DEFAULT_ISOMETRIC_INTERVAL_SECONDS = 10
    }
}
