package io.github.gonbei774.calisthenicsmemory.util

import kotlinx.coroutines.CancellationException
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.delay

class FlashController(context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val cameraId: String? = try {
        cameraManager.cameraIdList.firstOrNull()
    } catch (e: Exception) {
        null
    }

    val isFlashAvailable: Boolean = context.packageManager
        .hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    // Short flash for countdown beeps (100ms)
    suspend fun flashShort() = flash(100L)

    // Longer flash for completion (200ms)
    suspend fun flashComplete() = flash(200L)

    // Long flash for set completion: longer than the three beeps, about 3.3 s.
    suspend fun flashSetComplete() = flash(3300L)

    private suspend fun flash(millis: Long) {
        if (cameraId == null) return
        try {
            cameraManager.setTorchMode(cameraId, true)
            delay(millis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ignore errors (e.g., flash in use by another app)
        } finally {
            // Also when the screen closes in the middle of a flash.
            turnOff()
        }
    }

    fun turnOff() {
        cameraId?.let {
            try {
                cameraManager.setTorchMode(it, false)
            } catch (e: Exception) {
                // Ignore errors
            }
        }
    }
}
