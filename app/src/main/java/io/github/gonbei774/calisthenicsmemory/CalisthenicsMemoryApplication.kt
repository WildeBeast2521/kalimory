package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import android.content.Context
import android.os.Process
import androidx.work.Configuration
import io.github.gonbei774.calisthenicsmemory.data.AutoBackup
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.data.CrashContext
import io.github.gonbei774.calisthenicsmemory.data.CrashReports
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage
import kotlin.system.exitProcess

/**
 * Apply the chosen language to the Context that ViewModels get from getApplication() too.
 */
class CalisthenicsMemoryApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(withAppLanguage(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        recordCrashes()
        // Brings the daily backup job back after a force-stop or an update; a phone with the setting off does nothing.
        if (BackupPreferences(this).isAutoEnabled()) Thread { AutoBackup.schedule(this) }.start()
    }

    /**
     * Keeps a report of any crash on the phone (CrashReports), offered for sharing on the next
     * launch. Android's own handler still runs afterwards and closes the app as usual.
     */
    private fun recordCrashes() {
        val reports = CrashReports.forApp(this)
        val context = CrashContext.current()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            reports.record(thread.name, error, context, System.currentTimeMillis())
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    /**
     * Updates the Context's language (all Android versions).
     */
}