package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import androidx.core.content.edit
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment

/** The "what I own" profile: the equipment the user has, or null until they choose. */
class EquipmentPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Null until the user has chosen; an empty set means bodyweight only. Unknown names are ignored. */
    fun owned(): Set<Equipment>? =
        if (!prefs.contains(KEY_OWNED)) null
        else prefs.getStringSet(KEY_OWNED, null).orEmpty().mapNotNull { name -> Equipment.entries.firstOrNull { it.name == name } }.toSet()

    /** Null forgets the choice, so every step is shown again. Names this version does not know stay. */
    fun setOwned(owned: Set<Equipment>?) = setOwnedNames(owned?.let { chosen ->
        chosen.map { it.name }.toSet() + ownedNames().orEmpty().filter { name -> Equipment.entries.none { it.name == name } }
    })

    /** The stored names, unknown ones included, for backups. */
    fun ownedNames(): Set<String>? = if (!prefs.contains(KEY_OWNED)) null else prefs.getStringSet(KEY_OWNED, null).orEmpty()

    fun setOwnedNames(names: Set<String>?) = prefs.edit {
        if (names == null) remove(KEY_OWNED) else putStringSet(KEY_OWNED, names)
    }

    private companion object {
        const val PREFS_NAME = "equipment_preferences"
        const val KEY_OWNED = "owned"
    }
}
