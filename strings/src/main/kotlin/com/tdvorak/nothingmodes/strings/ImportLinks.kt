package com.tdvorak.nothingmodes.strings

import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

/** Parsed QR or shared-text import target. */
sealed interface ImportLink {
    /** Verified community library item. Fetched and inspected before import. */
    data class Community(val type: String, val id: String) : ImportLink

    /** Offline scrubbed export carried inside a QR code. */
    data class Bundle(val json: String) : ImportLink
}

/**
 * Single parser/encoder for all import links: the legacy nothingmodes:// scheme,
 * verified HTTPS App Links on the community host, and compact offline QR bundles.
 */
object ImportLinks {
    private const val BUNDLE_PREFIX = "nmqr1:"
    const val MAX_ENCODED_BUNDLE_CHARS = 2800
    private const val MAX_JSON_BYTES = 64 * 1024
    private val ALLOWED_TYPES = setOf("template", "glyph")
    private val ID_PATTERN = Regex("^[A-Za-z0-9._-]{1,128}$")
    private val HTTPS_HOSTS = setOf("nothing-modes-infos-team.tdvorak.dev", "nothing-modes.vercel.app")
    private val URL_PATTERN = Regex("""(?:https?://|nothingmodes://)[^\s"'<>]+""", RegexOption.IGNORE_CASE)

    fun communityUrl(type: String, id: String): String =
        "${AppLinks.COMMUNITY_BASE}/import?type=${enc(type)}&id=${enc(id)}"

    fun legacyUrl(type: String, id: String): String =
        "${AppLinks.IMPORT_SCHEME}://${AppLinks.IMPORT_HOST}?type=${enc(type)}&id=${enc(id)}"

    /** Encodes a scrubbed export into a short QR-safe scheme link, or null when it does not fit. */
    fun bundleUrl(json: String): String? {
        val encoded = encodeBundle(json) ?: return null
        return "${AppLinks.IMPORT_SCHEME}://${AppLinks.IMPORT_HOST}?bundle=$encoded"
    }

    fun encodeBundle(json: String): String? {
        if (json.isBlank() || json.toByteArray(StandardCharsets.UTF_8).size > MAX_JSON_BYTES) return null
        val compressed = deflate(json.toByteArray(StandardCharsets.UTF_8))
        val encoded = BUNDLE_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
        return encoded.takeIf { it.length <= MAX_ENCODED_BUNDLE_CHARS }
    }

    fun decodeBundle(encoded: String): String? {
        if (!encoded.startsWith(BUNDLE_PREFIX) || encoded.length > MAX_ENCODED_BUNDLE_CHARS) return null
        val payload =
            runCatching {
                Base64.getUrlDecoder().decode(encoded.removePrefix(BUNDLE_PREFIX))
            }.getOrNull() ?: return null
        val bytes = inflateBounded(payload) ?: return null
        return runCatching { String(bytes, StandardCharsets.UTF_8) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun parseLink(raw: String): ImportLink? {
        val candidate = raw.trim().trimEnd('.', ',', ';', '!', '?', ')', ']', '"', '\'')
        if (candidate.isBlank()) return null
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        return when {
            scheme == AppLinks.IMPORT_SCHEME && host == AppLinks.IMPORT_HOST -> parseQuery(query(uri))
            scheme == "https" && host in HTTPS_HOSTS && uri.path?.trim('/') == "import" -> parseQuery(query(uri))
            else -> null
        }
    }

    fun findInText(text: String): ImportLink? =
        URL_PATTERN.findAll(text).firstNotNullOfOrNull { match -> parseLink(match.value) }

    private fun parseQuery(params: Map<String, String>): ImportLink? {
        params["bundle"]?.takeIf { it.isNotBlank() }?.let { encoded ->
            return decodeBundle(encoded)?.let(ImportLink::Bundle)
        }
        val type = params["type"]?.lowercase() ?: "template"
        val id = params["id"]?.trim() ?: return null
        if (type !in ALLOWED_TYPES || !ID_PATTERN.matches(id)) return null
        return ImportLink.Community(type, id)
    }

    private fun query(uri: URI): Map<String, String> =
        uri.rawQuery
            ?.split('&')
            ?.mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = dec(pair.substring(0, idx)) ?: return@mapNotNull null
                val value = dec(pair.substring(idx + 1)) ?: return@mapNotNull null
                key to value
            }?.toMap()
            .orEmpty()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun dec(value: String): String? =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrNull()

    private fun deflate(bytes: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        return try {
            deflater.setInput(bytes)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(1024)
            while (!deflater.finished()) {
                val count = deflater.deflate(buffer)
                if (count > 0) out.write(buffer, 0, count)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflateBounded(bytes: ByteArray): ByteArray? {
        val inflater = Inflater(true)
        return try {
            inflater.setInput(bytes)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(1024)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) return null
                    continue
                }
                if (out.size() + count > MAX_JSON_BYTES) return null
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } catch (e: Exception) {
            null
        } finally {
            inflater.end()
        }
    }
}
