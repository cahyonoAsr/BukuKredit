package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.PerformanceAiSettings
import com.bukukredit.bukukredit.service.PerformanceAiSnapshot
import com.bukukredit.bukukredit.service.ThermalGuardLevel
import com.bukukredit.bukukredit.util.MasterSecurityManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityStabilityBatteryUnitTest {

    @Test
    fun pbkdf2V2Hashing_verifiesAndPreservesBackwardCompatibility() {
        val secret = "SandiBaruMaster#2026"
        val hashedV2 = MasterSecurityManager.hashSecretPbkdf2(secret)
        assertTrue("Expected pbkdf2_v2 prefix", hashedV2.startsWith("pbkdf2_v2$100000$"))
        assertTrue(MasterSecurityManager.verifySecret(secret, hashedV2))
        assertFalse(MasterSecurityManager.verifySecret("WrongPass123", hashedV2))

        // Legacy SHA-256 hash remains compatible
        val legacySha = StaffAuthConstants.sha256(secret)
        assertTrue(MasterSecurityManager.verifySecret(secret, legacySha))
        assertFalse(MasterSecurityManager.verifySecret("OtherPass", legacySha))

        // Hardcoded default Master password has been removed: unconfigured hash MUST reject login
        assertFalse(MasterSecurityManager.hasConfiguredMasterPassword(null, null))
        assertFalse(MasterSecurityManager.verifyMasterPassword(secret, null, null))
        assertTrue(MasterSecurityManager.hasConfiguredMasterPassword(hashedV2, null))
        assertTrue(MasterSecurityManager.verifyMasterPassword(secret, hashedV2, null))
    }

    @Test
    fun emergencyKeepScreenOnRelease_triggersOnlyInExtremeThermalOrCriticalBattery() {
        val normalSnap = PerformanceAiSnapshot(
            settings = PerformanceAiSettings(thermalBatteryGuardEnabled = true),
            batteryPercent = 40,
            isCharging = false,
            thermalLevel = ThermalGuardLevel.COOL
        )
        assertFalse(AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(normalSnap))

        val hotSnap = normalSnap.copy(thermalLevel = ThermalGuardLevel.HOT)
        assertFalse(AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(hotSnap))

        val criticalThermalSnap = normalSnap.copy(thermalLevel = ThermalGuardLevel.CRITICAL)
        assertTrue(AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(criticalThermalSnap))

        val criticalBatterySnap = normalSnap.copy(batteryPercent = 4, isCharging = false)
        assertTrue(AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(criticalBatterySnap))

        val criticalBatteryChargingSnap = normalSnap.copy(batteryPercent = 4, isCharging = true)
        assertFalse(AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(criticalBatteryChargingSnap))
    }
}
