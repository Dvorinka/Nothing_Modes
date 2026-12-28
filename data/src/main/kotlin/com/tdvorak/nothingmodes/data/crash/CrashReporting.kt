package com.tdvorak.nothingmodes.data.crash

import com.tdvorak.nothingmodes.strings.AppLinks

import android.content.Context
import android.os.Build
import android.util.Log
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import io.sentry.Sentry
import io.sentry.android.core.SentryAndroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Opt-in, self-hosted crash/error reporting.
 *
 * Reports are written to [filesDir]/crash_reports on the crashing thread (network
 * I/O is not safe there), then flushed to [endpoint] on the next opportunity.
 * Crash reports are always queued locally; nothing leaves the device unless the
 * user enabled reporting in Settings or taps "Send report" on the post-crash
 * prompt. Non-fatal errors via [logError] stay strictly opt-in.
 *
 * The primary queue uses plain HttpURLConnection + kotlinx.serialization; opted-in
 * reports are also mirrored through the Sentry SDK to the self-hosted Rustrak DSN.
 */
object CrashReporting {
    private const val TAG = "CrashReporting"
    private const val PREFS_NAME = "crash_reporting"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_BOOT_CRASH = "boot_crash_pending"
    private const val KEY_LAUNCH_IN_PROGRESS = "launch_in_progress"
    private const val REPORT_DIR = "crash_reports"
    private const val MAX_STACK_BYTES = 48 * 1024
    private const val MAX_QUEUED_REPORTS = 10

    /** Ingest endpoint. Same for all builds; override only for tests. */
    var endpoint: String = AppLinks.CRASH_ENDPOINT

