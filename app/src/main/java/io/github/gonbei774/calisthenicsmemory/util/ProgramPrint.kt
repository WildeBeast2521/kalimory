package io.github.gonbei774.calisthenicsmemory.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.print.PrintManager
import android.text.TextUtils
import android.text.format.DateUtils
import android.util.Log
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import java.time.ZoneId
import java.util.Locale

enum class PrintResult { Started, NoPrintService, Failed }

/** The words of a printed program, read from the app's language resources. */
private class ResourceSheetStrings(private val context: Context) : SheetStrings {
    private val res = context.resources
    override fun sets(count: Int) = res.getQuantityString(R.plurals.set_count, count, count)
    override fun target(value: Int, isHold: Boolean) =
        context.getString(R.string.program_target_format, value, context.getString(if (isHold) R.string.unit_seconds else R.string.unit_reps))
    override val perSide: String = context.getString(R.string.per_side_parenthesis)
    override fun rest(seconds: Int) = context.getString(R.string.program_interval_format, seconds)
    override fun rounds(count: Int) = res.getQuantityString(R.plurals.loop_round_count, count, count)
    override fun supersetSets(count: Int) = res.getQuantityString(R.plurals.superset_set_count, count, count)
    override fun loopRest(seconds: Int) = context.getString(R.string.program_interval_format, seconds)
    override fun estimate(minutes: Int) = context.getString(R.string.program_estimated_time, minutes)
    override fun printed(date: String) = context.getString(R.string.print_sheet_date, date)
}

/**
 * The page being loaded for the sheet; held until it has been handed to the print service, then cleared, so the
 * view cannot be collected before it prints and is not kept afterwards.
 */
@SuppressLint("StaticFieldLeak") // cleared as soon as print() has run, or when loading fails
private var pendingView: WebView? = null

/**
 * Opens the phone's print screen for a program, which also saves it as a PDF. The page is built from
 * the program alone and loaded without network access, scripts or file access; nothing is sent anywhere
 * but to the printer or file the person picks.
 */
fun printProgram(
    activity: Activity,
    program: Program,
    programExercises: List<ProgramExercise>,
    loops: List<ProgramLoop>,
    exercises: Map<Long, Exercise>,
): PrintResult {
    if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PRINTING)) return PrintResult.NoPrintService
    val pairs = programExercises.mapNotNull { pe -> exercises[pe.exerciseId]?.let { pe to it } }
    val items = programSheet(pairs, loops)
    // Resolve every string before the WebView exists: creating one can reset the app's own language override.
    val strings = ResourceSheetStrings(activity)
    val locale = activity.resources.configuration.locales[0] ?: Locale.getDefault()
    val millis = AppClock.today().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val dateText = DateUtils.formatDateTime(activity, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_ABBREV_MONTH)
    val minutes = items.takeIf { it.isNotEmpty() }?.let {
        ProgramTimeEstimator.formatMinutes(
            ProgramTimeEstimator.estimateSeconds(programExercises, loops, exercises, ProgramTimeEstimator.startCountdownSeconds(WorkoutPreferences(activity))),
        )
    }
    val html = programSheetHtml(
        title = program.name,
        items = items,
        strings = strings,
        estimateMinutes = minutes,
        dateText = dateText,
        rtl = TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL,
        languageTag = locale.toLanguageTag(),
    )
    return try {
        val webView = WebView(activity)
        pendingView = webView // a view nothing else holds can be collected before its page finishes loading
        webView.settings.apply {
            javaScriptEnabled = false
            blockNetworkLoads = true // the app has no INTERNET permission; this is the only value that does not throw
            allowFileAccess = false
            allowContentAccess = false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                // Printing earlier gives a blank page. The print job keeps the adapter, and so the view, alive
                // once print() has run; until then pendingView does.
                try {
                    val manager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    manager.print(program.name, view.createPrintDocumentAdapter(program.name), null)
                } catch (e: RuntimeException) {
                    Log.e("ProgramPrint", "Printing failed", e) // the activity closed while the page loaded: no one is left to tell
                }
                pendingView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        PrintResult.Started
    } catch (_: RuntimeException) {
        pendingView = null
        PrintResult.Failed // no WebView provider, or it is being updated
    }
}
