package com.bukukredit.bukukredit

import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserAccessStatus
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.service.AppSoundEngine
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.SoundClip
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SoundPackPreset
import com.bukukredit.bukukredit.ui.theme.StudioWallpaperManager
import com.bukukredit.bukukredit.ui.theme.TOP_CONTENT_GAP_1MM_DP
import com.bukukredit.bukukredit.util.EmailOtpResetManager
import com.bukukredit.bukukredit.util.EmailOtpVerifyResult
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.google.firebase.Timestamp
import java.security.MessageDigest
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive JUnit4 QA suite for BukuKredit v2.38.0 covering positive, negative, and edge cases:
 * 1. Master password without embedded hardcoded secret + first-time setup
 * 2. Email OTP forgot-password cryptographic lifecycle (TTL, cooldown, max attempts, masking)
 * 3. Automatic 7-day Super User registration + Master Owner blocking precedence
 * 4. 50 completely unique synthesized audio effects (SHA-256 PCM uniqueness verification)
 * 5. Crystal Glass appearance defaults (sharp unblurred background, foreground-only blur),
 *    gallery wallpaper palette harmonization, and uniform 1 mm (6.dp) 5-tab top gap
 */
class ReleaseV238ComprehensiveUnitTest {

    @Test
    fun masterPassword_hasNoHardcodedDefault_andValidatesFreshPbkdf2Setup() {
        // Negative: unconfigured master has no active password and rejects arbitrary or injection strings
        assertFalse(MasterSecurityManager.hasConfiguredMasterPassword(null, null))
        assertFalse(MasterSecurityManager.hasConfiguredMasterPassword("", "   "))
        assertFalse(MasterSecurityManager.verifyMasterPassword("admin123", null, null))
        assertFalse(MasterSecurityManager.verifyMasterPassword("' OR '1'='1", null, null))

        // Positive: fresh PBKDF2 password created in login form works for both local & cloud hashes
        val freshHash = MasterSecurityManager.hashSecretPbkdf2("KunciUtama#2026")
        assertTrue(MasterSecurityManager.hasConfiguredMasterPassword(freshHash, null))
        assertTrue(MasterSecurityManager.hasConfiguredMasterPassword(null, freshHash))
        assertTrue(MasterSecurityManager.verifyMasterPassword("KunciUtama#2026", freshHash, null))
        assertTrue(MasterSecurityManager.verifyMasterPassword("KunciUtama#2026", null, freshHash))

        // Negative: wrong case or tampered string rejected
        assertFalse(MasterSecurityManager.verifyMasterPassword("kunciutama#2026", freshHash, null))
        assertFalse(MasterSecurityManager.verifyMasterPassword("KunciUtama#2025", freshHash, null))
    }

    @Test
    fun emailOtpReset_positiveNegativeAndEdgeCases() {
        val t0 = 1_765_000_000_000L
        val (code, challenge) = EmailOtpResetManager.generateChallenge(
            email = "Toko.Baru@Gmail.com ",
            nowMillis = t0
        )

        // Positive: exact 6-digit numeric OTP and normalized lowercase target email
        assertEquals(6, code.length)
        assertTrue(code.all { it.isDigit() })
        assertEquals("toko.baru@gmail.com", challenge.emailNormalized)

        // Edge: resend cooldown blocks for 60s, then releases
        assertEquals(60, challenge.resendCooldownSeconds(t0))
        assertEquals(1, challenge.resendCooldownSeconds(t0 + 59_000L))
        assertEquals(0, challenge.resendCooldownSeconds(t0 + 60_000L))

        // Negative: wrong input increments attempts and returns remaining tries
        val wrongCode = if (code == "000000") "999999" else "000000"
        val wrong1 = EmailOtpResetManager.verifyCode(challenge, wrongCode, t0 + 5_000L)
        assertTrue(wrong1 is EmailOtpVerifyResult.InvalidCode)
        val wrong1Invalid = wrong1 as EmailOtpVerifyResult.InvalidCode
        assertEquals(4, wrong1Invalid.remainingAttempts)

        // Positive: valid code succeeds even with surrounding spaces
        val valid = EmailOtpResetManager.verifyCode(wrong1Invalid.updatedChallenge, " $code ", t0 + 10_000L)
        assertTrue(valid is EmailOtpVerifyResult.Verified)
        assertTrue((valid as EmailOtpVerifyResult.Verified).updatedChallenge.verified)

        // Edge: lockout after 5 wrong attempts blocks even the real code afterwards
        var current = challenge
        val bogus = if (code == "123456") "654321" else "123456"
        var lastRes: EmailOtpVerifyResult? = null
        repeat(EmailOtpResetManager.MAX_VERIFY_ATTEMPTS) {
            val stepResult = EmailOtpResetManager.verifyCode(current, bogus, t0 + 2_000L)
            lastRes = stepResult
            if (stepResult is EmailOtpVerifyResult.InvalidCode) {
                current = stepResult.updatedChallenge
            }
        }
        assertTrue(lastRes is EmailOtpVerifyResult.LockedOut)
        val exhaustedChallenge = challenge.copy(attemptsUsed = EmailOtpResetManager.MAX_VERIFY_ATTEMPTS)
        val afterLock = EmailOtpResetManager.verifyCode(exhaustedChallenge, code, t0 + 3_000L)
        assertTrue(afterLock is EmailOtpVerifyResult.LockedOut)

        // Edge: expiry after 5 minutes rejects even valid OTP
        val expiredRes = EmailOtpResetManager.verifyCode(
            challenge,
            code,
            t0 + EmailOtpResetManager.OTP_TTL_MILLIS + 1L
        )
        assertTrue(expiredRes is EmailOtpVerifyResult.Expired)

        // Edge: email masking & countdown formatting
        assertEquals("sa******l@gmail.com", EmailOtpResetManager.maskEmail("saputragadel@gmail.com"))
        assertEquals("a@b.id", EmailOtpResetManager.maskEmail("a@b.id"))
        assertEquals("ab**@b.id", EmailOtpResetManager.maskEmail("ab@b.id"))
        assertEquals("05:00", EmailOtpResetManager.formatCountdown(300))
        assertEquals("00:00", EmailOtpResetManager.formatCountdown(-5))
    }

