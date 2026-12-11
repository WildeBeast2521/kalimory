package io.github.gonbei774.calisthenicsmemory.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.gonbei774.calisthenicsmemory.MainActivity
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage
import java.time.ZoneId

/**
 * The home-screen widget: today's next workout and a button that starts it. It reads only the snapshot
 * the app saves, so it never opens the database, and it is redrawn when the app changes the snapshot
 * and every half hour, which also moves it past midnight.
 */
class NextWorkoutWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        manager.updateAppWidget(appWidgetIds, build(context))
    }

    companion object {
        /** Redraws every placed widget; does nothing when none is placed. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextWorkoutWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, build(context))
        }

        private fun build(context: Context): RemoteViews {
            // The launcher inflates this in the system language; the words come from the app's own.
            val localized = withAppLanguage(context)
            val target = WidgetSnapshot.read(context).nextUp(AppClock.today(), ZoneId.systemDefault())
            val views = RemoteViews(context.packageName, R.layout.widget_next)
            val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            views.setOnClickPendingIntent(R.id.widget_root, pending(context, 0, open))
            if (target == null) {
                views.setTextViewText(R.id.widget_label, localized.getString(R.string.widget_next_label))
                views.setTextViewText(R.id.widget_name, localized.getString(R.string.today_nothing_planned))
                views.setTextViewText(R.id.widget_button, localized.getString(R.string.widget_open_today))
                views.setOnClickPendingIntent(R.id.widget_button, pending(context, 1, Intent(open).putExtra(MainActivity.EXTRA_TYPE, MainActivity.TYPE_TODAY).putExtra(MainActivity.EXTRA_ID, 0L)))
            } else {
                views.setTextViewText(R.id.widget_label, localized.getString(R.string.today_next_up))
                views.setTextViewText(R.id.widget_name, target.name)
                views.setTextViewText(R.id.widget_button, localized.getString(R.string.today_start))
                // A group needs an exercise chosen first, so its button opens the app as a tap anywhere does.
                val start = if (target.type == TodoTask.TYPE_GROUP) open else Intent(open)
                    .putExtra(MainActivity.EXTRA_TYPE, target.type).putExtra(MainActivity.EXTRA_ID, target.referenceId)
                views.setOnClickPendingIntent(R.id.widget_button, pending(context, 1, start))
            }
            return views
        }

        private fun pending(context: Context, code: Int, intent: Intent) =
            PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
