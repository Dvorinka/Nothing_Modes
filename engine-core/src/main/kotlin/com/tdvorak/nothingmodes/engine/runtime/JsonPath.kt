package com.tdvorak.nothingmodes.engine.runtime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Minimal dependency-free JSON path extractor for automation responses. */
object JsonPath {
    sealed interface Result {
        data class Found(
            val value: String,
        ) : Result

        data class Failure(
            val reason: String,
        ) : Result
    }

    fun extract(
        jsonText: String,
        path: String,
    ): Result {
        val root =
            runCatching { Json.parseToJsonElement(jsonText) }
                .getOrNull()
                ?: return Result.Failure("invalid JSON")
        val trimmed = path.trim()
        if (trimmed.isEmpty() || trimmed == "$") return Result.Found(render(root))
        val tokens =
            parseTokens(trimmed.removePrefix("$.").removePrefix("$"))
                ?: return Result.Failure("invalid path")
        if (tokens.isEmpty()) return Result.Found(render(root))
        var current = root
        for (token in tokens) {
            current =
                when (token) {
                    is Token.Key -> (current as? JsonObject)?.get(token.name)
                    is Token.Index -> (current as? JsonArray)?.getOrNull(token.index)
                } ?: return Result.Failure("path not found")
        }
        return Result.Found(render(current))
    }

    private fun render(element: JsonElement): String =
        when (element) {
            is JsonNull -> "null"
            is JsonPrimitive ->
                if (element.isString) element.content else element.toString()
            else -> element.toString()
        }

    private sealed interface Token {
        data class Key(val name: String) : Token

        data class Index(val index: Int) : Token
    }

    private fun parseTokens(raw: String): List<Token>? {
        if (raw.isEmpty()) return emptyList()
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < raw.length) {
            when (val ch = raw[i]) {
                '.' -> {
                    i++
                    val start = i
                    while (i < raw.length && raw[i] != '.' && raw[i] != '[') i++
                    if (i == start) return null
                    val key = raw.substring(start, i)
                    tokens += if (key == "*") Token.Key("*") else Token.Key(unquote(key))
                }
                '[' -> {
                    val close = raw.indexOf(']', i + 1)
                    if (close < 0) return null
                    val inner = raw.substring(i + 1, close).trim()
                    if (inner.isEmpty()) return null
                    val index = inner.toIntOrNull()
                    if (index != null) {
                        if (index < 0) return null
                        tokens += Token.Index(index)
                    } else {
                        tokens += Token.Key(unquote(inner))
                    }
                    i = close + 1
                    if (i < raw.length && raw[i] != '.' && raw[i] != '[') return null
                }
                else -> {
                    val start = i
                    while (i < raw.length && raw[i] != '.' && raw[i] != '[') i++
                    val key = raw.substring(start, i)
                    if (key.isEmpty()) return null
                    tokens += Token.Key(unquote(key))
                }
            }
        }
        return tokens
    }

    private fun unquote(raw: String): String =
        raw.trim().removeSurrounding("\"").removeSurrounding("'")
}
