package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.Context
import android.util.Log
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.normalizeWebhookPath
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Shared preferences for the opt-in local HTTP API server. */
object LocalApiSettings {
    const val DEFAULT_PORT = 8765
    private const val PREFS = "nothing_modes_local_api"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_TOKEN = "token"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        if (enabled) ensureToken(context)
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun token(context: Context): String = ensureToken(context)

    fun rotateToken(context: Context): String {
        val token = generateToken()
        prefs(context).edit().putString(KEY_TOKEN, token).apply()
        return token
    }

    fun localUrl(
        context: Context,
        path: String = "hook",
    ): String {
        val host = localIpv4Address() ?: "127.0.0.1"
        val normalized = normalizeWebhookPath(path)
        return "http://$host:${DEFAULT_PORT}" + if (normalized.isEmpty()) "/" else "/$normalized"
    }

    private fun ensureToken(context: Context): String {
        val existing = prefs(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        if (existing != null) return existing
        val token = generateToken()
        prefs(context).edit().putString(KEY_TOKEN, token).apply()
        return token
    }

    private fun generateToken(): String {
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun localIpv4Address(): String? =
        runCatching {
            NetworkInterface
                .getNetworkInterfaces()
                .asSequence()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.asSequence() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { it.isSiteLocalAddress && !it.isLoopbackAddress }
                ?.hostAddress
        }.getOrNull()
}

data class LocalApiRequest(
    val path: String,
    val method: String,
    val body: String,
    val query: Map<String, String> = emptyMap(),
)

data class LocalApiResponse(
    val status: Int,
    val body: String,
)

/**
 * Small authenticated HTTP listener for the opt-in local API. Requests are
 * accepted only with the per-install token in `X-API-Key` or `?key=`.
 */
class LocalApiServer(
    private val port: Int,
    private val token: String,
    private val onRequest: (LocalApiRequest) -> LocalApiResponse,
) {
    private val running = AtomicBoolean(false)
    private val serverSocket = AtomicReference<ServerSocket?>(null)
    private var thread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        thread =
            Thread(
                {
                    try {
                        val server = ServerSocket()
                        server.reuseAddress = true
                        server.bind(InetSocketAddress(port))
                        serverSocket.set(server)
                        while (running.get()) {
                            val client =
                                try {
                                    server.accept()
                                } catch (e: Exception) {
                                    if (!running.get()) break
                                    Log.w(TAG, "accept failed", e)
                                    continue
                                }
                            handle(client)
                        }
                    } catch (e: Exception) {
                        if (running.get()) Log.w(TAG, "server stopped on port $port", e)
                        running.set(false)
                    }
                },
                "nothingmodes-local-api",
            ).apply {
                isDaemon = true
                start()
            }
    }

    fun matches(
        port: Int,
        token: String,
    ): Boolean = this.port == port && this.token == token

    fun stop() {
        running.set(false)
        runCatching { serverSocket.getAndSet(null)?.close() }
        thread?.interrupt()
        thread = null
    }

    private fun handle(client: Socket) {
        client.use { socket ->
            socket.soTimeout = REQUEST_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val requestLine = readLine(input)
            if (requestLine == null) {
                respond(output, 400, "Bad Request", """{"ok":false,"error":"bad_request"}""")
                return
            }
            val parts = requestLine.split(' ', limit = 3)
            if (parts.size < 2) {
                respond(output, 400, "Bad Request", """{"ok":false,"error":"bad_request"}""")
                return
            }
            val method = parts[0].uppercase()
            val target = parts[1]
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val separator = line.indexOf(':')
                if (separator > 0) {
                    headers[line.substring(0, separator).trim().lowercase()] = line.substring(separator + 1).trim()
                }
            }
            val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
            if (contentLength < 0 || contentLength > MAX_BODY_BYTES) {
                respond(output, 413, "Payload Too Large", """{"ok":false,"error":"payload_too_large"}""")
                return
            }
            val bodyBytes = ByteArray(contentLength)
            var offset = 0
            while (offset < contentLength) {
                val read = input.read(bodyBytes, offset, contentLength - offset)
                if (read < 0) break
                offset += read
            }
            val query = target.substringAfter('?', "")
            val queryParams = parseQuery(query)
            val path = normalizeWebhookPath(target.substringBefore('?'))
            val providedKey = headers["x-api-key"] ?: queryParams["key"]
            if (!tokenMatches(providedKey, token)) {
                respond(output, 401, "Unauthorized", """{"ok":false,"error":"unauthorized"}""")
                return
            }
            if (method !in ALLOWED_METHODS) {
                respond(output, 405, "Method Not Allowed", """{"ok":false,"error":"method_not_allowed"}""")
                return
            }
            val response =
                runCatching {
                    onRequest(LocalApiRequest(path, method, String(bodyBytes, 0, offset, Charsets.UTF_8), queryParams))
                }.getOrElse {
                    LocalApiResponse(500, """{"ok":false,"error":"server_error"}""")
                }
            respond(output, response.status, reasonFor(response.status), response.body)
        }
    }

