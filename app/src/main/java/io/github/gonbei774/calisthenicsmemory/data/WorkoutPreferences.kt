package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Saves and reads the workout settings.
 */
class WorkoutPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * @return the start countdown in seconds (default 5)
     */
    fun getStartCountdown(): Int {
        return prefs.getInt(KEY_START_COUNTDOWN, DEFAULT_START_COUNTDOWN)
    }

    /**
     * @param seconds the seconds to save
     */
    /** The countdown before a set, honouring the switch: 0 (no countdown) when it is off. */
    fun effectiveStartCountdown(): Int = if (isStartCountdownEnabled()) getStartCountdown() else 0

    fun setStartCountdown(seconds: Int) {
        prefs.edit { putInt(KEY_START_COUNTDOWN, seconds) }
    }

    /**
     * @return the rest between sets in seconds (default 240)
     */
    fun getSetInterval(): Int {
        return prefs.getInt(KEY_SET_INTERVAL, DEFAULT_SET_INTERVAL)
    }

    /**
     * @param seconds the seconds to save
     */
    fun setSetInterval(seconds: Int) {
        prefs.edit { putInt(KEY_SET_INTERVAL, seconds) }
    }

    /**
     * @return true when on (the default)
     */
    fun isStartCountdownEnabled(): Boolean {
        return prefs.getBoolean(KEY_START_COUNTDOWN_ENABLED, true)
    }

    /**
     * @param enabled true when on
     */
    fun setStartCountdownEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_START_COUNTDOWN_ENABLED, enabled) }
    }

    /**
     * @return true when on (the default)
     */
    fun isSetIntervalEnabled(): Boolean {
        return prefs.getBoolean(KEY_SET_INTERVAL_ENABLED, true)
    }

    /**
     * @param enabled true when on
     */
    fun setSetIntervalEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SET_INTERVAL_ENABLED, enabled) }
    }

    /**
     * @return true when on (default false)
     */
    fun isFlashNotificationEnabled(): Boolean {
        return prefs.getBoolean(KEY_FLASH_NOTIFICATION_ENABLED, false)
    }

    /**
     * @param enabled true when on
     */
    fun setFlashNotificationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_FLASH_NOTIFICATION_ENABLED, enabled) }
    }

    /**
     * @return true when on. On by default: a workout timer should stay visible.
     */
    fun isKeepScreenOnEnabled(): Boolean {
        return prefs.getBoolean(KEY_KEEP_SCREEN_ON_ENABLED, true)
    }

    /**
     * @param enabled true when on
     */
    fun setKeepScreenOnEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_SCREEN_ON_ENABLED, enabled) }
    }

    /** A timed set waits for a tap before its clock starts (default: off). */
    fun isTapToStartEnabled(): Boolean = prefs.getBoolean(KEY_TAP_TO_START, false)

    fun setTapToStartEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_TAP_TO_START, enabled) }
    }

    /** The big count is a tap target: a tap adds one rep, a long press takes one off (default: off, docs/ux.md). */
    fun isTapNumberToCountEnabled(): Boolean = prefs.getBoolean(KEY_TAP_NUMBER_TO_COUNT, false)

    fun setTapNumberToCountEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_TAP_NUMBER_TO_COUNT, enabled) }
    }

    /** A soft ring in the rest dial that swells and settles for the breath (default: off, docs/ux.md). */
    fun isBreathingGuideEnabled(): Boolean = prefs.getBoolean(KEY_BREATHING_GUIDE, false)

    fun setBreathingGuideEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_BREATHING_GUIDE, enabled) }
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
     * Whether fields are prefilled from the last record.
     * Applies to both the record and the workout screens.
     * @return true when on (the default)
     */
    fun isPrefillPreviousRecordEnabled(): Boolean {
        return prefs.getBoolean(KEY_PREFILL_PREVIOUS_RECORD, true)
    }

    /**
     * @param enabled true when on
     */
    fun setPrefillPreviousRecordEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PREFILL_PREVIOUS_RECORD, enabled) }
    }

    /** Whether sets can be marked as warm-ups; off by default. Turning it off hides the control only. */
    fun isWarmUpMarkingEnabled(): Boolean = prefs.getBoolean(KEY_WARM_UP_MARKING, false)

    fun setWarmUpMarkingEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_WARM_UP_MARKING, enabled) }
    }

    /** Whether a set's effort can be rated; off by default. Turning it off hides the control only. */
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
     * Auto or manual mode.
     * @return true for auto (default false)
     */
    fun isAutoMode(): Boolean {
        return prefs.getBoolean(KEY_TIMER_MODE_AUTO, false)
    }

    /**
     * @param auto true for auto
     */
    fun setAutoMode(auto: Boolean) {
        prefs.edit { putBoolean(KEY_TIMER_MODE_AUTO, auto) }
    }

    /**
     * The counting sound of rep exercises.
     * @return true when on (the default)
     */
    fun isDynamicCountSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_DYNAMIC_COUNT_SOUND_ENABLED, true)
    }

    /**
     * @param enabled true when on
     */
    fun setDynamicCountSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COUNT_SOUND_ENABLED, enabled) }
    }

    /** Whether reps are counted while the rep timer is off; off is "Simple" counting. */
    fun isRepCountEnabled(): Boolean = prefs.getBoolean(KEY_REP_COUNT, true)

    fun setRepCountEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REP_COUNT, enabled) }
    }

    /**
     * The interval sound of hold exercises.
     * @return true when on (the default)
     */
    fun isIsometricIntervalSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED, true)
    }

    /**
     * @param enabled true when on
     */
    fun setIsometricIntervalSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED, enabled) }
    }

    /**
     * Seconds between interval sounds of a hold.
     * @return the interval in seconds (default 10)
     */
    fun getIsometricIntervalSeconds(): Int {
        return prefs.getInt(KEY_ISOMETRIC_INTERVAL_SECONDS, DEFAULT_ISOMETRIC_INTERVAL_SECONDS)
    }

    /**
     * @param seconds the interval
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
        private const val KEY_TAP_NUMBER_TO_COUNT = "tap_number_to_count"
        private const val KEY_BREATHING_GUIDE = "breathing_guide"
        private const val KEY_SPOKEN_CUES = "spoken_cues_enabled"
        private const val KEY_SPOKEN_CUES_PROBLEM = "spoken_cues_problem"
        private const val KEY_TIMER_MODE_AUTO = "timer_mode_auto"
        private const val KEY_REP_COUNT = "rep_count_enabled"
        private const val KEY_DYNAMIC_COUNT_SOUND_ENABLED = "dynamic_count_sound_enabled"
        private const val KEY_ISOMETRIC_INTERVAL_SOUND_ENABLED = "isometric_interval_sound_enabled"
        private const val KEY_ISOMETRIC_INTERVAL_SECONDS = "isometric_interval_seconds"

        const val DEFAULT_START_COUNTDOWN = 5
        const val DEFAULT_SET_INTERVAL = 240
        const val MAX_SET_INTERVAL = 3600  // an hour, as every other rest
        const val DEFAULT_ISOMETRIC_INTERVAL_SECONDS = 10
    }
}
