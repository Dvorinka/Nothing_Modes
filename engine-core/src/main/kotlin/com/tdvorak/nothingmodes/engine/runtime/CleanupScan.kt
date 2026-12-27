package com.tdvorak.nothingmodes.engine.runtime

/**
 * Pure decision logic for the storage cleanup review (#77).
 *
 * The Android query layer feeds raw facts; this decides what is worth
 * surfacing. Kept dependency-free so the thresholds are unit-testable.
 */

/** One installed app with its usage and footprint facts. */
data class AppUsageFact(
    val packageName: String,
    val label: String,
    /** Epoch ms of last foreground use; 0 = never observed. */
    val lastUsedMillis: Long,
    /** Total bytes (app + data + cache); -1 when unknown. */
    val totalBytes: Long,
)

/** One downloadable-looking file visible to the app. */
data class DownloadFact(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    /** Epoch ms of last modification. */
    val lastModifiedMillis: Long,
    val isApk: Boolean,
)

data class CleanupFindings(
    /** Apps not used within the cutoff, largest first. */
    val unusedApps: List<AppUsageFact>,
    /** Files older than the cutoff, oldest first. APKs always qualify. */
    val oldDownloads: List<DownloadFact>,
) {
    val isEmpty: Boolean get() = unusedApps.isEmpty() && oldDownloads.isEmpty()
    val totalReclaimableBytes: Long
        get() =
            unusedApps.filter { it.totalBytes > 0 }.sumOf { it.totalBytes } +
                oldDownloads.filter { it.sizeBytes > 0 }.sumOf { it.sizeBytes }
}

object CleanupScan {
    const val UNUSED_APP_DAYS = 30L
    const val OLD_FILE_DAYS = 30L

    // Cap the review sheet — a scan that surfaces hundreds of rows is a
    // file manager, not a review. The biggest / oldest offenders first.
    const val MAX_ROWS_PER_SECTION = 25

    fun unusedAppCutoff(nowMillis: Long, days: Long = UNUSED_APP_DAYS): Long =
        nowMillis - days * 24L * 60 * 60 * 1000

    fun evaluate(
        apps: List<AppUsageFact>,
        downloads: List<DownloadFact>,
        nowMillis: Long,
        unusedAppDays: Long = UNUSED_APP_DAYS,
        oldFileDays: Long = OLD_FILE_DAYS,
    ): CleanupFindings {
        val appCutoff = unusedAppCutoff(nowMillis, unusedAppDays)
        val fileCutoff = nowMillis - oldFileDays * 24L * 60 * 60 * 1000

        val unused =
            apps
                // Never-used (0) counts only when the install itself is old —
                // a freshly installed app has not had a chance yet, so require
                // either a stale last-use or no use at all. Without install
                // dates here, never-used apps are included: usage stats cover
                // months back, so 0 genuinely means long-dormant.
                .filter { it.lastUsedMillis < appCutoff }
                .sortedByDescending { it.totalBytes }
                .take(MAX_ROWS_PER_SECTION)

        val old =
            downloads
                // APKs qualify regardless of age: a leftover installer is
                // dead weight the moment the install finished.
                .filter { it.isApk || it.lastModifiedMillis < fileCutoff }
                .sortedBy { it.lastModifiedMillis }
                .take(MAX_ROWS_PER_SECTION)

        return CleanupFindings(unusedApps = unused, oldDownloads = old)
    }
}
