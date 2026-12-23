package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppIconPack
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.data.preferences.ButtonIconBadgeStyle
import com.bukukredit.bukukredit.data.preferences.ButtonIconPack
import com.bukukredit.bukukredit.data.preferences.ColorHarmonyMode
import com.bukukredit.bukukredit.service.AppSoundEngine
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.SoundClip
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SoundPackPreset
import com.bukukredit.bukukredit.ui.theme.AppIconPackResolver
import com.bukukredit.bukukredit.ui.theme.AppNavTabKey
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.bukukredit.bukukredit.util.PasswordStrengthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnhancementsUnitTest {

    @Test
    fun masterSecurity_pbkdf2HashAndVerify_andLegacyFallback() {
        val hash1 = MasterSecurityManager.hashSecretPbkdf2("RahasiaKuat#2026")
        val hash2 = MasterSecurityManager.hashSecretPbkdf2("RahasiaKuat#2026")

        assertTrue(hash1.startsWith("pbkdf2_v2$") || hash1.startsWith("pbkdf2_v1$"))
        assertNotEquals("Salted hashes must be unique", hash1, hash2)
        assertTrue(MasterSecurityManager.verifySecret("RahasiaKuat#2026", hash1))
        assertTrue(MasterSecurityManager.verifySecret("RahasiaKuat#2026", hash2))
        assertFalse(MasterSecurityManager.verifySecret("SalahSandi", hash1))

        // Legacy SHA-256 fallback verification
        val legacy = StaffAuthConstants.sha256("LegacyPass123")
        assertTrue(MasterSecurityManager.verifySecret("LegacyPass123", legacy))
        assertFalse(MasterSecurityManager.verifySecret("WrongPass", legacy))

        // No embedded/hardcoded Master password: empty hashes must reject until created in login form
        assertFalse(MasterSecurityManager.hasConfiguredMasterPassword("", null))
        assertFalse(
            MasterSecurityManager.verifyMasterPassword(
                inputPassword = "AnyOldPassword123",
                localCustomHash = "",
                cloudCustomHash = null
            )
        )
        // Custom PBKDF2 hash created in login form grants access exclusively to matching secret
        assertTrue(MasterSecurityManager.hasConfiguredMasterPassword(hash1, null))
        assertTrue(
            MasterSecurityManager.verifyMasterPassword(
                inputPassword = "RahasiaKuat#2026",
                localCustomHash = hash1,
                cloudCustomHash = null
            )
        )
        assertFalse(
            MasterSecurityManager.verifyMasterPassword(
                inputPassword = "SalahSandi#2026",
                localCustomHash = hash1,
                cloudCustomHash = null
            )
        )
    }

    @Test
    fun masterSecurity_pinValidation_strength_lockout_andAuditLogCap() {
        assertTrue(MasterSecurityManager.isValidPinFormat("123456"))
        assertFalse(MasterSecurityManager.isValidPinFormat("12345"))
        assertFalse(MasterSecurityManager.isValidPinFormat("12345a"))

        val weak = MasterSecurityManager.evaluatePasswordStrength("abc")
        assertEquals(PasswordStrengthLevel.WEAK, weak.level)
        val strong = MasterSecurityManager.evaluatePasswordStrength("KreditAman#2026!")
        assertEquals(PasswordStrengthLevel.VERY_STRONG, strong.level)

        // Progressive brute-force lockout
        assertEquals(0L, MasterSecurityManager.computeLockoutDurationMillis(4))
        assertEquals(60_000L, MasterSecurityManager.computeLockoutDurationMillis(5))
        assertEquals(120_000L, MasterSecurityManager.computeLockoutDurationMillis(6))
        assertEquals(240_000L, MasterSecurityManager.computeLockoutDurationMillis(7))

        // Security score improves as protections are enabled
        val baseScore = MasterSecurityPreferences().securityScorePercent()
        val hardenedScore = MasterSecurityPreferences(
            customMasterPasswordHash = MasterSecurityManager.hashSecretPbkdf2("KreditAman#2026!"),
            pinEnabled = true,
            pinHash = MasterSecurityManager.hashSecretPbkdf2("654321"),
            requirePinForSensitiveActions = true,
            autoLockMinutes = 5,
            screenSecurityFlagEnabled = true
        ).securityScorePercent()
        assertEquals(100, hardenedScore)
        assertTrue(hardenedScore > baseScore)

        // Audit log caps cleanly at MAX_AUDIT_ENTRIES
        var logJson = "[]"
        for (i in 1..55) {
            logJson = MasterSecurityManager.appendAuditLog(logJson, "Aksi #$i", "Detail $i", i % 2 == 0, 1000L * i)
        }
        val parsed = MasterSecurityManager.parseAuditLog(logJson)
        assertEquals(MasterSecurityManager.MAX_AUDIT_ENTRIES, parsed.size)
        assertEquals("Aksi #55", parsed.first().action)
    }

    @Test
    fun soundEngine_packs_modeToneDifferentiation_andPcmSynthesis() {
        val defaults = AppSoundPreferences()
        val kreditResolved = defaults.resolvePlayback(SoundEvent.PAYMENT_SUCCESS, AppOperatingMode.KREDIT)
        val hutangResolved = defaults.resolvePlayback(SoundEvent.PAYMENT_SUCCESS, AppOperatingMode.HUTANG_PIUTANG)

        assertNotNull(kreditResolved)
        assertNotNull(hutangResolved)
        assertEquals(SoundClip.CASH_CHA_CHING, kreditResolved!!.first)
        assertEquals(1.0f, kreditResolved.second, 0.001f)
        assertEquals(0.88f, hutangResolved!!.second, 0.001f)

        // Turning off an event or master disables playback
        val mutedEvent = defaults.withEventEnabled(SoundEvent.PAYMENT_SUCCESS, false)
        assertNull(mutedEvent.resolvePlayback(SoundEvent.PAYMENT_SUCCESS, AppOperatingMode.KREDIT))
        assertNull(defaults.copy(enabled = false).resolvePlayback(SoundEvent.NAVIGATION, AppOperatingMode.KREDIT))

        // Sound packs update clips cleanly
        val cashPack = defaults.applyPack(SoundPackPreset.CASH_REGISTER)
        assertEquals(SoundClip.POS_PAYMENT_OK, cashPack.saveClip)
        assertEquals(SoundClip.COIN_DROP, cashPack.modeSwitchClip)
        val customClip = cashPack.withEventClip(SoundEvent.NAVIGATION, SoundClip.POP_BUBBLE)
        assertEquals(SoundPackPreset.CUSTOM, customClip.soundPack)
        assertEquals(SoundClip.POP_BUBBLE, customClip.navClip)

        // Every non-NONE SoundClip synthesizes non-empty valid 16-bit PCM audio
        SoundClip.entries.filter { it != SoundClip.NONE }.forEach { clip ->
            val pcm = AppSoundEngine.synthesizeClipPcm(clip, 1.0f)
            assertTrue("Clip ${clip.name} must produce PCM samples", pcm.isNotEmpty())
        }
        assertEquals(0, AppSoundEngine.synthesizeClipPcm(SoundClip.NONE, 1.0f).size)
    }

    @Test
    fun deepAppearance_blurPresets_colorHarmony_andSmoothnessScaling() {
        val base = AppAppearancePreferences()
        val liquid = base.applyBlurPreset(BlurStylePreset.LIQUID_AURORA)
        assertEquals(BlurStylePreset.LIQUID_AURORA, liquid.blurPreset)
        assertTrue(liquid.blurRadiusDp >= 30f)
        assertTrue(liquid.glassSurfaceAlpha <= 0.65f)
        assertTrue(liquid.glassBorderAlpha >= 0.30f)

        val off = liquid.applyBlurPreset(BlurStylePreset.OFF)
        assertEquals(0f, off.blurRadiusDp, 0.001f)

        val snappyDur = base.copy(smoothnessPreset = AnimationSmoothnessPreset.SNAPPY).scaledDurationMs(240)
        val silkDur = base.copy(smoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK).scaledDurationMs(240)
        assertTrue("Snappy profile should animate faster than Ultra Silk", snappyDur < silkDur)
        assertEquals(0, base.copy(animationPreset = AnimationPreset.NONE).scaledDurationMs(240))
        assertEquals(ColorHarmonyMode.AUTO, base.colorHarmony)
    }

    @Test
    fun iconPacks_andButtonIconPacks_resolveDistinctVectorsAcrossModes() {
        assertTrue("Expected at least 10 AppIconPacks", AppIconPack.entries.size >= 10)
        assertTrue("Expected at least 8 ButtonIconPacks", ButtonIconPack.entries.size >= 8)
        assertTrue("Expected at least 4 ButtonIconBadgeStyles", ButtonIconBadgeStyle.entries.size >= 4)

        val navDashboardIcons = mutableSetOf<String>()
        AppIconPack.entries.forEach { pack ->
            AppNavTabKey.entries.forEach { tab ->
                val selKredit = AppIconPackResolver.navIcon(pack, tab, selected = true, isHutangMode = false)
                val unselHutang = AppIconPackResolver.navIcon(pack, tab, selected = false, isHutangMode = true)
                assertNotNull(selKredit)
                assertNotNull(unselHutang)
                if (tab == AppNavTabKey.DASHBOARD) {
                    navDashboardIcons += selKredit.name
                }
            }
        }
        assertTrue("Icon packs should produce multiple distinct dashboard icons", navDashboardIcons.size >= 8)

        val buttonPayIcons = mutableSetOf<String>()
        ButtonIconPack.entries.forEach { btnPack ->
            ButtonActionIcon.entries.forEach { action ->
                val kreditIcon = AppIconPackResolver.buttonIcon(AppIconPack.MODERN_ROUNDED, btnPack, action, isHutangMode = false)
                val hutangIcon = AppIconPackResolver.buttonIcon(AppIconPack.FINTECH_PRO, btnPack, action, isHutangMode = true)
                assertNotNull(kreditIcon)
                assertNotNull(hutangIcon)
                if (action == ButtonActionIcon.PAY_INSTALLMENT) {
                    buttonPayIcons += kreditIcon.name
                }
            }
        }
        assertTrue("Button icon packs should provide distinct pay action icons", buttonPayIcons.size >= 6)

        assertEquals(
            ButtonIconPack.CASHIER_POS,
            AppIconPackResolver.effectiveButtonPack(AppIconPack.RETAIL_KASIR, ButtonIconPack.FOLLOW_APP)
        )
        assertEquals(
            ButtonIconPack.NEON_ACTION,
            AppIconPackResolver.effectiveButtonPack(AppIconPack.MODERN_ROUNDED, ButtonIconPack.NEON_ACTION)
        )
    }

    @Test
    fun soundEngine_wavEncodingAndNormalizedLoudness_validForAllClips() {
        SoundClip.entries.filter { it != SoundClip.NONE }.forEach { clip ->
            val pcm = AppSoundEngine.synthesizeClipPcm(clip, 1.0f)
            assertTrue("Clip $clip should synthesize non-empty PCM", pcm.size >= 1500)
            val maxPeak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Clip $clip peak ($maxPeak) should be normalized loud enough (>24000)", maxPeak > 24_000)

            val wav = AppSoundEngine.encodeWavBytes(pcm, 44_100)
            assertEquals("WAV length must equal 44-byte header + 2*samples", 44 + pcm.size * 2, wav.size)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
            assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        }
    }

    @Test
    fun screenCoverThemes_hasFiveUniqueAnimatedThemesPlusOnePureBlackClock() {
        val themes = com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme.entries
        assertEquals("Must provide 5 unique animated themes + 1 pure black digital clock", 6, themes.size)
        val animatedThemes = themes.filterNot { it.isPureBlackClock }
        val pureBlackClockThemes = themes.filter { it.isPureBlackClock }
        assertEquals(5, animatedThemes.size)
        assertEquals(1, pureBlackClockThemes.size)
        assertEquals(
            com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme.DIGITAL_CLOCK_BLACK,
            pureBlackClockThemes.first()
        )
        assertEquals("All 6 theme labels must be unique", 6, themes.map { it.labelId }.toSet().size)
        assertEquals("All 6 theme subtitles must be unique", 6, themes.map { it.subtitleId }.toSet().size)
        assertEquals("All 5 animated themes must have distinct accent colors", 5, animatedThemes.map { it.accentHex }.toSet().size)

        val raw = com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences(
            idleTimeoutSeconds = 99999,
            brightnessDimLevel = 0.99f
        ).sanitized()
        assertEquals(3600, raw.idleTimeoutSeconds)
        assertEquals(0.75f, raw.brightnessDimLevel, 0.0001f)
        assertEquals(
            "Manual Saja",
            com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences.formatTimeoutLabel(0)
        )
        assertEquals(
            "30 detik",
            com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences.formatTimeoutLabel(30)
        )
        assertEquals(
            "2 menit",
            com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences.formatTimeoutLabel(120)
        )
    }
}


