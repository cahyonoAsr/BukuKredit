package com.bukukredit.bukukredit.util

import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import java.security.SecureRandom
import java.util.Locale

data class EmailOtpChallenge(
    val emailNormalized: String,
    val otpSaltHex: String,
    val otpHashHex: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val resendAvailableAtMillis: Long,
    val attemptsUsed: Int = 0,
    val maxAttempts: Int = EmailOtpResetManager.MAX_VERIFY_ATTEMPTS,
    val verified: Boolean = false
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis > expiresAtMillis

    fun remainingSeconds(nowMillis: Long = System.currentTimeMillis()): Int =
        if (expiresAtMillis > nowMillis) {
            ((expiresAtMillis - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(1)
        } else {
            0
        }

    fun resendCooldownSeconds(nowMillis: Long = System.currentTimeMillis()): Int =
        if (resendAvailableAtMillis > nowMillis) {
            ((resendAvailableAtMillis - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(1)
        } else {
            0
        }

    fun remainingAttempts(): Int = (maxAttempts - attemptsUsed).coerceAtLeast(0)
}

sealed interface EmailOtpVerifyResult {
    data class Verified(val updatedChallenge: EmailOtpChallenge) : EmailOtpVerifyResult
    data class InvalidCode(val updatedChallenge: EmailOtpChallenge, val remainingAttempts: Int) : EmailOtpVerifyResult
    data object Expired : EmailOtpVerifyResult
    data object LockedOut : EmailOtpVerifyResult
}

/**
 * Cryptographic 6-digit email OTP challenge manager for password reset flows:
 * - CSPRNG 6-digit code generation (never hardcoded)
 * - Per-challenge 128-bit random salt + SHA-256 constant-time verification
 * - 5-minute TTL, 60-second resend cooldown, and 5-attempt brute-force cap
 */
object EmailOtpResetManager {
    const val OTP_LENGTH = 6
    const val OTP_TTL_MILLIS = 5L * 60L * 1000L
    const val RESEND_COOLDOWN_MILLIS = 60L * 1000L
    const val MAX_VERIFY_ATTEMPTS = 5

    private val secureRandom = SecureRandom()

    fun generateChallenge(
        email: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, EmailOtpChallenge> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) {
            "Alamat email tidak valid untuk pengiriman OTP."
        }
        val codeInt = secureRandom.nextInt(1_000_000)
        val plainOtp = String.format(Locale.US, "%06d", codeInt)
        val saltBytes = ByteArray(16)
        secureRandom.nextBytes(saltBytes)
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hashHex = computeOtpHash(cleanEmail, saltHex, plainOtp)
        val challenge = EmailOtpChallenge(
            emailNormalized = cleanEmail,
            otpSaltHex = saltHex,
            otpHashHex = hashHex,
            createdAtMillis = nowMillis,
            expiresAtMillis = nowMillis + OTP_TTL_MILLIS,
            resendAvailableAtMillis = nowMillis + RESEND_COOLDOWN_MILLIS,
            attemptsUsed = 0,
            maxAttempts = MAX_VERIFY_ATTEMPTS,
            verified = false
        )
        return plainOtp to challenge
    }

    fun verifyCode(
        challenge: EmailOtpChallenge,
        inputOtp: String,
        nowMillis: Long = System.currentTimeMillis()
    ): EmailOtpVerifyResult {
        if (challenge.isExpired(nowMillis)) return EmailOtpVerifyResult.Expired
        if (challenge.attemptsUsed >= challenge.maxAttempts) return EmailOtpVerifyResult.LockedOut
        val cleanOtp = inputOtp.filter(Char::isDigit)
        val expectedBytes = challenge.otpHashHex.toByteArray(Charsets.UTF_8)
        val actualBytes = if (cleanOtp.length == OTP_LENGTH) {
            computeOtpHash(challenge.emailNormalized, challenge.otpSaltHex, cleanOtp).toByteArray(Charsets.UTF_8)
        } else {
            ByteArray(0)
        }
        if (constantTimeEquals(actualBytes, expectedBytes)) {
            return EmailOtpVerifyResult.Verified(challenge.copy(verified = true))
        }
        val nextAttempts = challenge.attemptsUsed + 1
        val nextChallenge = challenge.copy(attemptsUsed = nextAttempts)
        return if (nextAttempts >= challenge.maxAttempts) {
            EmailOtpVerifyResult.LockedOut
        } else {
            EmailOtpVerifyResult.InvalidCode(
                updatedChallenge = nextChallenge,
                remainingAttempts = nextChallenge.remainingAttempts()
            )
        }
    }

    fun maskEmail(email: String): String {
        val clean = email.trim()
        val at = clean.indexOf('@')
        if (at <= 1) return clean
        val local = clean.substring(0, at)
        val domain = clean.substring(at)
        val visibleStart = local.take(2)
        val visibleEnd = if (local.length > 4) local.takeLast(1) else ""
        val stars = "*".repeat((local.length - visibleStart.length - visibleEnd.length).coerceIn(2, 6))
        return "$visibleStart$stars$visibleEnd$domain"
    }

    fun formatCountdown(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val min = safe / 60
        val sec = safe % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    private fun computeOtpHash(emailNormalized: String, saltHex: String, plainOtp: String): String =
        StaffAuthConstants.sha256("bukukredit_otp_v1|$emailNormalized|$saltHex|$plainOtp")

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.isEmpty() || a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }
}
