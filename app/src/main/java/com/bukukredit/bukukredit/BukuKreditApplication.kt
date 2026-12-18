package com.bukukredit.bukukredit

import android.app.Application
import com.bukukredit.bukukredit.data.firebase.LocalFirstDeltaSyncEngine
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.GlobalCrashRecoveryManager
import com.bukukredit.bukukredit.service.OfflineAiConnectivity
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.util.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import java.util.concurrent.Executors

class BukuKreditApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        GlobalCrashRecoveryManager.install(this)
        AppIntelligenceGuardian.init(this)
        // Auto-detect 2 GB / low-RAM devices immediately before any bitmaps or caches allocate
        AdaptivePerformanceAiEngine.initialize(this)
        // Initialize Tencent MMKV (memory-mapped native storage) before any UI/Preferences reads (<1ms)
        MmkvEngine.initialize(this)
        LocalFirstDeltaSyncEngine.initialize(this)
        OfflineAiConnectivity.init(this)
        val appCtx = applicationContext
        val initExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "bk-health-init").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }
        }
        try {
            initExecutor.execute {
                runCatching { CustomerMediaUtils.bindPersistentCacheDirs(appCtx) }
                runCatching { GlobalCrashRecoveryManager.autoSweepStaleCaches(appCtx, maxAgeHours = 24) }
                runCatching { CreditAgreementPdfGenerator.clearExpiredCachedPdfs(appCtx, maxAgeHours = 6) }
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
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching {
            CustomerMediaUtils.clearRamImageCache()
        }
    }
}
