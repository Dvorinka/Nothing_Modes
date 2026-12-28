package com.tdvorak.nothingmodes.capabilities.controllers

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID

/**
 * Snapshots the live wallpaper with standard [WallpaperManager] APIs and keeps
 * an optional user-picked fallback image in app-internal storage.
 *
 * Some Android builds refuse reading the live wallpaper for the lock screen or
 * require storage permissions the app does not request. In that case the
 * editor saves the user's explicit restore image locally and [captureOrFallback]
 * returns it instead, so routine exit still has something reliable to apply.
 */
object WallpaperRestoreStore {
    const val SNAPSHOT_DIR = "wallpaper_snapshots"
    private const val PREFS_NAME = "wallpaper_restore_prefs"

    fun normalizeTarget(which: String): String =
        if (which.equals("lock", ignoreCase = true)) "lock" else "home"

    private fun targets(which: String): List<String> =
        when (which.lowercase()) {
            "both" -> listOf("home", "lock")
            "lock" -> listOf("lock")
            else -> listOf("home")
        }

    private fun flagFor(target: String): Int =
        if (target == "lock") WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM

    fun canReadLiveWallpaper(
        context: Context,
        which: String,
    ): Boolean =
        targets(which).all { target ->
            val bitmap = runCatching { readLiveBitmap(context, target) }.getOrNull()
            if (bitmap != null) {
                runCatching { bitmap.recycle() }
                true
            } else {
                false
            }
        }

    /** Live snapshot first, then the locally saved fallback image. */
    fun captureOrFallback(
        context: Context,
        which: String,
    ): String? {
        val target = normalizeTarget(which)
        return captureLive(context, target) ?: fallbackUri(context, target)
    }

    fun captureLive(
        context: Context,
        target: String,
    ): String? {
        val normalized = normalizeTarget(target)
        val bitmap =
            runCatching {
                readLiveBitmap(context, normalized)
            }.getOrNull() ?: return null
        return try {
            val dir = File(context.filesDir, SNAPSHOT_DIR).apply { mkdirs() }
            val file = File(dir, "${normalized}_${UUID.randomUUID()}.jpg")
            val written = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            if (written) {
                Uri.fromFile(file).toString()
            } else {
                file.delete()
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { bitmap.recycle() }
        }
    }

    /**
     * Standard public API: getDrawable(int) works without the hidden getBitmap(int).
     * Newer Android versions may deny the read without restricted storage
     * permissions; every caller catches that and falls back to the local restore
     * image, so lint's missing-permission warning is intentional.
     */
    @SuppressLint("MissingPermission")
    private fun readLiveBitmap(
        context: Context,
        target: String,
    ): Bitmap? {
        val manager = WallpaperManager.getInstance(context)
        val drawable =
            (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    manager.getDrawable(flagFor(target))
                } else if (target == "home") {
                    manager.getDrawable()
                } else {
                    // Lock-screen reads on older releases are blocked without
                    // privileged permissions; fall through to the local fallback.
                    null
                }
            ) ?: return null
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: return null
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: return null
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return output
    }

    fun fallbackUri(
        context: Context,
        which: String,
    ): String? {
        val target = normalizeTarget(which)
        val stored = prefs(context).getString("fallback_$target", null)?.takeIf { it.isNotBlank() } ?: return null
        val uri = runCatching { Uri.parse(stored) }.getOrNull() ?: return null
        if (uri.scheme == "file") {
            val path = uri.path ?: return null
            if (!File(path).isFile) return null
        }
        return stored
    }

    fun saveFallback(
        context: Context,
        which: String,
        uri: String,
    ) {
        val editor = prefs(context).edit()
        targets(which).forEach { target -> editor.putString("fallback_$target", uri) }
        editor.apply()
    }

    fun clearFallback(
        context: Context,
        which: String,
    ) {
        val editor = prefs(context).edit()
        targets(which).forEach { target -> editor.remove("fallback_$target") }
        editor.apply()
    }

    /** Deletes a snapshot after it has been applied; user files are untouched. */
    fun deleteSnapshotIfOwned(
        context: Context,
        uriString: String,
    ): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        if (uri.scheme != "file") return false
        val file = File(uri.path ?: return false)
        val dir = File(context.filesDir, SNAPSHOT_DIR).canonicalFile
        val canonical = runCatching { file.canonicalFile }.getOrNull() ?: return false
        if (canonical.parentFile != dir) return false
        return canonical.delete()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
