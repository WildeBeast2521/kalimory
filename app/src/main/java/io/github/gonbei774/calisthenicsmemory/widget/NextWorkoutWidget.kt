package io.github.gonbei774.calisthenicsmemory.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.createBitmap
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
        appWidgetIds.forEach { manager.updateAppWidget(it, build(context, manager.getAppWidgetOptions(it))) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        manager.updateAppWidget(appWidgetId, build(context, newOptions))
    }

    companion object {
        /** Redraws every placed widget; does nothing when none is placed. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextWorkoutWidget::class.java))
            ids.forEach { manager.updateAppWidget(it, build(context, manager.getAppWidgetOptions(it))) }
        }

        /** Whether a widget of this size needs the compact layout; 0 is a size the launcher has not reported. */
        internal fun isCompact(widthDp: Int, heightDp: Int) = widthDp in 1 until 200 || heightDp in 1 until 80

        private fun build(context: Context, options: Bundle): RemoteViews {
            // The launcher inflates this in the system language; the words come from the app's own.
            val localized = withAppLanguage(context)
            val snapshot = WidgetSnapshot.read(context)
            val target = snapshot.nextUp(AppClock.today(), ZoneId.systemDefault())
            // Portrait: the narrower of the two widths and the taller of the two heights.
            val compact = isCompact(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
            val views = RemoteViews(context.packageName, if (compact) R.layout.widget_next_compact else R.layout.widget_next)
            val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            views.setOnClickPendingIntent(R.id.widget_root, pending(context, 0, open))
            // Today's sets as a small cairn, drawn here because a widget cannot draw shapes itself.
            val sets = snapshot.setsToday.takeIf { snapshot.setsDate == AppClock.today().toString() } ?: 0
            if (sets > 0) {
                views.setImageViewBitmap(R.id.widget_cairn, cairnBitmap(context, sets))
                views.setViewVisibility(R.id.widget_cairn, View.VISIBLE)
                views.setContentDescription(R.id.widget_cairn, localized.resources.getQuantityString(R.plurals.set_count, sets, sets))
            } else {
                views.setViewVisibility(R.id.widget_cairn, View.GONE)
            }
            if (target == null) {
                views.setTextViewText(R.id.widget_label, localized.getString(R.string.widget_next_label))
                views.setTextViewText(R.id.widget_name, localized.getString(R.string.today_nothing_planned))
                views.setTextViewText(R.id.widget_button, localized.getString(R.string.widget_open_today))
                views.setOnClickPendingIntent(R.id.widget_button, pending(context, 1, Intent(open).putExtra(MainActivity.EXTRA_TYPE, MainActivity.TYPE_TODAY).putExtra(MainActivity.EXTRA_ID, 0L)))
                // No room beside the words, and a tap anywhere opens the app.
                views.setViewVisibility(R.id.widget_button, if (compact) View.GONE else View.VISIBLE)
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

        /** Up to three stones, widest at the bottom, in the widget's stone colour. */
        private fun cairnBitmap(context: Context, sets: Int): Bitmap {
            val size = (36 * context.resources.displayMetrics.density).toInt()
            val bitmap = createBitmap(size, size)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.widget_stone) }
            val stones = sets.coerceAtMost(3)
            val height = size / 4f
            repeat(stones) { i ->
                val width = size * (0.9f - 0.2f * i)
                val bottom = size - i * (height + size * 0.04f) - size * 0.04f
                canvas.drawRoundRect((size - width) / 2, bottom - height, (size + width) / 2, bottom, height / 2, height / 2, paint)
            }
            return bitmap
        }

        private fun pending(context: Context, code: Int, intent: Intent) =
            PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
