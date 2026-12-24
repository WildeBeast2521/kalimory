package io.github.gonbei774.calisthenicsmemory.service

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.workout.SpokenCue
import io.github.gonbei774.calisthenicsmemory.workout.SpokenSet
import io.github.gonbei774.calisthenicsmemory.workout.text
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What is said, in the app's language: counts agree with their noun, and a side is named. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en")
class SpokenCueWordsTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    private fun labels(locale: Locale) = AndroidSpokenCueLabels(
        application.createConfigurationContext(Configuration(application.resources.configuration).apply { setLocale(locale) }),
    )

    @Test fun `english`() {
        val en = labels(Locale.ENGLISH)
        assertEquals("Set 2 of 3", SpokenCue.Set(SpokenSet(2, 3, null)).text(en))
        assertEquals("Set 1 of 3, Left", SpokenCue.Set(SpokenSet(1, 3, "Left")).text(en))
        assertEquals("Rest, 45 seconds", SpokenCue.Rest(45).text(en))
        assertEquals("Rest, 1 second", SpokenCue.Rest(1).text(en))
        assertEquals("Rest, 4 minutes", SpokenCue.Rest(240).text(en))
        assertEquals("Rest, 1 minute 30 seconds", SpokenCue.Rest(90).text(en))
        assertEquals("Work, 30 seconds", SpokenCue.Work(30).text(en))
    }

    @Test fun `russian counts agree with the noun`() {
        val ru = labels(Locale("ru"))
        assertEquals("Отдых, 21 секунда", SpokenCue.Rest(21).text(ru))
        assertEquals("Отдых, 22 секунды", SpokenCue.Rest(22).text(ru))
        assertEquals("Отдых, 25 секунд", SpokenCue.Rest(25).text(ru))
        assertEquals("Отдых, 2 минуты", SpokenCue.Rest(120).text(ru))
    }

    @Test fun `arabic uses its dual and its joining word`() {
        val ar = labels(Locale("ar"))
        assertEquals("راحة، دقيقتان", SpokenCue.Rest(120).text(ar))
        assertEquals("راحة، دقيقة واحدة و٣٠ ثانية", SpokenCue.Rest(90).text(ar))
    }

    @Test fun `persian keeps the noun singular and joins with its own word`() {
        val fa = labels(Locale.forLanguageTag("fa-u-nu-latn"))
        assertEquals("استراحت، 2 دقیقه", SpokenCue.Rest(120).text(fa))
        assertEquals("استراحت، 1 دقیقه و 30 ثانیه", SpokenCue.Rest(90).text(fa))
    }

    @Test fun `a language the app has no strings for is spoken in english`() {
        assertEquals(Locale.ENGLISH, AndroidCueSpeaker.spokenLocale(Locale("hi")))
        assertEquals(Locale("de", "AT"), AndroidCueSpeaker.spokenLocale(Locale("de", "AT")))
    }
}
