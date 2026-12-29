package com.tdvorak.nothingmodes.update

import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.strings.AppLinks
import com.tdvorak.nothingmodes.strings.R as StringsR
import android.app.ActivityManager
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class UpdateManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @Named("versionName") private val currentVersionName: String,
    ) {
        private val downloadManager by lazy {
            context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        }

        /** The ID of the in-flight update download, if any. Shared with [UpdateDownloadReceiver]. */
        @Volatile
        var activeDownloadId: Long? = null
            private set

        /** Emits the download ID when the active update download completes. */
        private val _downloadCompleted = MutableSharedFlow<Long>(extraBufferCapacity = 1)
        val downloadCompleted: SharedFlow<Long> = _downloadCompleted.asSharedFlow()

        private val json = Json { ignoreUnknownKeys = true }

        private val authority = "${context.packageName}.fileprovider"

        private companion object {
            const val UPDATE_CHANNEL_ID = "app_updates"
            const val UPDATE_NOTIFICATION_ID = 5041
        }

        /** GitHub repository used for release checks. */
        private val repoOwner = AppLinks.GITHUB_OWNER
        private val repoName = AppLinks.GITHUB_REPO

        /** Fetch the latest GitHub release and return update info if it is newer than the current version. */
        suspend fun checkForUpdate(): UpdateInfo? =
            withContext(Dispatchers.IO) {
                val latest = fetchLatestRelease() ?: return@withContext null
                val newVersion = parseVersion(latest.tagName)
                val currentVersion = parseVersion(currentVersionName)
                if (currentVersion != null && newVersion != null && !isNewer(currentVersion, newVersion)) {
                    return@withContext null
                }

                val apkAsset =
                    selectReleaseApk(latest.assets, latest.tagName, Build.SUPPORTED_ABIS.toList())
                        ?: return@withContext null

                return@withContext UpdateInfo(
                    versionName = latest.tagName,
                    releaseName = latest.name,
                    releaseNotes = latest.body,
                    apkUrl = apkAsset.browserDownloadUrl,
                )
            }

        /** Start a DownloadManager download for the update APK. Returns the download ID. */
        fun startDownload(update: UpdateInfo): Long {
            clearPreviousDownload()
            val request =
                DownloadManager.Request(Uri.parse(update.apkUrl)).apply {
                    setTitle("Nothing Modes ${update.displayVersion}")
                    setDescription(context.getString(StringsR.string.update_downloading))
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "update.apk")
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(true)
                }
            return downloadManager.enqueue(request).also { activeDownloadId = it }
        }

        /** Query the current progress of an active download. Returns 0..1 or null if unknown. */
        fun queryProgress(downloadId: Long): Float? {
            val query = DownloadManager.Query().setFilterById(downloadId)
            return downloadManager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                if (bytesIdx < 0 || totalIdx < 0) return@use null
                val bytes = cursor.getLong(bytesIdx)
                val total = cursor.getLong(totalIdx)
                if (total <= 0) null else (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            }
        }

        /** Called by [UpdateDownloadReceiver] when a download finishes. Only acts on our own download. */
        fun onDownloadComplete(downloadId: Long) {
            if (downloadId != activeDownloadId) return
            _downloadCompleted.tryEmit(downloadId)
            installUpdate(downloadId)
        }

        /** Install the downloaded APK using a FileProvider content URI. */
        fun installUpdate(downloadId: Long) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            val cursor = downloadManager.query(query)
            val localUri =
                cursor.use {
                    if (!it.moveToFirst()) return
                    val index = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                    if (index < 0) return
                    Uri.parse(it.getString(index))
                }
            val file = File(localUri.path ?: return)
            val contentUri = FileProvider.getUriForFile(context, authority, file)

            val intent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                }

            if (intent.resolveActivity(context.packageManager) == null) return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isAppForeground()) {
                context.startActivity(intent)
            } else {
                // A background startActivity is silently dropped since
                // Android 10 — the install prompt would never appear.
                // A notification tap is exempt from the launch restrictions.
                postInstallNotification(intent)
            }
        }

        private fun isAppForeground(): Boolean {
            val am = context.getSystemService(ActivityManager::class.java) ?: return false
            return am.runningAppProcesses?.any {
                it.processName == context.packageName &&
                    it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            } == true
        }

        private fun postInstallNotification(installIntent: Intent) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    UPDATE_CHANNEL_ID,
                    context.getString(StringsR.string.update_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
            val content =
                PendingIntent.getActivity(
                    context,
                    0,
                    installIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            val notification =
                NotificationCompat
                    .Builder(context, UPDATE_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(context.getString(StringsR.string.update_downloaded))
                    .setContentText(context.getString(StringsR.string.update_tap_install))
                    .setAutoCancel(true)
                    .setContentIntent(content)
                    .build()
            nm.notify(UPDATE_NOTIFICATION_ID, notification)
        }

        /** Open system settings so the user can grant the install-unknown-apps permission. */
        fun openInstallPermissionSettings() {
            val intent =
                Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }

        /** Whether the app can request package installs. */
        fun canInstallPackages(): Boolean = SdkCompat.canInstallUnknownApps(context)

        private suspend fun fetchLatestRelease(): GitHubRelease? =
            withContext(Dispatchers.IO) {
                try {
                    val url = URL(AppLinks.GITHUB_RELEASES_API)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.apply {
                        requestMethod = "GET"
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "Nothing-Modes/$currentVersionName")
                        connectTimeout = 10_000
                        readTimeout = 10_000
                    }
                    val response = connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                    json.decodeFromString(GitHubRelease.serializer(), response)
                } catch (e: Exception) {
                    null
                }
            }

        private fun clearPreviousDownload() {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            val file = File(dir, "update.apk")
            if (file.exists()) file.delete()
        }

        private fun parseVersion(version: String): List<Int>? {
            val cleaned = version.removePrefix("v").removePrefix("V")
            val parts =
                cleaned
                    .split(".")
                    .take(3)
                    .mapNotNull { it.toIntOrNull() }
            return if (parts.isNotEmpty()) parts else null
        }

        private fun isNewer(
            current: List<Int>,
            latest: List<Int>,
        ): Boolean {
            for (i in 0 until maxOf(current.size, latest.size)) {
                val c = current.getOrElse(i) { 0 }
                val l = latest.getOrElse(i) { 0 }
                if (l > c) return true
                if (l < c) return false
            }
            return false
        }
    }