    @Test
    fun autoSevenDaySuperUserTrial_activatesAutomatically_expiresAtDay7_andMasterBlockOverrides() {
        val dayMs = StaffAuthConstants.MILLIS_PER_DAY
        val registeredAt = 1_765_000_000_000L
        val registrantEmail = "cabang.baru@gmail.com"
        val passHash = MasterSecurityManager.hashSecretPbkdf2("SandiCabang#7")

        val pendingReq = SuperUserRegistrationRequest(
            id = "req_01",
            email = registrantEmail,
            displayName = "Budi Santoso",
            passwordHash = passHash,
            requestedDays = StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS,
            status = SuperUserRequestStatus.PENDING.name,
            createdAt = Timestamp(Date(registeredAt))
        )

        // Positive: immediately active upon registration (day 0) with 7-day auto-trial
        val effectiveTrial = StaffAuthConstants.resolveEffectiveSuperUserLicense(
            ownLicense = null,
            ownLatestRequest = pendingReq,
            nowMillis = registeredAt + 1_000L
        )
        assertNotNull(effectiveTrial)
        assertEquals(registeredAt + 7L * dayMs, effectiveTrial!!.expiresAtMillis)
        assertTrue(effectiveTrial.active)
        val evalDay0 = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = registrantEmail,
            ownLicense = null,
            nowMillis = registeredAt + 1_000L,
            ownLatestRequest = pendingReq
        )
        assertTrue(evalDay0 is SuperUserAccessStatus.ActiveLicensed)
        assertEquals(7, (evalDay0 as SuperUserAccessStatus.ActiveLicensed).remainingDays)

