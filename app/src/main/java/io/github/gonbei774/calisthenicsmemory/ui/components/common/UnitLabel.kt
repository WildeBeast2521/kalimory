package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R

/** The unit to print beside [value]: "1 rep", not "1 reps". Other units pass through. */
@Composable
fun unitFor(value: Int, unit: String): String =
    if (value == 1 && unit == stringResource(R.string.unit_reps)) stringResource(R.string.unit_rep) else unit