/**
 * Picks the release APK that matches the device ABI. GitHub releases 0.26.0+
 * publish per-ABI APKs under 30 MB: the canonical no-suffix asset is arm64-v8a
 * and the 32-bit build carries -armeabi-v7a. Older release builds stay compatible.
 */
internal fun selectReleaseApk(
    assets: List<GitHubAsset>,
    tagName: String,
    supportedAbis: List<String>,
): GitHubAsset? {
    val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
    if (apkAssets.isEmpty()) return null
    val canonical = "nothing-modes-${tagName.removePrefix("v")}.apk"
    val legacyCanonical = "nothing-modes-${tagName}.apk"
    val arm64Asset =
        apkAssets.firstOrNull {
            it.name == legacyCanonical || it.name == canonical || it.name.contains("arm64-v8a", ignoreCase = true)
        }
    val armv7Asset = apkAssets.firstOrNull { it.name.contains("armeabi-v7a", ignoreCase = true) }
    val x86Asset = apkAssets.firstOrNull { it.name.contains("x86", ignoreCase = true) }
    val supportsArm64 = supportedAbis.any { it.contains("arm64") }
    val supportsArmv7 = supportedAbis.any { it.contains("armeabi") }
    return when {
        supportsArm64 -> arm64Asset ?: armv7Asset?.takeIf { supportsArmv7 }
        supportsArmv7 -> armv7Asset
        else -> x86Asset
    } ?: apkAssets.singleOrNull()
}
