package io.github.gonbei774.calisthenicsmemory.data

import androidx.core.content.edit
import android.content.Context
import android.content.SharedPreferences

/**
 * Saves and reads the language setting.
 */
class LanguagePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * @return AppLanguage (SYSTEM, JAPANESE, ENGLISH)
     */
    fun getLanguage(): AppLanguage {
        val languageCode = prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.code)
        return AppLanguage.fromCode(languageCode ?: AppLanguage.SYSTEM.code)
    }

    /**
     * @param language the language to save
     */
    fun setLanguage(language: AppLanguage) {
        prefs.edit { putString(KEY_LANGUAGE, language.code) }
    }

    companion object {
        private const val PREFS_NAME = "language_preferences"
        private const val KEY_LANGUAGE = "app_language"
    }
}

/**
 * The languages the app offers.
 */
enum class AppLanguage(val code: String, val nativeName: String) {
    // Each language is listed in its own name, so a reader finds theirs whatever is showing.
    SYSTEM("system", ""),
    JAPANESE("ja", "日本語"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    GERMAN("de", "Deutsch"),
    CHINESE("zh", "简体中文"),
    FRENCH("fr", "Français"),
    ITALIAN("it", "Italiano"),
    UKRAINIAN("uk", "Українська"),
    RUSSIAN("ru", "Русский"),
    ARABIC("ar", "العربية"),
    PERSIAN("fa", "فارسی");

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.find { it.code == code } ?: SYSTEM
        }
    }
}
