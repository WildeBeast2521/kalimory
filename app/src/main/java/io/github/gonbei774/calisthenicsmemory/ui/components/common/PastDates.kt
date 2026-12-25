package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.util.AppClock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import java.time.LocalDate

/** A date picker for something already done: nothing after [today] can be chosen. */
@OptIn(ExperimentalMaterial3Api::class)
class PastDates(private val today: LocalDate = AppClock.today()) : SelectableDates {
    // The picker counts days in UTC.
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.toEpochDay() * 86_400_000
    override fun isSelectableYear(year: Int) = year <= today.year
}
