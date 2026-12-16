package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Observes MediaStore images for newly saved screenshots and invokes
 * [onScreenshot] once per new screenshot (#77).
 *
 * Requires READ_MEDIA_IMAGES (API 33+) / READ_EXTERNAL_STORAGE (below);
 * without it the provider returns no rows and the observer stays inert —
 * the capability gate surfaces that in the UI. The baseline (newest row at
 * start) is recorded without firing, so pre-existing screenshots never
 * replay as triggers after a restart.
 *
 * Screenshot heuristic: row added within the last minute whose
 * RELATIVE_PATH contains "Screenshot" or whose DISPLAY_NAME starts with
 * "Screenshot". Files still being written (pending) are skipped.
 */
class ScreenshotObserver(
    private val context: Context,
    private val onScreenshot: () -> Unit,
) {
    private val thread = HandlerThread("screenshot-observer").also { it.start() }
    private val handler = Handler(thread.looper)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    /** Newest image id seen so far; -1 = baseline not yet taken. */
    @Volatile private var lastSeenId = -1L

    private val observer =
        object : ContentObserver(handler) {
            override fun onChange(
                selfChange: Boolean,
                uri: Uri?,
            ) {
                scope.launch { checkNewScreenshots() }
            }
        }

    fun start() {
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed to register screenshot observer", e)
        }
        scope.launch { checkNewScreenshots() }
    }

    fun stop() {
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
        scope.cancel()
        thread.quitSafely()
    }

    private suspend fun checkNewScreenshots() {
        mutex.withLock {
            val nowSec = System.currentTimeMillis() / 1000
            // IS_PENDING exists from API 29; minSdk is 28, so include it
            // conditionally and treat a missing column as "not pending".
            val includePending = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q
            val projection =
                if (includePending) {
                    arrayOf(
                        MediaStore.Images.Media._ID,
                        MediaStore.Images.Media.DISPLAY_NAME,
                        MediaStore.Images.Media.RELATIVE_PATH,
                        MediaStore.Images.Media.DATE_ADDED,
                        MediaStore.Images.Media.IS_PENDING,
                    )
                } else {
                    arrayOf(
                        MediaStore.Images.Media._ID,
                        MediaStore.Images.Media.DISPLAY_NAME,
                        MediaStore.Images.Media.RELATIVE_PATH,
                        MediaStore.Images.Media.DATE_ADDED,
                    )
                }
            val rows = mutableListOf<ScreenshotRow>()
            try {
                context.contentResolver
                    .query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        "${MediaStore.Images.Media.DATE_ADDED} >= ?",
                        arrayOf((nowSec - FRESH_WINDOW_SEC).toString()),
                        "${MediaStore.Images.Media.DATE_ADDED} DESC",
                    )?.use { cursor ->
                        while (cursor.moveToNext()) {
                            rows.add(
                                ScreenshotRow(
                                    id = cursor.getLong(0),
                                    name = cursor.getString(1).orEmpty(),
                                    path = cursor.getString(2).orEmpty(),
                                    dateAddedSec = cursor.getLong(3),
                                    pending = includePending && cursor.getInt(4) != 0,
                                ),
                            )
                        }
                    }
            } catch (e: SecurityException) {
                Log.w(TAG, "Media-images permission not granted, screenshot observer inert")
                return
            } catch (e: Exception) {
                Log.e(TAG, "Failed to query screenshots", e)
                return
            }

            if (lastSeenId == -1L) {
                // Baseline: remember the freshest row, fire nothing.
                lastSeenId = rows.maxOfOrNull { it.id } ?: 0L
                return
            }

            // MediaStore may deliver several changes for one save; rows are
            // newest-first, and only ids newer than everything seen before
            // count. Fire once per check regardless of how many arrived.
            val fresh =
                rows.filter { it.id > lastSeenId && !it.pending && it.isScreenshot }
            lastSeenId = maxOf(lastSeenId, rows.maxOfOrNull { it.id } ?: lastSeenId)
            if (fresh.isNotEmpty()) {
                Log.d(TAG, "Screenshot saved: ${fresh.first().name}")
                onScreenshot()
            }
        }
    }

    private data class ScreenshotRow(
        val id: Long,
        val name: String,
        val path: String,
        val dateAddedSec: Long,
        /** Pending rows are files still being written by their creator. */
        val pending: Boolean,
    ) {

        val isScreenshot: Boolean
            get() =
                path.contains("Screenshot", ignoreCase = true) ||
                    name.startsWith("Screenshot", ignoreCase = true)
    }

    companion object {
        private const val TAG = "ScreenshotObserver"
        private const val FRESH_WINDOW_SEC = 120L
    }
}
