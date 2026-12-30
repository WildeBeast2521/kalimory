package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.BackupDao
import io.github.gonbei774.calisthenicsmemory.data.BackupSnapshot
import io.github.gonbei774.calisthenicsmemory.data.EquipmentPreferences
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupSettings
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupSettingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = BackupSettings(context)
    private val files = listOf(
        "workout_preferences", "theme_preferences", "language_preferences", "progression_preferences", "equipment_preferences",
    )

    private fun prefs(file: String) = context.getSharedPreferences(file, Context.MODE_PRIVATE)
    private fun clear() = files.forEach { prefs(it).edit().clear().commit() }
    private fun json(text: String) = Json.parseToJsonElement(text) as JsonObject

    /** Every setting away from its default. */
    private val changed = json(
        """{"startCountdownSeconds":0,"restSeconds":90,"holdSoundSeconds":7,"startCountdownEnabled":false,
        "restEnabled":false,"prefillPrevious":false,"warmUpSets":true,"effortRating":true,"finishAutomatically":true,
        "tapToStart":true,"tapNumberToCount":true,"breathingGuide":true,"repCount":false,"flash":true,
        "keepScreenOn":false,"setDoneVibration":false,"countdownVibration":true,"spokenCues":true,"countSound":false,
        "holdSound":false,"theme":"amoled","contrast":"high","dynamicColor":true,"reduceMotion":true,"firstDayOfWeek":7,
        "language":"de","weeklyGoal":4,"showSuggestions":false,"unfollowedChains":["pull","push"],
        "ownedEquipment":["FROM_A_NEWER_VERSION"]}""",
    )

    @Test fun `every setting comes back after a reset`() {
        val defaults = settings.read()
        changed.forEach { (name, value) -> assertTrue("$name is still the default", defaults[name] != value) }
        assertEquals(changed.keys, defaults.keys)
        settings.apply(changed)
        assertEquals(changed, settings.read())
        assertEquals(changed.size, settings.count(changed))
        settings.apply(defaults)
        assertEquals(defaults, settings.read())
    }

    @Test fun `every preference key is backed up or deliberately left out`() {
        val leftOut = setOf("spoken_cues_problem", "dismissed_date", "dismissed_chains")
        clear()
        settings.apply(changed)
        val written = files.flatMap { prefs(it).all.keys }.toSet()
        val keys = listOf("Workout", "Theme", "Language", "Progression", "Equipment").flatMap { name ->
            Class.forName("io.github.gonbei774.calisthenicsmemory.data.${name}Preferences").declaredFields
                .filter { it.name.startsWith("KEY_") }
                .map { it.isAccessible = true; it.get(null) as String }
        }
        assertTrue(keys.size > 25)
        assertEquals(emptyList<String>(), keys.filter { it !in written && it !in leftOut })
    }

    @Test fun `a new preference file needs a decision about backups`() {
        val using = File("src/main/java").walk()
            .filter { it.isFile && "getSharedPreferences(" in it.readText() }
            .map { it.name }.sorted().toList()
        assertEquals(
            listOf(
                // The three sync files hold this device's own sync state, which must not travel.
                "BackupPreferences.kt", "EquipmentPreferences.kt", "FolderSyncController.kt", "KalimorySync.kt",
                "LanguagePreferences.kt", "OnboardingPreferences.kt",
                "ProgressionPreferences.kt", "SavedWorkoutState.kt", "SyncStore.kt", "ThemePreferences.kt", "WidgetSnapshot.kt",
                "WorkoutPreferences.kt",
            ),
            using,
        )
    }

    @Test fun `a bad value leaves that setting and applies the rest`() {
        val before = settings.read()
        settings.apply(
            json(
                """{"restSeconds":0,"holdSoundSeconds":"9","flash":"true","theme":"neon","language":3,
                "unfollowedChains":[1],"ownedEquipment":"none","unknown":true,"weeklyGoal":3}""",
            ),
        )
        assertEquals(JsonObject(before + ("weeklyGoal" to JsonPrimitive(3))), settings.read())
        settings.apply(JsonPrimitive("not an object"))
        settings.apply(null)
        assertEquals(JsonPrimitive(3), settings.read()["weeklyGoal"])
    }

    @Test fun `unknown equipment survives an edit, and never chosen differs from none`() {
        val equipment = EquipmentPreferences(context)
        settings.apply(changed)
        equipment.setOwned(setOf(Equipment.entries.first()))
        assertEquals(setOf("FROM_A_NEWER_VERSION", Equipment.entries.first().name), equipment.ownedNames())
        settings.apply(json("""{"ownedEquipment":[]}"""))
        assertEquals(emptySet<Equipment>(), equipment.owned())
        settings.apply(json("""{"ownedEquipment":null}"""))
        assertNull(equipment.owned())
    }

    private val empty = BackupData(
        version = BackupService.CURRENT_VERSION, exportDate = "2026-12-29T08:00:00", app = BackupService.APP_NAME,
        groups = emptyList(), exercises = emptyList(), records = emptyList(),
    )

    @Test fun `a restore applies the settings of the file, and an older file changes none`() = runBlocking {
        val service = BackupService(mock<BackupDao>(), settings = settings)
        val before = settings.read()
        val old = (service.parse(Json.encodeToString(empty)) as BackupResult.Success).value.data
        assertTrue(service.restore(old) is BackupResult.Success)
        assertEquals(before, settings.read())

        val file = Json.encodeToString(empty.copy(settings = changed))
        val new = (service.parse(file) as BackupResult.Success).value.data
        assertTrue(service.restore(new) is BackupResult.Success)
        assertEquals(changed, settings.read())
    }

    @Test fun `an export carries the current settings`() = runBlocking {
        val none = BackupSnapshot(
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(),
        )
        val dao = mock<BackupDao> { onBlocking { snapshot() } doReturn none }
        settings.apply(changed)
        val exported = (BackupService(dao, settings = settings).export() as BackupResult.Success).value
        assertEquals(changed, Json.parseToJsonElement(exported.json).jsonObject["settings"])
    }

    @Test fun `a failed restore changes no settings`() = runBlocking {
        val dao = mock<BackupDao> { onBlocking { replaceAll(any()) } doThrow IllegalStateException("disk full") }
        val before = settings.read()
        assertTrue(BackupService(dao, settings = settings).restore(empty.copy(settings = changed)) is BackupResult.Failure)
        assertEquals(before, settings.read())
    }
}
