package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.TextMatchMode

/**
 * Text filters for triggers (#77). Regex runs against text strangers control
 * (incoming messages), so a bad pattern must not hang the engine: input and
 * pattern are capped, and matching aborts after a fixed number of character
 * reads, which bounds catastrophic backtracking. An aborted or invalid regex
 * is a non-match.
 */
object TextMatcher {
    private const val MAX_INPUT = 4_000
    private const val MAX_PATTERN = 256
    private const val READ_BUDGET = 200_000

    private val compiled = HashMap<String, Regex?>()

    /** Null [pattern] means no filter. A filter on missing text never matches. */
    fun matches(
        pattern: String?,
        value: String?,
        mode: TextMatchMode,
    ): Boolean {
        if (pattern == null) return true
        val text = value ?: return false
        return when (mode) {
            TextMatchMode.CONTAINS -> text.contains(pattern, ignoreCase = true)
            TextMatchMode.EXACT -> text.trim().equals(pattern.trim(), ignoreCase = true)
            TextMatchMode.REGEX -> regexMatches(pattern, text)
        }
    }

    /** Whether [pattern] compiles — for validating input in the editor. */
    fun isValidRegex(pattern: String): Boolean = pattern.length <= MAX_PATTERN && regexFor(pattern) != null

    private fun regexMatches(
        pattern: String,
        text: String,
    ): Boolean {
        val regex = regexFor(pattern) ?: return false
        return try {
            regex.containsMatchIn(BudgetedText(text.take(MAX_INPUT), intArrayOf(READ_BUDGET)))
        } catch (_: BudgetExceeded) {
            false
        }
    }

    private fun regexFor(pattern: String): Regex? {
        if (pattern.length > MAX_PATTERN) return null
        return synchronized(compiled) {
            compiled.getOrPut(pattern) {
                runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull()
            }
        }
    }

    /** Throws once the shared read budget is spent. */
    private class BudgetedText(
        private val text: CharSequence,
        private val budget: IntArray,
    ) : CharSequence {
        override val length: Int get() = text.length

        override fun get(index: Int): Char {
            if (--budget[0] < 0) throw BudgetExceeded
            return text[index]
        }

        override fun subSequence(
            startIndex: Int,
            endIndex: Int,
        ): CharSequence = BudgetedText(text.subSequence(startIndex, endIndex), budget)

        override fun toString(): String = text.toString()
    }

    private object BudgetExceeded : RuntimeException("regex read budget exceeded", null, false, false) {
        private fun readResolve(): Any = BudgetExceeded
    }
}
