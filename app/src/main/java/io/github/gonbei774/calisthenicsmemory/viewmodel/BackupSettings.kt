package io.github.gonbei774.calisthenicsmemory.viewmodel

import android.content.Context
import io.github.gonbei774.calisthenicsmemory.data.AppLanguage
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.ContrastSetting
import io.github.gonbei774.calisthenicsmemory.data.EquipmentPreferences
import io.github.gonbei774.calisthenicsmemory.data.LanguagePreferences
import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import io.github.gonbei774.calisthenicsmemory.data.ThemePreferences
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import java.time.DayOfWeek
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The settings a full backup carries, under `settings`. Each is read on its own, so a bad value
 * leaves that one setting unchanged. What stays out belongs to this phone: the backup folder and
 * dates, one-time prompts, dismissals, unfinished workouts and widget contents.
 */
class BackupSettings(context: Context) {
    private val workout = WorkoutPreferences(context)
    private val theme = ThemePreferences(context)
    private val language = LanguagePreferences(context)
    private val progression = ProgressionPreferences(context)
    private val equipment = EquipmentPreferences(context)

    /** [parse] returns the write to do, or null when the value is not acceptable. */
    private class Setting(val name: String, val read: () -> JsonElement, val parse: (JsonElement) -> (() -> Unit)?)

    private val settings = listOf(
        number("startCountdownSeconds", 0..600, workout::getStartCountdown, workout::setStartCountdown),
        number("restSeconds", 1..WorkoutPreferences.MAX_SET_INTERVAL, workout::getSetInterval, workout::setSetInterval),
        number("holdSoundSeconds", 1..999, workout::getIsometricIntervalSeconds, workout::setIsometricIntervalSeconds),
        flag("startCountdownEnabled", workout::isStartCountdownEnabled, workout::setStartCountdownEnabled),
        flag("restEnabled", workout::isSetIntervalEnabled, workout::setSetIntervalEnabled),
        flag("prefillPrevious", workout::isPrefillPreviousRecordEnabled, workout::setPrefillPreviousRecordEnabled),
        flag("warmUpSets", workout::isWarmUpMarkingEnabled, workout::setWarmUpMarkingEnabled),
        flag("effortRating", workout::isEffortRatingEnabled, workout::setEffortRatingEnabled),
        flag("finishAutomatically", workout::isAutoMode, workout::setAutoMode),
        flag("tapToStart", workout::isTapToStartEnabled, workout::setTapToStartEnabled),
        flag("tapNumberToCount", workout::isTapNumberToCountEnabled, workout::setTapNumberToCountEnabled),
        flag("breathingGuide", workout::isBreathingGuideEnabled, workout::setBreathingGuideEnabled),
        flag("repCount", workout::isRepCountEnabled, workout::setRepCountEnabled),
        flag("flash", workout::isFlashNotificationEnabled, workout::setFlashNotificationEnabled),
        flag("keepScreenOn", workout::isKeepScreenOnEnabled, workout::setKeepScreenOnEnabled),
        flag("setDoneVibration", workout::isSetDoneVibrationEnabled, workout::setSetDoneVibrationEnabled),
        flag("countdownVibration", workout::isCountdownVibrationEnabled, workout::setCountdownVibrationEnabled),
        flag("spokenCues", workout::isSpokenCuesEnabled, workout::setSpokenCuesEnabled),
        flag("countSound", workout::isDynamicCountSoundEnabled, workout::setDynamicCountSoundEnabled),
        flag("holdSound", workout::isIsometricIntervalSoundEnabled, workout::setIsometricIntervalSoundEnabled),
        code("theme", AppTheme.entries, AppTheme::code, theme::getTheme, theme::setTheme),
        code("contrast", ContrastSetting.entries, ContrastSetting::code, theme::getContrast, theme::setContrast),
        flag("dynamicColor", theme::isDynamicColor, theme::setDynamicColor),
        flag("reduceMotion", theme::isReduceMotion, theme::setReduceMotion),
        // 0 is Automatic, or no goal.
        number("firstDayOfWeek", 0..7, { theme.getFirstDayOfWeek()?.value ?: 0 }) { day ->
            theme.setFirstDayOfWeek(if (day == 0) null else DayOfWeek.of(day))
        },
        code("language", AppLanguage.entries, AppLanguage::code, language::getLanguage, language::setLanguage),
        number("weeklyGoal", 0..7, { progression.weeklyGoal() ?: 0 }, progression::setWeeklyGoal),
        flag("showSuggestions", progression::showSuggestions, progression::setShowSuggestions),
        Setting("unfollowedChains", { names(progression.unfollowedChains()) }) { value ->
            names(value)?.let { { progression.setUnfollowedChains(it) } }
        },
        // Null is "never chosen", which differs from an empty list: body weight only.
        Setting("ownedEquipment", { equipment.ownedNames()?.let(::names) ?: JsonNull }) { value ->
            if (value == JsonNull) ({ equipment.setOwnedNames(null) })
            else names(value)?.let { { equipment.setOwnedNames(it) } }
        },
    )

    fun read(): JsonObject = JsonObject(settings.associate { it.name to it.read() })

    /** How many of [values] a restore would apply. */
    fun count(values: JsonElement?): Int = writes(values).size

    fun apply(values: JsonElement?) = writes(values).forEach { it() }

    private fun writes(values: JsonElement?): List<() -> Unit> {
        val given = values as? JsonObject ?: return emptyList()
        return settings.mapNotNull { setting -> given[setting.name]?.let(setting.parse) }
    }

    private fun flag(name: String, get: () -> Boolean, set: (Boolean) -> Unit) =
        Setting(name, { JsonPrimitive(get()) }) { value ->
            (value as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull?.let { { set(it) } }
        }

    private fun number(name: String, range: IntRange, get: () -> Int, set: (Int) -> Unit) =
        Setting(name, { JsonPrimitive(get()) }) { value ->
            (value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull?.takeIf { it in range }?.let { { set(it) } }
        }

    private fun <T> code(name: String, all: List<T>, codeOf: (T) -> String, get: () -> T, set: (T) -> Unit) =
        Setting(name, { JsonPrimitive(codeOf(get())) }) { value ->
            val given = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
            all.firstOrNull { codeOf(it) == given }?.let { { set(it) } }
        }

    private fun names(value: Set<String>) = JsonArray(value.sorted().map(::JsonPrimitive))

    /** Unknown names are kept: a newer version wrote them. */
    private fun names(value: JsonElement): Set<String>? {
        val list = value as? JsonArray ?: return null
        if (list.size > MAX_NAMES) return null
        return list.map { item ->
            (item as? JsonPrimitive)?.takeIf { it.isString && it.content.length <= MAX_NAME_LENGTH }?.content ?: return null
        }.toSet()
    }

    private companion object {
        const val MAX_NAMES = 200
        const val MAX_NAME_LENGTH = 100
    }
}
