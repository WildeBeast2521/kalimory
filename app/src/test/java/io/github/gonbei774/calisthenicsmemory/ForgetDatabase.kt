package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.AppDatabase

/**
 * Gives the next test a fresh database without closing this one. ViewModels a test leaves behind
 * still read it, and reading a closed database throws into whichever test runs next.
 */
internal fun forgetDatabase() {
    AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
}
