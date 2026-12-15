package com.bukukredit.bukukredit.util

import java.util.concurrent.atomic.AtomicInteger

/**
 * Centralized input validation & sanitization engine protecting against XSS/HTML payloads,
 * control-character injection, CSV/Excel formula injection, and unsafe URL schemes.
 */
object InputSanitizer {
    private val SCRIPT_BLOCK_REGEX = Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val JS_SCHEME_REGEX = Regex("(javascript|vbscript|data):", RegexOption.IGNORE_CASE)
    private val EVENT_HANDLER_REGEX = Regex("on[a-z]+\\s*=", RegexOption.IGNORE_CASE)
    private val NOSQL_OPERATOR_REGEX = Regex("\\$(where|ne|gt|gte|lt|lte|regex|expr|in|nin)\\b", RegexOption.IGNORE_CASE)
    private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val PATH_TRAVERSAL_REGEX = Regex("(\\.\\.[/\\\\]|[/\\\\])")

    private val neutralizedCount = AtomicInteger(0)

    val totalSanitizedThreats: Int
        get() = neutralizedCount.get()

    /**
     * Cleans free-form user text (names, notes, addresses, chat messages) by removing
     * dangerous script/HTML fragments, NoSQL operators, and non-printable control characters
     * while preserving normal Indonesian punctuation and newlines (when [allowNewlines] is true).
     */
    fun sanitizeText(
        raw: String,
        maxLength: Int = 500,
        allowNewlines: Boolean = false
    ): String {
        if (raw.isEmpty()) return ""
        var cleaned = raw
        val withoutScripts = SCRIPT_BLOCK_REGEX.replace(cleaned, "")
        val withoutTags = HTML_TAG_REGEX.replace(withoutScripts, "")
        val withoutSchemes = JS_SCHEME_REGEX.replace(withoutTags, "")
        val withoutHandlers = EVENT_HANDLER_REGEX.replace(withoutSchemes, "")
        val withoutOperators = NOSQL_OPERATOR_REGEX.replace(withoutHandlers, "")
        cleaned = CONTROL_CHAR_REGEX.replace(withoutOperators, "")
        if (!allowNewlines) {
            cleaned = cleaned.replace('\n', ' ').replace('\r', ' ')
        }
        cleaned = cleaned.trim().take(maxLength)
        if (cleaned.length < raw.trim().take(maxLength).length) {
            neutralizedCount.incrementAndGet()
        }
        return cleaned
    }

    /**
     * Sanitizes a search keyword cleanly without breaking normal filtering.
     */
    fun sanitizeSearchQuery(raw: String, maxLength: Int = 80): String {
        return sanitizeText(raw, maxLength = maxLength, allowNewlines = false)
    }

    /**
     * Prevents CSV / Spreadsheet formula injection (=, +, -, @, tab, CR) when exporting reports.
     */
    fun sanitizeCsvCell(raw: String): String {
        val clean = sanitizeText(raw, maxLength = 300, allowNewlines = false)
            .replace(",", " ")
            .replace("\"", "'")
        if (clean.isEmpty()) return ""
        val first = clean.first()
        return if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t') {
            neutralizedCount.incrementAndGet()
            "'$clean"
        } else {
            clean
        }
    }

    /**
     * Validates an external URL strictly allowing only HTTPS links (blocks javascript:, file:, data:, etc.).
     */
    fun sanitizeHttpsUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (JS_SCHEME_REGEX.containsMatchIn(trimmed)) {
            neutralizedCount.incrementAndGet()
            return null
        }
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            return null
        }
        if (trimmed.length > 2048 || trimmed.any { it.isWhitespace() || it.code < 32 }) {
            neutralizedCount.incrementAndGet()
            return null
        }
        return trimmed
    }

    /**
     * Neutralizes path traversal sequences (../, /, \) in uploaded or exported file names.
     */
    fun sanitizeFileName(raw: String, maxLength: Int = 120): String {
        val base = sanitizeText(raw, maxLength = maxLength, allowNewlines = false)
        val safe = PATH_TRAVERSAL_REGEX.replace(base, "_").trim('.')
        if (safe != base) {
            neutralizedCount.incrementAndGet()
        }
        return safe.take(maxLength)
    }

    /**
     * Keeps digits only for NIK / KTP numbers (max 16 digits).
     */
    fun sanitizeNik(raw: String): String = raw.filter(Char::isDigit).take(16)

    /**
     * Keeps safe phone characters (+ and digits, max 18 chars).
     */
    fun sanitizePhone(raw: String): String {
        val trimmed = raw.trim()
        val prefixPlus = trimmed.startsWith("+")
        val digits = trimmed.filter(Char::isDigit).take(16)
        return if (prefixPlus && digits.isNotEmpty()) "+$digits" else digits
    }
}
