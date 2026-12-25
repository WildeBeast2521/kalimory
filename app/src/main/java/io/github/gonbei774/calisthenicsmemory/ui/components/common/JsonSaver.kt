package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.json.Json

/** Keeps a draft in `rememberSaveable`, so an editor survives a new font size, a language change or the process ending in the background. */
inline fun <reified T> jsonSaver(): Saver<T, String> = Saver(save = { Json.encodeToString(it) }, restore = { Json.decodeFromString<T>(it) })
