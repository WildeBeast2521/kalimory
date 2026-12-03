package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import androidx.core.content.edit
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment

/** The "what I own" profile: the equipment the user has, or null until they choose, and a switch to ignore it. */
class EquipmentPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Null until the user has chosen; an empty set means bodyweight only. Unknown names are ignored. */
    fun owned(): Set<Equipment>? =
        if (!prefs.contains(KEY_OWNED)) null
        else prefs.getStringSet(KEY_OWNED, null).orEmpty().mapNotNull { name -> Equipment.entries.firstOrNull { it.name == name } }.toSet()

    fun setOwned(owned: Set<Equipment>) = prefs.edit { putStringSet(KEY_OWNED, owned.map { it.name }.toSet()) }

    /** Show every step whatever the profile says. */
    fun showEverything(): Boolean = prefs.getBoolean(KEY_SHOW_EVERYTHING, false)

    fun setShowEverything(show: Boolean) = prefs.edit { putBoolean(KEY_SHOW_EVERYTHING, show) }

    private companion object {
        const val PREFS_NAME = "equipment_preferences"
        const val KEY_OWNED = "owned"
        const val KEY_SHOW_EVERYTHING = "show_everything"
    }
}
