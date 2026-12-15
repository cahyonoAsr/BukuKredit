package com.bukukredit.bukukredit

import android.app.Application
import android.content.ComponentCallbacks2
import com.bukukredit.bukukredit.data.firebase.LocalFirstDeltaSyncEngine
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSevenLayerEngine
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSqliteVault
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.GlobalCrashRecoveryManager
import com.bukukredit.bukukredit.service.OfflineAiConnectivity
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import java.util.concurrent.Executors

class BukuKreditApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Install Application-level Global Exception Handler + Crash-Loop Auto-Recovery immediately
        GlobalCrashRecoveryManager.install(this)
        // Initialize Tencent MMKV (memory-mapped native storage) before any UI/Preferences reads (<1ms)
        MmkvEngine.initialize(this)
        LocalFirstDeltaSyncEngine.initialize(this)
        OfflineAiConnectivity.init(this)
        // NOTE: Do NOT initialize Firebase or App Check here!
        // MainActivity.onCreate() must run configureAppCheck(this, intent) first
        // so the FIREBASE_APPCHECK_DEBUG_TOKEN launch intent extra is committed
        // before any Firebase SDK component (Auth, Firestore, AI Logic) initializes.
        // Defer non-critical notification channel & alarm setup off the Main Thread for instant cold start.
        val appCtx = applicationContext
        val initExecutor = Executors.newSingleThreadExecutor()
        try {
            initExecutor.execute {
                runCatching { CustomerMediaUtils.bindPersistentCacheDirs(appCtx) }
                runCatching { BukuKreditSqliteVault.initializeAsync(appCtx) }
                runCatching { ReminderNotificationHelper.ensureChannel(appCtx) }
                runCatching {
                    if (SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)) {
                        ReminderNotificationHelper.scheduleSuperUserBackgroundSync(appCtx, true)
                    }
                }
            }
        } finally {
            initExecutor.shutdown()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        runCatching {
            CustomerMediaUtils.trimRamImageCache(level)
            if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                BukuKreditSevenLayerEngine.trimVolatilePrefixBucketsOnLowMemory()
                AppIntelligenceGuardian.sampleMemoryAndPeakGuard(applicationContext, forceOptimize = true)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching {
            CustomerMediaUtils.clearRamImageCache()
            BukuKreditSevenLayerEngine.trimVolatilePrefixBucketsOnLowMemory()
            AppIntelligenceGuardian.sampleMemoryAndPeakGuard(applicationContext, forceOptimize = true)
        }
    }
}
