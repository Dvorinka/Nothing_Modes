package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.StateKeys
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/** Persistent key-value store for user-defined automation variables. */
interface VariableStore {
    fun get(name: String): String?

    fun set(
        name: String,
        value: String,
    )

    fun remove(name: String)

    fun all(): Map<String, String>

    fun clear()

    /** Variables stored encrypted at rest with the Android Keystore. */
    fun secretNames(): Set<String> = emptySet()

    fun setSecret(
        name: String,
        value: String,
    ) = set(name, value)

    /** Values safe to include in exported backups (secrets stay on-device). */
    fun exportable(): Map<String, String> = all() - secretNames()
}

/** Thread-safe in-memory variable store for unit tests and ephemeral runs. */
class InMemoryVariableStore(
    initial: Map<String, String> = emptyMap(),
) : VariableStore {
    private val values = ConcurrentHashMap<String, String>()
    private val secrets = ConcurrentHashMap.newKeySet<String>()

    init {
        initial.forEach { (k, v) -> set(k, v) }
    }

    override fun get(name: String): String? {
        val key = normalizeVariableName(name) ?: return null
        return values[key]
    }

    override fun set(
        name: String,
        value: String,
    ) {
        val key = normalizeVariableName(name) ?: return
        values[key] = value
    }

    override fun remove(name: String) {
        val key = normalizeVariableName(name) ?: return
        values.remove(key)
        secrets.remove(key)
    }

    override fun all(): Map<String, String> = values.toMap()

    override fun clear() {
        values.clear()
        secrets.clear()
    }

    override fun secretNames(): Set<String> = secrets.toSet()

    override fun setSecret(
        name: String,
        value: String,
    ) {
        val key = normalizeVariableName(name) ?: return
        values[key] = value
        secrets += key
    }
}

/** No-op variable store used when no persistence is wired. */
object NoopVariableStore : VariableStore {
    override fun get(name: String): String? = null

    override fun set(
        name: String,
        value: String,
    ) = Unit

    override fun remove(name: String) = Unit

    override fun all(): Map<String, String> = emptyMap()

    override fun clear() = Unit

    override fun secretNames(): Set<String> = emptySet()
}

/** Normalizes a variable name to a trimmed identifier; null if blank. */
fun normalizeVariableName(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() }

/** Prefix used inside [DeviceState.values] so variable conditions share the state snapshot. */
const val VARIABLE_STATE_PREFIX = "var_"

/**
 * Expands `{token}` placeholders using trigger context, live device state, and
 * user variables. Unknown tokens are preserved verbatim and malformed braces
 * never throw.
 *
 * Legacy `%title`/`%text`/`%sender`/`%package` substitution continues to live
 * in [FireContext.substitutePayload].
 */
object TemplateSubstitutor {
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")
    private val DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    val builtinTokens: List<String> =
        listOf(
            "trigger.title",
            "trigger.text",
            "trigger.sender",
            "trigger.pkg",
            "battery.level",
            "battery.charging",
            "wifi.ssid",
            "bt.device",
            "time",
            "date",
            "active_modes",
        )

    fun expand(
        text: String,
        state: DeviceState? = null,
        context: FireContext? = null,
        userVars: Map<String, String> = emptyMap(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        if (!text.contains('{')) return text
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch != '{') {
                out.append(ch)
                i++
                continue
            }
            val close = text.indexOf('}', startIndex = i + 1)
            if (close < 0) {
                out.append(text, i, text.length)
                break
            }
            // If another '{' appears before '}', treat the outer '{' as literal text
            // so inputs like "{{battery.level}}" expand the inner valid token cleanly.
            val nextOpen = text.indexOf('{', startIndex = i + 1)
            if (nextOpen in (i + 1) until close) {
                out.append(ch)
                i++
                continue
            }
            val token = text.substring(i + 1, close).trim()
            val resolved = resolveToken(token, state, context, userVars, zoneId)
            if (resolved != null) {
                out.append(resolved)
            } else {
                out.append(text, i, close + 1)
            }
            i = close + 1
        }
        return out.toString()
    }

    private fun resolveToken(
        token: String,
        state: DeviceState?,
        context: FireContext?,
        userVars: Map<String, String>,
        zoneId: ZoneId,
    ): String? {
        if (token.isEmpty()) return null
        return when (token) {
            "trigger.title" -> context?.notificationTitle
            "trigger.text" -> context?.notificationText
            "trigger.sender" -> context?.notificationSender
            "trigger.pkg" -> context?.notificationPackage
            "battery.level" -> state?.batteryLevel?.takeIf { it >= 0 }?.toString()
            "battery.charging" -> state?.isCharging?.toString()
            "wifi.ssid" -> state?.wifiSsid ?: if (state?.wifiConnected == false) "" else null
            "bt.device" -> state?.bluetoothDeviceName ?: if (state?.bluetoothConnected == false) "" else null
            "time" -> {
                val nowMs = state?.now ?: return null
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), zoneId).format(TIME_FMT)
            }
            "date" -> {
                val nowMs = state?.now ?: return null
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMs), zoneId).format(DATE_FMT)
            }
            "active_modes" -> state?.activeModeIds?.sorted()?.joinToString(", ")
            else -> {
                val varName = token.removePrefix("var.")
                userVars[varName] ?: state?.values?.get("$VARIABLE_STATE_PREFIX$varName")
                    ?: state?.values?.get(token)?.takeIf { token in StateKeys.ALL }
            }
        }
    }
}