    private fun reasonFor(status: Int): String =
        when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            409 -> "Conflict"
            413 -> "Payload Too Large"
            500 -> "Internal Server Error"
            else -> "Response"
        }

    private fun readLine(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b < 0) return if (out.size() == 0) null else String(out.toByteArray(), Charsets.UTF_8)
            if (b == '\n'.code) {
                val bytes = out.toByteArray()
                val len = if (bytes.isNotEmpty() && bytes.last() == '\r'.code.toByte()) bytes.size - 1 else bytes.size
                return String(bytes, 0, len, Charsets.UTF_8)
            }
            out.write(b)
            if (out.size() > MAX_LINE_BYTES) return null
        }
    }

    private fun parseQuery(query: String): Map<String, String> =
        query
            .split('&')
            .mapNotNull { pair ->
                val key = pair.substringBefore('=', "")
                if (key.isEmpty()) return@mapNotNull null
                val value = pair.substringAfter('=', "")
                runCatching {
                    URLDecoder.decode(key, "UTF-8") to URLDecoder.decode(value, "UTF-8")
                }.getOrNull()
            }.toMap()

    private fun tokenMatches(
        provided: String?,
        expected: String,
    ): Boolean {
        if (provided == null || expected.isBlank()) return false
        return MessageDigest.isEqual(provided.toByteArray(), expected.toByteArray())
    }

    private fun respond(
        output: OutputStream,
        code: Int,
        reason: String,
        json: String,
    ) {
        val body = json.toByteArray(Charsets.UTF_8)
        val headers =
            "HTTP/1.1 $code $reason\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${body.size}\r\n" +
                "Connection: close\r\n" +
                "Cache-Control: no-store\r\n\r\n"
        output.write(headers.toByteArray(Charsets.US_ASCII))
        output.write(body)
        output.flush()
    }

    private companion object {
        const val TAG = "LocalApiServer"
        const val MAX_BODY_BYTES = 32 * 1024
        const val MAX_LINE_BYTES = 8 * 1024
        const val REQUEST_TIMEOUT_MS = 3_000
        val ALLOWED_METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")
    }
}

/**
 * Routes authenticated local API requests:
 * - `GET /api/state` — live device state snapshot
 * - `GET /api/modes` — configured automations
 * - `POST /api/run?id=<id>` — run an automation manually
 * - any other path — dispatches a webhook trigger event
 */
suspend fun routeLocalApiRequest(
    request: LocalApiRequest,
    store: AutomationStore,
    stateProvider: StateProvider,
    dispatchWebhook: (LocalApiRequest) -> Unit,
    dispatchManualRun: (AutomationId) -> Unit,
): LocalApiResponse {
    val path = request.path
    if (path == "api" || path.startsWith("api/")) {
        return when (path) {
            "api/state" -> {
                if (request.method != "GET") return LocalApiResponse(405, errorJson("method_not_allowed"))
                val state = stateProvider.read()
                LocalApiResponse(
                    200,
                    buildJsonObject {
                        put("ok", true)
                        put("batteryLevel", state.batteryLevel)
                        put("isCharging", state.isCharging)
                        put("wifiConnected", state.wifiConnected)
                        put("wifiSsid", state.wifiSsid)
                        put("bluetoothConnected", state.bluetoothConnected)
                        put("bluetoothDeviceName", state.bluetoothDeviceName)
                        put("screenState", state.screenState.name)
                        put("foregroundApp", state.foregroundApp)
                        put("now", state.now)
                        putJsonArray("activeModeIds") { state.activeModeIds.sorted().forEach { add(JsonPrimitive(it)) } }
                        putJsonObject("values") { state.values.forEach { (key, value) -> put(key, value) } }
                    }.toString(),
                )
            }
            "api/modes" -> {
                if (request.method != "GET") return LocalApiResponse(405, errorJson("method_not_allowed"))
                val modes = store.all()
                LocalApiResponse(
                    200,
                    buildJsonObject {
                        put("ok", true)
                        putJsonArray("modes") {
                            modes.forEach { automation ->
                                addJsonObject {
                                    put("id", automation.id.value)
                                    put("name", automation.name)
                                    put("type", automation.type.name)
                                    put("enabled", automation.enabled)
                                    put("status", automation.status.name)
                                    put("priority", automation.priority)
                                }
                            }
                        }
                    }.toString(),
                )
            }
            "api/run" -> {
                if (request.method != "POST") return LocalApiResponse(405, errorJson("method_not_allowed"))
                val id =
                    request.query["id"]?.takeIf { it.isNotBlank() }
                        ?: runCatching {
                            val element = EngineJson.json.parseToJsonElement(request.body) as? JsonObject
                            (element?.get("id") as? JsonPrimitive)?.content
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: return LocalApiResponse(400, errorJson("missing_id"))
                val automation = store.get(AutomationId(id))
                    ?: return LocalApiResponse(404, errorJson("not_found"))
                if (!automation.enabled) return LocalApiResponse(409, errorJson("disabled"))
                if (automation.status.name != "ARMED") return LocalApiResponse(409, errorJson("not_armed"))
                dispatchManualRun(automation.id)
                LocalApiResponse(200, """{"ok":true,"id":"${jsonEscape(id)}"}""")
            }
            else -> LocalApiResponse(404, errorJson("not_found"))
        }
    }
    if (request.method !in setOf("GET", "POST", "PUT", "PATCH", "DELETE")) {
        return LocalApiResponse(405, errorJson("method_not_allowed"))
    }
    dispatchWebhook(request)
    return LocalApiResponse(200, """{"ok":true,"path":"/${jsonEscape(path)}"}""")
}

private fun errorJson(code: String): String = """{"ok":false,"error":"${jsonEscape(code)}"}"""

private fun jsonEscape(raw: String): String =
    raw.replace("\\", "\\\\").replace("\"", "\\\"")