    /**
     * Self-hosted Rustrak project DSN. A DSN is a public ingest address, not a
     * secret — it ships in the APK by design. Reporting is still gated by the
     * same opt-in flag as [endpoint].
     */
    private val sentryDsn = AppLinks.RUSTRAK_DSN

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private var appContext: Context? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Installs the crash handler as early as possible (Application.attachBaseContext)
     * so a failure during Hilt/Application.onCreate is queued and can trigger the
     * standalone recovery prompt on the next launch.
     */
    fun installEarly(context: Context) {
        val ctx = context.applicationContext ?: context
        appContext = ctx
        runCatching {
            _enabled.value =
                ctx
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_ENABLED, false)
        }
        installHandler()
    }

    fun init(context: Context) {
        installEarly(context)
        val ctx = appContext ?: return
        if (_enabled.value) startSentry()
        // Reports queued by the crashing process only reach the server if we
        // flush here — without this they wait on disk until the user toggles
        // the setting or a non-fatal error is logged.
        if (_enabled.value) flushQueue()
    }

    /** Called by the launcher router before MainActivity starts. */
    fun beginLaunch() {
        val ctx = appContext ?: return
        runCatching {
            ctx
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LAUNCH_IN_PROGRESS, true)
                .apply()
        }
    }

    /** The first frame of the UI arrived; the previous startup crash is no longer active. */
    fun markLaunchComplete() {
        val ctx = appContext ?: return
        runCatching {
            ctx
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LAUNCH_IN_PROGRESS, false)
                .putBoolean(KEY_BOOT_CRASH, false)
                .apply()
        }
    }

    /** True when the previous launch crashed before reaching the main UI. */
    fun hasBootCrash(): Boolean =
        appContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getBoolean(KEY_BOOT_CRASH, false) == true

    fun clearBootCrash() {
        val ctx = appContext ?: return
        runCatching {
            ctx
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_BOOT_CRASH, false)
                .apply()
        }
    }

    /**
     * Records a failure thrown out of Application.onCreate or other early boot
     * code. The app process keeps a minimal recovery UI alive instead of dying
     * into an unrecoverable crash loop.
     */
    fun recordBootFailure(
        context: Context,
        error: Throwable,
    ) {
        appContext = context.applicationContext ?: context
        runCatching {
            saveReport(buildReport(Thread.currentThread(), error, kind = "crash", context = "startup failure"))
            context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_BOOT_CRASH, true)
                .putBoolean(KEY_LAUNCH_IN_PROGRESS, false)
                .commit()
        }
    }

    /** Blocking upload used by the recovery screen; returns sent/remaining counts. */
    fun submitPendingBlocking(): Pair<Int, Int> {
        val dir = reportDir() ?: return 0 to 0
        var sent = 0
        val files = dir.listFiles()?.sortedBy { it.name } ?: emptyList()
        files.forEach { file ->
            val ok = runCatching { post(file.readText()) }.getOrDefault(false)
            if (ok) {
                file.delete()
                sent++
            }
        }
        return sent to (dir.listFiles()?.size ?: 0)
    }

    fun setEnabled(enabled: Boolean) {
        val ctx = appContext ?: return
        ctx
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        _enabled.value = enabled
        if (enabled) {
            startSentry()
            flushQueue()
        } else {
            Sentry.close()
        }
    }

    /** Record a non-fatal error. No-op unless the user opted in. */
    fun logError(
        error: Throwable,
        context: String = "",
    ) {
        if (!_enabled.value) return
        runCatching {
            Sentry.captureException(error)
            saveReport(buildReport(Thread.currentThread(), error, kind = "error", context = context))
            flushQueue()
        }
    }

    /** Queued reports awaiting a decision. UI reads this to offer the prompt. */
    fun pendingCount(): Int = reportDir()?.listFiles()?.size ?: 0

    /** "ExceptionClass: message" of the newest queued report, for the prompt. */
    fun pendingSummary(): String? {
        val file = reportDir()?.listFiles()?.maxByOrNull { it.name } ?: return null
        return runCatching {
            val json = Json.parseToJsonElement(file.readText()) as JsonObject
            val cls = json["exception_class"]?.toString()?.trim('"')?.substringAfterLast('.')
            val msg = json["message"]?.toString()?.trim('"')?.lineSequence()?.firstOrNull()
            listOfNotNull(cls, msg).joinToString(": ").ifBlank { null }
        }.getOrNull()
    }

    /** Upload every queued report now — explicit per-report consent. */
    fun submitPending() = flushQueue()

    /** Drop every queued report without sending. */
    fun discardPending() {
        reportDir()?.listFiles()?.forEach { it.delete() }
    }

    // Handler is always installed and always queues the crash locally. Sending
    // is the opt-in part — automatic when enabled, prompted otherwise.
    private fun installHandler() {
        if (previousHandler != null) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                if (!isDeadSystemError(error)) {
                    if (_enabled.value) Sentry.captureException(error)
                    val ctx = appContext
                    if (ctx != null) {
                        saveReport(buildReport(thread, error, kind = "crash"))
                        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        if (prefs.getBoolean(KEY_LAUNCH_IN_PROGRESS, false)) {
                            prefs.edit().putBoolean(KEY_BOOT_CRASH, true).commit()
                        }
                    }
                }
            }
            previousHandler?.uncaughtException(thread, error)
        }
    }

    /**
     * Start the Sentry SDK against Rustrak. Our own handler stays the single
     * source of truth for consent, so Sentry's is disabled — capture is called
     * explicitly from [logError] and the crash handler above.
     */
    private fun startSentry() {
        val ctx = appContext ?: return
        val versionName =
            runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }
                .getOrNull()
                .orEmpty()
        SentryAndroid.init(ctx) { options ->
            options.dsn = sentryDsn
            options.release = "nothing-modes@$versionName"
            options.environment = if (FeatureFlags.distribution == "play") "production" else FeatureFlags.distribution
            options.isEnableUncaughtExceptionHandler = false
            options.isEnableAutoSessionTracking = false
            options.isEnableNdk = false
            options.tracesSampleRate = 0.0
        }
    }

    // DeadSystemException/DeadSystemRuntimeException means system_server was
    // already dying — the framework throws it into any service dispatch and
    // kills the process regardless. Reporting it is noise, not an app bug.
    // Matched by name because both classes are hidden framework internals.
    private fun isDeadSystemError(error: Throwable): Boolean =
        generateSequence(error) { it.cause }.any { "DeadSystem" in it.javaClass.name }

    private fun buildReport(
        thread: Thread,
        error: Throwable,
        kind: String,
        context: String = "",
    ): JsonObject {
        val ctx = appContext
        val packageInfo =
            ctx?.let {
                runCatching { it.packageManager.getPackageInfo(it.packageName, 0) }.getOrNull()
            }
        val stacktrace =
            StringWriter()
                .also { sw ->
                    error.printStackTrace(PrintWriter(sw))
                }.toString()
                .take(MAX_STACK_BYTES)

        return buildJsonObject {
            put("kind", kind)
            put("app", "nothing-modes")
            put("app_version", packageInfo?.versionName ?: "")
            put("version_code", packageInfo?.longVersionCode?.toInt() ?: 0)
            put("flavor", FeatureFlags.distribution)
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            put("android_release", Build.VERSION.RELEASE)
            put("sdk_int", Build.VERSION.SDK_INT)
            put("exception_class", error.javaClass.name)
            put("message", error.message?.take(2000) ?: "")
            put("thread", thread.name)
            put("stacktrace", stacktrace)
            put("context", context)
            put("client_time", System.currentTimeMillis())
        }
    }

    private fun saveReport(report: JsonObject) {
        val dir = reportDir() ?: return
        val file =
            dir.resolve("report-${System.currentTimeMillis()}-${(0..9999).random()}.json")
        file.writeText(Json.encodeToString(JsonObject.serializer(), report))
        // A crash loop before first launch would pile reports up; keep newest.
        dir.listFiles()
            ?.sortedBy { it.name }
            ?.dropLast(MAX_QUEUED_REPORTS)
            ?.forEach { it.delete() }
    }

    private fun flushQueue() {
        val dir = reportDir() ?: return
        scope.launch {
            dir
                .listFiles()
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    val ok = runCatching { post(file.readText()) }.getOrDefault(false)
                    if (ok) file.delete()
                }
        }
    }

    private fun post(body: String): Boolean {
        val conn = URL(endpoint).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            Log.d(TAG, "report upload failed: ${e.message}")
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun reportDir(): java.io.File? =
        appContext
            ?.filesDir
            ?.resolve(REPORT_DIR)
            ?.also { it.mkdirs() }
}
