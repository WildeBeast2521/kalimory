package io.github.gonbei774.calisthenicsmemory.widget

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.text.format.DateUtils
import io.github.gonbei774.calisthenicsmemory.MainActivity
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage

/**
 * The Quick Settings tile "Rest timer": a tap opens the app on a rest timer of the person's usual
 * rest between sets. The tile never starts the timer service itself; the open screen does, which
 * Android allows because the app is then in the foreground.
 */
class RestTileService : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        // The label in the manifest is read by the system UI in the system language; the app's own is set here.
        val localized = withAppLanguage(this)
        tile.label = localized.getString(R.string.rest_timer_title)
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = DateUtils.formatElapsedTime(WorkoutPreferences(this).getSetInterval().toLong())
        }
        tile.updateTile()
    }

    // Over the lock screen the system asks for the PIN and then opens the app. Wrapping this in unlockAndRun
    // made it unlock first and then start nothing (seen on Android 16).
    override fun onClick() = openRestTimer()

    // The Intent overload is the only one before API 34 (this app starts at 26), so the deprecation lint does not apply.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openRestTimer() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_TYPE, MainActivity.TYPE_REST)
            .putExtra(MainActivity.EXTRA_ID, 0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION") // The PendingIntent overload exists only from API 34; this one works below it.
            startActivityAndCollapse(intent)
        }
    }
}
