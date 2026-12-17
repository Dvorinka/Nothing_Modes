package com.tdvorak.nothingmodes.capabilities.controllers

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.tdvorak.nothingmodes.engine.runtime.AppUsageFact
import com.tdvorak.nothingmodes.engine.runtime.CleanupFindings
import com.tdvorak.nothingmodes.engine.runtime.CleanupScan
import com.tdvorak.nothingmodes.engine.runtime.DownloadFact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Best-effort storage review scan (#77).
 *
 * Honest capability notes on stock Android:
 * - Rarely-used apps come from usage stats, which need the Usage Access
 *   grant. Without it the section is simply empty — the review sheet says
 *   so rather than pretending the scan ran.
 * - Downloads visibility is limited to what MediaStore exposes to a normal
 *   app: files this app wrote plus media-typed files when media permissions
 *   are granted. Leftover APKs surface only when visible to us. The sheet
 *   always offers the system storage screen as the complete view.
 * - File deletion never happens silently — the sheet uses the system
 *   confirmation dialog (`MediaStore.createDeleteRequest`).
 */
class CleanupScanner(private val context: Context) {
    /** True when Usage Access is granted — gates both unused-app and size data. */
    fun hasUsageAccess(): Boolean {
        // Asking the app-ops database, not the stats: an idle phone has zero
        // usage events, and conflating "no events" with "no permission" hides
        // the unused-app section exactly when it would be most useful.
        val appOps =
            context.getSystemService(Context.APP_OPS_SERVICE) as? android.app.AppOpsManager
                ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName,
                )
            }
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }

    suspend fun scan(): CleanupFindings =
        withContext(Dispatchers.IO) {
            CleanupScan.evaluate(scanApps(), scanDownloads(), System.currentTimeMillis())
        }

    // PACKAGE_USAGE_STATS is ops-granted, never runtime-requested — the ops
    // check in hasUsageAccess() is the real gate, same pattern as
    // AndroidStateProvider.
    @android.annotation.SuppressLint("MissingPermission")
    private fun scanApps(): List<AppUsageFact> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchable =
            runCatching {
                pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            }.getOrDefault(emptyList())
        if (launchable.isEmpty()) return emptyList()

        val packages = launchable.map { it.activityInfo.packageName }.distinct()
        val labels = launchable.associate { it.activityInfo.packageName to it.loadLabel(pm).toString() }

        val now = System.currentTimeMillis()
        val lastUsed =
            if (hasUsageAccess()) {
                val usm = context.getSystemService(UsageStatsManager::class.java)
                runCatching {
                    usm
                        .queryUsageStats(
                            UsageStatsManager.INTERVAL_BEST,
                            now - 90L * 24 * 60 * 60 * 1000,
                            now,
                        ).associate { it.packageName to it.lastTimeUsed }
                }.getOrDefault(emptyMap())
            } else {
                // Without usage access every app would look "never used" —
                // report nothing rather than a sheet full of false positives.
                Log.i(TAG, "scanApps: no usage access, skipping unused-app scan")
                return emptyList()
            }

        val sizes =
            runCatching {
                val ssm = context.getSystemService(StorageStatsManager::class.java)
                val uuid = android.os.storage.StorageManager.UUID_DEFAULT
                val user = android.os.Process.myUserHandle()
                packages.associateWith { pkg ->
                    runCatching {
                        ssm.queryStatsForPackage(uuid, pkg, user).let {
                            it.appBytes + it.dataBytes + it.cacheBytes
                        }
                    }.getOrDefault(-1L)
                }
            }.getOrDefault(emptyMap())

        return packages
            .filter { it != context.packageName }
            .map { pkg ->
                AppUsageFact(
                    packageName = pkg,
                    label = labels[pkg] ?: pkg,
                    lastUsedMillis = lastUsed[pkg] ?: 0L,
                    totalBytes = sizes[pkg] ?: -1L,
                )
            }
    }

    private fun scanDownloads(): List<DownloadFact> {
        // MediaStore.Downloads exists from API 29; below it the review sheet
        // still carries the unused-app section and the system-storage escape.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection =
            arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_MODIFIED,
                MediaStore.Downloads.MIME_TYPE,
            )
        val out = mutableListOf<DownloadFact>()
        runCatching {
            context.contentResolver
                .query(collection, projection, null, null, null)
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                    // Bounded: the pure logic caps sections anyway, so a huge
                    // Downloads folder must not turn into an endless cursor walk.
                    var rows = 0
                    while (cursor.moveToNext() && rows < 500) {
                        rows++
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: continue
                        val mime = cursor.getString(mimeCol).orEmpty()
                        out.add(
                            DownloadFact(
                                uri = android.content.ContentUris.withAppendedId(collection, id).toString(),
                                displayName = name,
                                sizeBytes = cursor.getLong(sizeCol),
                                lastModifiedMillis = cursor.getLong(dateCol) * 1000L,
                                isApk =
                                    mime == "application/vnd.android.package-archive" ||
                                        name.endsWith(".apk", ignoreCase = true),
                            ),
                        )
                    }
                }
        }.onFailure { Log.w(TAG, "download scan failed", it) }
        return out
    }

    private companion object {
        const val TAG = "CleanupScanner"
    }
}
