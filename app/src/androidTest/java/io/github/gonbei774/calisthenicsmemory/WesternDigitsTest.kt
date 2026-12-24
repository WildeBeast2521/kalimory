package io.github.gonbei774.calisthenicsmemory

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppLanguage
import io.github.gonbei774.calisthenicsmemory.data.LanguagePreferences
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Arabic and Persian show Western digits (docs/ux.md). Needs Android's ICU, so it runs on a device. */
class WesternDigitsTest {
    @Test
    fun numbersInStringsAreWestern() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = LanguagePreferences(context)
        val chosen = preferences.getLanguage()
        val default = Locale.getDefault()
        try {
            listOf(AppLanguage.ARABIC, AppLanguage.PERSIAN).forEach { language ->
                preferences.setLanguage(language)
                val line = withAppLanguage(context).getString(R.string.today_week_summary, 2, 4)
                assertTrue(line, "2" in line && "4" in line)
            }
        } finally {
            preferences.setLanguage(chosen)
            Locale.setDefault(default)
        }
    }
}
