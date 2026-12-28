package io.github.gonbei774.calisthenicsmemory.util

import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.util.Log
import io.github.gonbei774.calisthenicsmemory.data.AppLanguage
import io.github.gonbei774.calisthenicsmemory.data.LanguagePreferences
import java.util.Locale

/**
 * [context] in the language chosen in Settings, or unchanged when the app follows the system.
 * Every component with its own base context applies it in attachBaseContext: the application, the
 * activity, and the workout service, whose notification otherwise spoke the phone's language.
 */
// The app ships as one APK with every language inside; there are no language splits to download.
@SuppressLint("AppBundleLocaleChanges")
fun withAppLanguage(context: Context): Context {
    val languagePrefs = LanguagePreferences(context)
    // Android 13 and later list the app under "App languages" in system settings. A language chosen there
    // is adopted, so the two places never disagree; an empty system choice leaves the app's own setting.
    systemChosenLanguage(context)?.let { if (it != languagePrefs.getLanguage()) languagePrefs.setLanguage(it) }
    val selectedLanguage = languagePrefs.getLanguage()

    Log.d("AppLocale", "Selected language: ${selectedLanguage.code}")

    // Nothing to do when following the system.
    if (selectedLanguage == AppLanguage.SYSTEM) {
        Log.d("AppLocale", "Using system language")
        // Before Android 13 switching back leaves the process running with the language chosen before as its default.
        if (defaultReplaced) LocaleList.setDefault(context.resources.configuration.locales)
        defaultReplaced = false
        val system = context.resources.configuration.locales[0]
        return if (system.language in WESTERN_DIGITS) context.inLocale(system) else context
    }

    val locale = when (selectedLanguage) {
        AppLanguage.JAPANESE -> Locale("ja")
        AppLanguage.ENGLISH -> Locale("en")
        AppLanguage.SPANISH -> Locale("es")
        AppLanguage.GERMAN -> Locale("de")
        AppLanguage.CHINESE -> Locale("zh", "CN")
        AppLanguage.FRENCH -> Locale("fr")
        AppLanguage.ITALIAN -> Locale("it")
        AppLanguage.UKRAINIAN -> Locale("uk")
        AppLanguage.RUSSIAN -> Locale("ru")
        AppLanguage.ARABIC -> Locale("ar")
        AppLanguage.PERSIAN -> Locale("fa")
        AppLanguage.SYSTEM -> return context
    }

    Log.d("AppLocale", "Setting locale to: ${locale.language}")
    return context.inLocale(locale)
}

/** Languages whose own digits Android would use; the app writes them with Western digits, like the rest (docs/ux.md). */
private val WESTERN_DIGITS = setOf("ar", "fa")

/** Whether [inLocale] has replaced the process's default locale, which formats numbers and dates. */
private var defaultReplaced = false

@SuppressLint("AppBundleLocaleChanges")
private fun Context.inLocale(locale: Locale): Context {
    val shown = if (locale.language in WESTERN_DIGITS) {
        Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("nu", "latn")
            // The app's dates are Gregorian; Persian date patterns otherwise come from the Persian calendar (year before month).
            .apply { if (locale.language == "fa") setUnicodeLocaleKeyword("ca", "gregory") }
            .build()
    } else {
        locale
    }
    Locale.setDefault(shown)
    defaultReplaced = true
    val config = Configuration(resources.configuration)
    config.setLocale(shown)
    return createConfigurationContext(config)
}

/** The language picked under the system's "App languages" (Android 13+), or null when none is picked there. */
private fun systemChosenLanguage(context: Context): AppLanguage? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales ?: return null
    if (locales.isEmpty) return null
    return AppLanguage.entries.firstOrNull { it != AppLanguage.SYSTEM && it.code == locales[0].language }
}

/** Shows the language chosen in Settings under the system's "App languages" too (Android 13+). */
fun syncSystemAppLanguage(context: Context, language: AppLanguage) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val tag = if (language == AppLanguage.CHINESE) "zh-CN" else language.code
    context.getSystemService(LocaleManager::class.java)?.applicationLocales =
        if (language == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
}
