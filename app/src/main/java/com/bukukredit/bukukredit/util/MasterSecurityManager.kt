package com.bukukredit.bukukredit.util

import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class PasswordStrengthLevel(val labelId: String, val minScore: Int) {
    WEAK("Lemah", 0),
    MEDIUM("Sedang", 40),
    STRONG("Kuat", 70),
    VERY_STRONG("Sangat Kuat", 90)
}

data class PasswordStrengthReport(
    val score: Int,
    val level: PasswordStrengthLevel,
    val advice: String
)

data class SecurityAuditEntry(
    val timestampMillis: Long = System.currentTimeMillis(),
    val action: String = "",
    val detail: String = "",
    val success: Boolean = true
)

data class MasterSecurityPreferences(
    val customMasterPasswordHash: String = "",
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val requirePinForSensitiveActions: Boolean = true,
    val autoLockMinutes: Int = 5,
    val screenSecurityFlagEnabled: Boolean = false,
    val failedLoginAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val auditLogJson: String = "[]"
) {
    val hasCustomMasterPassword: Boolean
        get() = customMasterPasswordHash.length >= 16

    fun isCurrentlyLockedOut(nowMillis: Long = System.currentTimeMillis()): Boolean =
        lockoutUntilMillis > nowMillis

    fun remainingLockoutSeconds(nowMillis: Long = System.currentTimeMillis()): Int =
        if (lockoutUntilMillis > nowMillis) {
            ((lockoutUntilMillis - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(1)
        } else {
            0
        }

    fun securityScorePercent(): Int {
        var score = 25 // Base: Google Auth + Brute-force shield always active
        if (hasCustomMasterPassword) score += 25
        if (pinEnabled && pinHash.isNotBlank()) score += 25
        if (pinEnabled && requirePinForSensitiveActions) score += 10
        if (pinEnabled && autoLockMinutes > 0) score += 5
        if (screenSecurityFlagEnabled) score += 10
        return score.coerceIn(0, 100)
    }

    fun parsedAuditLog(): List<SecurityAuditEntry> =
        MasterSecurityManager.parseAuditLog(auditLogJson)
}

/**
 * Cryptographic security helper for Master Super User protection:
 * - Salted PBKDF2-HMAC-SHA256 hashing for Master password & 6-digit Security PIN
 * - Constant-time verification with legacy SHA-256 fallback compatibility
 * - Progressive brute-force lockout calculation
 * - Capped JSON security audit log manager
 */
object MasterSecurityManager {
    private const val PBKDF2_PREFIX_V1 = "pbkdf2_v1$"
    private const val PBKDF2_PREFIX_V2 = "pbkdf2_v2$"
    private const val PBKDF2_ITERATIONS_V1 = 12_000
    private const val PBKDF2_ITERATIONS_V2 = 100_000
    private const val PBKDF2_MIN_ITERATIONS = 10_000
    private const val PBKDF2_MAX_ITERATIONS = 500_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_BYTES = 16
    const val MAX_FAILED_ATTEMPTS = 5
    const val MAX_AUDIT_ENTRIES = 40

    private val secureRandom = SecureRandom()

    fun hashSecretPbkdf2(secretPlain: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val chars = secretPlain.toCharArray()
        val derived = try {
            derivePbkdf2(chars, salt, PBKDF2_ITERATIONS_V2, PBKDF2_KEY_BITS)
        } finally {
            chars.fill('\u0000')
        }
        return "$PBKDF2_PREFIX_V2$PBKDF2_ITERATIONS_V2$${bytesToHex(salt)}$${bytesToHex(derived)}"
    }

    fun verifySecret(secretPlain: String, storedHash: String?): Boolean {
        if (secretPlain.isEmpty() || storedHash.isNullOrBlank()) return false
        return when {
            storedHash.startsWith(PBKDF2_PREFIX_V2) -> {
                val parts = storedHash.removePrefix(PBKDF2_PREFIX_V2).split("$")
                if (parts.size != 3) return false
                val iterations = parts[0].toIntOrNull()
                    ?.takeIf { it in PBKDF2_MIN_ITERATIONS..PBKDF2_MAX_ITERATIONS }
                    ?: return false
                val salt = hexToBytes(parts[1]) ?: return false
                val expected = hexToBytes(parts[2]) ?: return false
                if (salt.isEmpty() || expected.isEmpty()) return false
                val chars = secretPlain.toCharArray()
                val actual = try {
                    derivePbkdf2(chars, salt, iterations, expected.size * 8)
                } finally {
                    chars.fill('\u0000')
                }
                constantTimeEquals(actual, expected)
            }
            storedHash.startsWith(PBKDF2_PREFIX_V1) -> {
                val parts = storedHash.removePrefix(PBKDF2_PREFIX_V1).split("$")
                if (parts.size != 2) return false
                val salt = hexToBytes(parts[0]) ?: return false
                val expected = hexToBytes(parts[1]) ?: return false
                if (salt.isEmpty() || expected.isEmpty()) return false
                val chars = secretPlain.toCharArray()
                val actual = try {
                    derivePbkdf2(chars, salt, PBKDF2_ITERATIONS_V1, expected.size * 8)
                } finally {
                    chars.fill('\u0000')
                }
                constantTimeEquals(actual, expected)
            }
            else -> {
                // Backward compatibility with legacy SHA-256 hashes
                val legacy = StaffAuthConstants.sha256(secretPlain)
                constantTimeEquals(legacy.toByteArray(Charsets.UTF_8), storedHash.toByteArray(Charsets.UTF_8))
            }
        }
    }

    fun hasConfiguredMasterPassword(
        localCustomHash: String?,
        cloudCustomHash: String?
    ): Boolean {
        return !localCustomHash.isNullOrBlank() && localCustomHash.length >= 16 ||
            !cloudCustomHash.isNullOrBlank() && cloudCustomHash.length >= 16
    }

    fun verifyMasterPassword(
        inputPassword: String,
        localCustomHash: String?,
        cloudCustomHash: String?
    ): Boolean {
        if (inputPassword.isEmpty()) return false
        val validLocal = localCustomHash?.takeIf { it.length >= 16 }
        val validCloud = cloudCustomHash?.takeIf { it.length >= 16 }
        if (validLocal != null) {
            return verifySecret(inputPassword, validLocal)
        }
        if (validCloud != null) {
            return verifySecret(inputPassword, validCloud)
        }
        // Embedded default Master password was removed; Master Owner must create a fresh password on login.
        return false
    }

    fun computeLockoutDurationMillis(failedAttempts: Int): Long {
        if (failedAttempts < MAX_FAILED_ATTEMPTS) return 0L
        val over = (failedAttempts - MAX_FAILED_ATTEMPTS).coerceIn(0, 4)
        // Progressive lockout: 60s -> 120s -> 240s -> 480s -> 900s
        val seconds = when (over) {
            0 -> 60L
            1 -> 120L
            2 -> 240L
            3 -> 480L
            else -> 900L
        }
        return seconds * 1000L
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 6 && pin.all { it.isDigit() }

    fun evaluatePasswordStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(0, PasswordStrengthLevel.WEAK, "Masukkan minimal 8 karakter")
        }
        var score = 0
        if (password.length >= 8) score += 25 else if (password.length >= 6) score += 12
        if (password.length >= 12) score += 15
        if (password.any { it.isLowerCase() }) score += 15
        if (password.any { it.isUpperCase() }) score += 15
        if (password.any { it.isDigit() }) score += 15
        if (password.any { !it.isLetterOrDigit() }) score += 15

        val clamped = score.coerceIn(0, 100)
        val level = when {
            clamped >= 90 -> PasswordStrengthLevel.VERY_STRONG
            clamped >= 70 -> PasswordStrengthLevel.STRONG
            clamped >= 40 -> PasswordStrengthLevel.MEDIUM
            else -> PasswordStrengthLevel.WEAK
        }
        val advice = when {
            password.length < 8 -> "Gunakan minimal 8 karakter"
            !password.any { it.isUpperCase() } -> "Tambahkan huruf besar (A-Z)"
            !password.any { it.isDigit() } -> "Tambahkan angka (0-9)"
            !password.any { !it.isLetterOrDigit() } -> "Tambahkan simbol (!@#\$_) agar makin kuat"
            else -> "Kombinasi sandi sudah sangat aman"
        }
        return PasswordStrengthReport(clamped, level, advice)
    }

    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitizeField(raw: String, maxLen: Int): String =
        raw.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace('\n', ' ').trim().take(maxLen)

    fun appendAuditLog(
        existingJson: String,
        action: String,
        detail: String,
        success: Boolean,
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val current = parseAuditLog(existingJson).toMutableList()
        current.add(
            0,
            SecurityAuditEntry(
                timestampMillis = timestampMillis,
                action = sanitizeField(action, 80),
                detail = sanitizeField(detail, 180),
                success = success
            )
        )
        val trimmed = current.take(MAX_AUDIT_ENTRIES)
        return trimmed.joinToString(RECORD_SEP) { entry ->
            listOf(
                entry.timestampMillis.toString(),
                if (entry.success) "1" else "0",
                sanitizeField(entry.action, 80),
                sanitizeField(entry.detail, 180)
            ).joinToString(FIELD_SEP)
        }
    }

    fun parseAuditLog(serialized: String): List<SecurityAuditEntry> {
        if (serialized.isBlank() || serialized == "[]") return emptyList()
        return serialized.split(RECORD_SEP).mapNotNull { line ->
            val parts = line.split(FIELD_SEP)
            if (parts.size < 3) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            val ok = parts[1] == "1"
            val act = parts[2]
            val det = parts.getOrNull(3).orEmpty()
            SecurityAuditEntry(timestampMillis = ts, action = act, detail = det, success = ok)
        }
    }

    private fun derivePbkdf2(password: CharArray, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, keyBits)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789abcdef"
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = hexChars[v ushr 4]
            out[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(out)
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