        // Boundary: still active at 6 days 23 hours 59 minutes
        val evalJustBeforeExpiry = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = registrantEmail,
            ownLicense = null,
            nowMillis = registeredAt + 7L * dayMs - 60_000L,
            ownLatestRequest = pendingReq
        )
        assertTrue(evalJustBeforeExpiry is SuperUserAccessStatus.ActiveLicensed)
        assertEquals(1, (evalJustBeforeExpiry as SuperUserAccessStatus.ActiveLicensed).remainingDays)

        // Boundary: expired at exactly 7 days + 1 ms
        val evalExpired = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = registrantEmail,
            ownLicense = null,
            nowMillis = registeredAt + 7L * dayMs + 1L,
            ownLatestRequest = pendingReq
        )
        assertTrue(evalExpired is SuperUserAccessStatus.Expired)

        // Security override: Master Owner blocking immediately suspends access even within 7 days!
        val blockedLicense = SuperUserLicense(
            email = registrantEmail,
            displayName = "Budi Santoso",
            active = false,
            suspendReason = "Diblokir oleh Super User Utama",
            expiresAtMillis = registeredAt + 7L * dayMs
        )
        val evalBlockedByLicense = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = registrantEmail,
            ownLicense = blockedLicense,
            nowMillis = registeredAt + dayMs,
            ownLatestRequest = pendingReq
        )
        assertTrue(evalBlockedByLicense is SuperUserAccessStatus.Inactive)

        // Security override: Master Owner clicking "Blokir" (REJECTED request) also immediately disables access
        val rejectedReq = pendingReq.copy(status = SuperUserRequestStatus.REJECTED.name)
        val rejectedLicense = StaffAuthConstants.resolveEffectiveSuperUserLicense(
            ownLicense = null,
            ownLatestRequest = rejectedReq,
            nowMillis = registeredAt + dayMs
        )
        assertNotNull(rejectedLicense)
        assertFalse(rejectedLicense!!.active)
        val evalBlockedByRejectedReq = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = registrantEmail,
            ownLicense = null,
            nowMillis = registeredAt + dayMs,
            ownLatestRequest = rejectedReq
        )
        assertTrue(evalBlockedByRejectedReq is SuperUserAccessStatus.Inactive)

        // Master Owner remains permanently unrestricted
        val masterEval = StaffAuthConstants.evaluateSuperUserAccess(
            activeGoogleEmail = StaffAuthConstants.SUPER_USER_ID,
            ownLicense = null,
            nowMillis = registeredAt + 365L * dayMs,
            ownLatestRequest = null
        )
        assertEquals(SuperUserAccessStatus.MasterUnlimited, masterEval)
    }

    @Test
    fun soundEngine_hasExactly50PlayableUniqueSounds_withDistinctPcmSignaturesAndValidWavHeaders() {
        val playable = SoundClip.playableClips
        assertEquals("Must provide exactly 50 playable unique sounds", 50, playable.size)
        assertFalse("NONE must not be included in playableClips", playable.contains(SoundClip.NONE))

        // Verify all Indonesian labels are unique
        val distinctLabels = playable.map { it.labelId.trim().lowercase() }.toSet()
        assertEquals("Every sound clip must have a unique Indonesian label", 50, distinctLabels.size)

        // Verify every single sound synthesizes non-empty PCM & 100% unique SHA-256 waveform hash
        val digest = MessageDigest.getInstance("SHA-256")
        val pcmHashes = mutableSetOf<String>()
        for (clip in playable) {
            val pcm = AppSoundEngine.synthesizeClipPcm(clip, 1.0f)
            assertTrue("Clip ${clip.name} PCM must not be empty", pcm.size > 400)

            val wav = AppSoundEngine.encodeWavBytes(pcm)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            assertEquals('W'.code.toByte(), wav[8])
            assertEquals('A'.code.toByte(), wav[9])
            assertEquals('V'.code.toByte(), wav[10])
            assertEquals('E'.code.toByte(), wav[11])

            digest.reset()
            for (s in pcm) {
                digest.update((s.toInt() and 0xFF).toByte())
                digest.update(((s.toInt() shr 8) and 0xFF).toByte())
            }
            val hex = digest.digest().joinToString("") { "%02x".format(it) }
            assertTrue("Duplicate audio waveform detected for ${clip.name}", pcmHashes.add(hex))
        }
        assertEquals(50, pcmHashes.size)

        // Verify SoundPrefs pack switching & separate Kredit vs Hutang pitch factor
        val prefs = AppSoundPreferences().applyPack(SoundPackPreset.CASH_REGISTER)
        val kreditTone = prefs.resolvePlayback(SoundEvent.PAYMENT_SUCCESS, AppOperatingMode.KREDIT)
        val hutangTone = prefs.resolvePlayback(SoundEvent.PAYMENT_SUCCESS, AppOperatingMode.HUTANG_PIUTANG)
        assertNotNull(kreditTone)
        assertNotNull(hutangTone)
        assertEquals(1.0f, kreditTone!!.second, 0.001f)
        assertNotEquals(kreditTone.second, hutangTone!!.second, 0.001f)
    }

    @Test
    fun crystalGlassDefaults_sharpBackgroundNoBlur_galleryPaletteExtraction_and1mmAlignment() {
        val defaults = AppAppearancePreferences()
        assertEquals(GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS, defaults.glassMaterialStyle)
        assertTrue("Foreground cards must have frosted blur enabled", defaults.blurCardsEnabled)
        assertTrue("Bottom navigation bar must have frosted blur enabled", defaults.blurNavBarEnabled)
        assertFalse("Background wallpaper must NEVER be blurred", defaults.blurBackdropEnabled)
        assertFalse("Bottom dock visible by default until user hides it", defaults.hideBottomNavBar)
        assertEquals("", defaults.customBackgroundImagePath)
        assertEquals(6.dp, TOP_CONTENT_GAP_1MM_DP)

        // Gallery color extraction produces vivid distinct primary hues for different photo palettes
        val emeraldPixels = IntArray(256) { 0xFF1F8A5B.toInt() }
        val oceanPixels = IntArray(256) { 0xFF1A6FB8.toInt() }
        val darkSunsetPixels = IntArray(256) { 0xFF3A1812.toInt() }

        val emeraldTheme = StudioWallpaperManager.extractPaletteFromArgbPixels(emeraldPixels)
        val oceanTheme = StudioWallpaperManager.extractPaletteFromArgbPixels(oceanPixels)
        val darkTheme = StudioWallpaperManager.extractPaletteFromArgbPixels(darkSunsetPixels)

        assertTrue("Emerald hue should be in green band (120..175)", emeraldTheme.primaryHue in 120f..175f)
        assertTrue("Ocean hue should be in blue band (190..235)", oceanTheme.primaryHue in 190f..235f)
        assertTrue("Dark wallpaper must set isMostlyDark=true", darkTheme.isMostlyDark)
        assertFalse("Empty fallback array must not crash", StudioWallpaperManager.extractPaletteFromArgbPixels(IntArray(0)).isMostlyDark)
    }
}
