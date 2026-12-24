package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.DayOfWeek

/**
 * Saves and reads the theme setting.
 */
class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * @return AppTheme (SYSTEM, LIGHT, DARK, AMOLED)
     */
    fun getTheme(): AppTheme {
        val themeCode = prefs.getString(KEY_THEME, AppTheme.SYSTEM.code)
        return AppTheme.fromCode(themeCode ?: AppTheme.SYSTEM.code)
    }

    /**
     * @param theme the theme to save
     */
    // MainActivity also hands the choice to the system, so the launch screen matches it.
    fun setTheme(theme: AppTheme) {
        prefs.edit { putString(KEY_THEME, theme.code) }
    }

    /** Whether colours follow the wallpaper (Android 12+); off by default so the app keeps its own palette. */
    fun isDynamicColor(): Boolean = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    /** The chosen first day of the week, or null to follow the language and region. */
    fun getFirstDayOfWeek(): DayOfWeek? =
        prefs.getInt(KEY_FIRST_DAY_OF_WEEK, 0).takeIf { it in 1..7 }?.let { DayOfWeek.of(it) }

    fun setFirstDayOfWeek(day: DayOfWeek?) {
        prefs.edit { if (day == null) remove(KEY_FIRST_DAY_OF_WEEK) else putInt(KEY_FIRST_DAY_OF_WEEK, day.value) }
    }

    /** The chosen contrast level: [ContrastSetting.SYSTEM] follows Android 14's system contrast. */
    fun getContrast(): ContrastSetting = ContrastSetting.fromCode(prefs.getString(KEY_CONTRAST, null))

    fun setContrast(setting: ContrastSetting) {
        prefs.edit { putString(KEY_CONTRAST, setting.code) }
    }

    /** True when the person asked the app to hold still whatever the system says; off follows the system. */
    fun isReduceMotion(): Boolean = prefs.getBoolean(KEY_REDUCE_MOTION, false)

    fun setReduceMotion(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REDUCE_MOTION, enabled) }
    }

    companion object {
        private const val KEY_CONTRAST = "contrast"
        private const val KEY_REDUCE_MOTION = "reduce_motion"
        private const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week"
        private const val PREFS_NAME = "theme_preferences"
        private const val KEY_THEME = "app_theme"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}

/**
 * The themes the app offers.
 */
enum class AppTheme(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    /** Dark with true-black backgrounds, for OLED screens. */
    AMOLED("amoled");

    companion object {
        fun fromCode(code: String): AppTheme {
            return entries.find { it.code == code } ?: SYSTEM
        }
    }
}

/** How much contrast the colours carry (docs/ux.md). */
enum class ContrastSetting(val code: String) {
    SYSTEM("system"), STANDARD("standard"), MEDIUM("medium"), HIGH("high");

    companion object {
        fun fromCode(code: String?): ContrastSetting = entries.find { it.code == code } ?: SYSTEM
    }
}
