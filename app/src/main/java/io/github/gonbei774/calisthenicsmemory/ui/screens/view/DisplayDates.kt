package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import java.util.TimeZone
import java.util.Date
import java.time.LocalTime
import androidx.compose.ui.platform.LocalContext
import android.text.format.DateFormat
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A stored ISO date ("2026-09-25") in the user's locale ("Sep 25, 2026"); the raw text if it is not a date. */
fun formatStoredDate(isoDate: String, locale: Locale): String =
    runCatching { formatDate(LocalDate.parse(isoDate), locale) }.getOrDefault(isoDate)

fun formatDate(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

/** A time as the phone shows its own clock: 24 hours, or 12 with AM and PM. */
fun formatTime(context: Context, time: LocalTime): String {
    val format = DateFormat.getTimeFormat(context)
    // Read and written in UTC, so no change of clocks moves the minute.
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(time.toSecondOfDay() * 1_000L))
}

/** A stored "18:30" by [formatTime]; the raw text if it is not a time. */
fun formatStoredTime(context: Context, time: String): String =
    runCatching { formatTime(context, LocalTime.parse(time)) }.getOrDefault(time)

/** The stored date and minute, in the current locale. */
@Composable
fun displayDateTime(isoDate: String, time: String): String =
    "${formatStoredDate(isoDate, LocalConfiguration.current.locales[0])} ${formatStoredTime(LocalContext.current, time)}"
