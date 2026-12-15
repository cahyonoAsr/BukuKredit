package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.SharedPreferences
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.cache.StartupSnapshotCache
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ThemePackageManager
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSevenLayerEngine
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSqliteVault
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicLong

data class InternalMemoryCacheSnapshot(
    val autoSaveInternalEnabled: Boolean = true,
    val turboCacheEnabled: Boolean = true,
    val hasUiPackSaved: Boolean = false,
    val hasDatabaseSnapshotSaved: Boolean = false,
    val savedDatabaseRecordsCount: Int = 0,
    val savedImagesCount: Int = 0,
    val cachedDiskImagesCount: Int = 0,
    val ramCachedImagesCount: Int = 0,
    val ramCacheUsedKb: Int = 0,
    val ramCacheMaxKb: Int = 0,
    val internalPackBytes: Long = 0L,
    val fastCacheBytes: Long = 0L,
    val lastSavedAtMillis: Long = 0L,
    val lastWarmedAtMillis: Long = 0L,
    val savedSummaryLabel: String = "Belum diunduh ke memori internal"
)

data class InternalPackSaveResult(
    val uiSaved: Boolean,
    val databaseRecordsCount: Int,
    val imagesSavedCount: Int,
    val warmedRamImagesCount: Int,
    val internalPackBytes: Long,
    val fastCacheBytes: Long
)

/**
 * Dedicated Internal Memory & Turbo Cache Engine:
 * - Persists complete UI, theme, animations, transitions, buttons, icons, sound, receipt & calculator
 *   configurations into internal storage (`filesDir/bukukredit_internal_pack/`) PLUS a synchronous
 *   cold-start mirror so Frame 0 renders with ZERO theme/animation flicker.
 * - Saves a full local database snapshot (profile, customers, products, credits, cashflow, regions,
 *   remittances, staff summary) into internal memory alongside Firestore's unlimited offline cache.
 * - Downloads and stores all images displayed across screens into internal memory AND warms them
 *   into an expanded RAM LruCache + persistent disk cache (`cacheDir/turbo_image_cache/`) so first
 *   launch, tab switches, and popups feel immediate and stutter-free.
 */
object InternalMemoryCacheEngine {

    private const val PREFS_NAME = "bukukredit_internal_cache_engine_v1"
    private const val KEY_AUTO_SAVE_INTERNAL = "auto_save_internal_enabled"
    private const val KEY_TURBO_CACHE = "turbo_cache_enabled"
    private const val KEY_SYNC_APPEARANCE_JSON = "sync_appearance_json"
    private const val KEY_SYNC_SOUND_JSON = "sync_sound_json"
    private const val KEY_SYNC_APP_MODE = "sync_app_mode"
    private const val KEY_LAST_SAVED_AT = "last_saved_at_millis"
    private const val KEY_LAST_WARMED_AT = "last_warmed_at_millis"
    private const val KEY_LAST_DB_RECORDS = "last_db_records_count"

    private const val INTERNAL_PACK_DIR = "bukukredit_internal_pack"
    private const val INTERNAL_IMAGES_DIR = "bukukredit_internal_pack/images"
    private const val FAST_CACHE_DIR = "turbo_fast_cache"
    private const val TURBO_IMAGE_CACHE_DIR = "turbo_image_cache"

    private const val FILE_UI_MOTION_BUNDLE = "ui_motion_bundle.json"
    private const val FILE_DATABASE_SNAPSHOT = "database_snapshot.json"
    private const val FILE_MANIFEST = "manifest.json"

    private val _snapshot = MutableStateFlow(InternalMemoryCacheSnapshot())
    val snapshot: StateFlow<InternalMemoryCacheSnapshot> = _snapshot.asStateFlow()

    private val lastAutoSyncAtMillis = AtomicLong(0L)
    private val lastUiMirrorHash = AtomicLong(0L)

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun internalPackDir(context: Context): File =
        File(context.applicationContext.filesDir, INTERNAL_PACK_DIR).apply { runCatching { mkdirs() } }

    private fun internalImagesDir(context: Context): File =
        File(context.applicationContext.filesDir, INTERNAL_IMAGES_DIR).apply { runCatching { mkdirs() } }

    private fun fastCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, FAST_CACHE_DIR).apply { runCatching { mkdirs() } }

    private fun turboImageCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, TURBO_IMAGE_CACHE_DIR).apply { runCatching { mkdirs() } }

    fun isAutoSaveInternalEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_SAVE_INTERNAL, true)

    fun isTurboCacheEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TURBO_CACHE, true)

    fun setAutoSaveInternalEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_SAVE_INTERNAL, enabled).apply()
        refreshSnapshot(context)
    }

    fun setTurboCacheEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_TURBO_CACHE, enabled).apply()
        CustomerMediaUtils.turboDiskImageCacheEnabled = enabled
        refreshSnapshot(context)
    }

    /**
     * Synchronous cold-start appearance lookup (<2ms) so Frame 0 renders the exact saved UI,
     * theme, animations, transitions, and button styles with zero MMKV/cold-start flash or recomposition lag.
     */
    fun readSyncAppearance(context: Context): AppAppearancePreferences {
        return runCatching {
            val raw = prefs(context).getString(KEY_SYNC_APPEARANCE_JSON, null)
            if (raw.isNullOrBlank()) {
                val packFile = File(internalPackDir(context), FILE_UI_MOTION_BUNDLE)
                if (packFile.isFile && packFile.length() > 0L) {
                    val root = JSONObject(packFile.readText())
                    ThemePackageManager.decodeAppearance(root.optJSONObject("appearance"))
                } else {
                    AppAppearancePreferences()
                }
            } else {
                ThemePackageManager.decodeAppearance(JSONObject(raw))
            }
        }.getOrDefault(AppAppearancePreferences())
    }

    fun readSyncSoundPrefs(context: Context): AppSoundPreferences {
        return runCatching {
            val raw = prefs(context).getString(KEY_SYNC_SOUND_JSON, null)
            if (raw.isNullOrBlank()) {
                AppSoundPreferences()
            } else {
                ThemePackageManager.decodeSound(JSONObject(raw))
            }
        }.getOrDefault(AppSoundPreferences())
    }

    fun readSyncAppMode(context: Context): AppOperatingMode {
        return runCatching {
            val raw = prefs(context).getString(KEY_SYNC_APP_MODE, null)
            if (raw.isNullOrBlank()) AppOperatingMode.KREDIT else AppOperatingMode.valueOf(raw)
        }.getOrDefault(AppOperatingMode.KREDIT)
    }

    /**
     * Keeps the cold-start UI, animation, transition, button & sound mirror updated in both
     * synchronous preferences and internal/fast cache JSON files.
     */
    suspend fun saveUiMotionMirror(
        context: Context,
        appearance: AppAppearancePreferences,
        soundPrefs: AppSoundPreferences,
        appMode: AppOperatingMode,
        receiptPrefs: ReceiptDisplayPreferences? = null,
        calculatorRates: CalculatorRatePreferences? = null,
        forceWriteFiles: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val appearanceJson = ThemePackageManager.encodeAppearance(appearance)
        val soundJson = ThemePackageManager.encodeSound(soundPrefs)
        val signature = (appearanceJson.toString().hashCode().toLong() shl 32) xor
            (soundJson.toString().hashCode().toLong() and 0xFFFFFFFFL) xor
            appMode.ordinal.toLong()

        if (!forceWriteFiles && lastUiMirrorHash.get() == signature) return@withContext
        lastUiMirrorHash.set(signature)

        val p = prefs(context)
        p.edit()
            .putString(KEY_SYNC_APPEARANCE_JSON, appearanceJson.toString())
            .putString(KEY_SYNC_SOUND_JSON, soundJson.toString())
            .putString(KEY_SYNC_APP_MODE, appMode.name)
            .apply()

        val bundleJson = buildUiMotionBundleJson(
            appearanceJson = appearanceJson,
            soundJson = soundJson,
            appMode = appMode,
            receiptPrefs = receiptPrefs,
            calculatorRates = calculatorRates
        ).toString()

        if (isAutoSaveInternalEnabled(context) || forceWriteFiles) {
            runCatching {
                File(internalPackDir(context), FILE_UI_MOTION_BUNDLE).writeText(bundleJson)
            }
        }
        if (isTurboCacheEnabled(context) || forceWriteFiles) {
            runCatching {
                File(fastCacheDir(context), FILE_UI_MOTION_BUNDLE).writeText(bundleJson)
            }
        }
        refreshSnapshot(context)
    }

    /**
     * Runs immediately in MainActivity.onCreate on Dispatchers.IO to warm RAM image cache,
     * verify internal/disk cache directories, and preload assets before user interaction begins.
     */
    suspend fun prewarmColdStartAsync(context: Context) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val turboOn = isTurboCacheEnabled(app)
        CustomerMediaUtils.turboDiskImageCacheEnabled = turboOn
        CustomerMediaUtils.bindPersistentCacheDirs(app)
        BukuKreditSqliteVault.initializeAsync(app)
        if (turboOn) {
            CustomerMediaUtils.preloadCachedImageFilesToRam(app, maxFiles = 28)
            prefs(app).edit().putLong(KEY_LAST_WARMED_AT, System.currentTimeMillis()).apply()
        }
        refreshSnapshot(app)
    }

    /**
     * Automatically keeps displayed screen images & workspace data hot in RAM/disk cache
     * (and updates the internal memory pack in the background when auto-save is active).
     */
    suspend fun autoSyncWorkspaceIfEnabled(
        context: Context,
        userId: String,
        data: LedgerWorkspaceData,
        appearance: AppAppearancePreferences,
        soundPrefs: AppSoundPreferences,
        receiptPrefs: ReceiptDisplayPreferences,
        calculatorRates: CalculatorRatePreferences
    ) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val turboOn = isTurboCacheEnabled(app)
        val autoInternal = isAutoSaveInternalEnabled(app)
        if (!turboOn && !autoInternal) return@withContext

        val now = System.currentTimeMillis()
        val prev = lastAutoSyncAtMillis.get()
        // Debounce heavy background disk syncs to at most once every 25 seconds
        if (now - prev < 25_000L) return@withContext
        lastAutoSyncAtMillis.set(now)

        CustomerMediaUtils.turboDiskImageCacheEnabled = turboOn
        val screenImages = collectAllDisplayedImages(data)
        CustomerMediaUtils.prewarmBase64Images(
            context = app,
            base64List = screenImages,
            saveToInternalPack = autoInternal,
            maxRamWarmCount = if (turboOn) 48 else 16
        )

        if (autoInternal) {
            val dbJson = buildWorkspaceDatabaseJson(data)
            val totalRecords = countDatabaseRecords(data)
            runCatching {
                File(internalPackDir(app), FILE_DATABASE_SNAPSHOT).writeText(dbJson)
                if (turboOn) {
                    File(fastCacheDir(app), FILE_DATABASE_SNAPSHOT).writeText(dbJson)
                }
            }
            runCatching {
                BukuKreditSqliteVault.syncWorkspaceToSqlite(
                    context = app,
                    data = data,
                    trigger = "AUTO_MIRROR",
                    force = false
                )
            }
            saveUiMotionMirror(
                context = app,
                appearance = appearance,
                soundPrefs = soundPrefs,
                appMode = data.appMode,
                receiptPrefs = receiptPrefs,
                calculatorRates = calculatorRates,
                forceWriteFiles = true
            )
            StartupSnapshotCache.saveDashboardSnapshot(app, userId, data)
            prefs(app).edit()
                .putLong(KEY_LAST_SAVED_AT, now)
                .putLong(KEY_LAST_WARMED_AT, now)
                .putInt(KEY_LAST_DB_RECORDS, totalRecords)
                .apply()
            writeManifest(app, totalRecords, screenImages.size, now)
        } else if (turboOn) {
            runCatching {
                BukuKreditSqliteVault.syncWorkspaceToSqlite(
                    context = app,
                    data = data,
                    trigger = "TURBO_MIRROR",
                    force = false
                )
            }
            prefs(app).edit().putLong(KEY_LAST_WARMED_AT, now).apply()
        }
        refreshSnapshot(app)
    }

    /**
     * Explicit user action: Downloads & saves ALL UI configs, animations, transitions, buttons,
     * database records, and displayed screen images into app internal memory AND warms the turbo cache.
     */
    suspend fun downloadAndSaveFullInternalPack(
        context: Context,
        data: LedgerWorkspaceData,
        appearance: AppAppearancePreferences,
        soundPrefs: AppSoundPreferences,
        receiptPrefs: ReceiptDisplayPreferences,
        calculatorRates: CalculatorRatePreferences,
        backupBundle: BackupBundle? = null
    ): Result<InternalPackSaveResult> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext
            val now = System.currentTimeMillis()
            CustomerMediaUtils.bindPersistentCacheDirs(app)
            CustomerMediaUtils.turboDiskImageCacheEnabled = true

            // 1. Save complete UI, animations, transitions, buttons, icons, sound, receipt & calculator config
            saveUiMotionMirror(
                context = app,
                appearance = appearance,
                soundPrefs = soundPrefs,
                appMode = data.appMode,
                receiptPrefs = receiptPrefs,
                calculatorRates = calculatorRates,
                forceWriteFiles = true
            )

            // 2. Save complete database snapshot into internal memory + fast cache + Layer-4 SQLite Vault (WAL)
            val dbJson = backupBundle?.jsonContent?.takeIf { it.isNotBlank() }
                ?: buildWorkspaceDatabaseJson(data)
            val dbRecordsCount = countDatabaseRecords(data)
            File(internalPackDir(app), FILE_DATABASE_SNAPSHOT).writeText(dbJson)
            File(fastCacheDir(app), FILE_DATABASE_SNAPSHOT).writeText(dbJson)
            runCatching {
                BukuKreditSqliteVault.syncWorkspaceToSqlite(
                    context = app,
                    data = data,
                    trigger = "FULL_INTERNAL_PACK",
                    force = true
                )
            }

            // Refresh cold-start dashboard summary cache
            StartupSnapshotCache.saveDashboardSnapshot(app, data.currentUserId, data)

            // 3. Extract & save ALL displayed images to internal memory + disk cache + warm RAM LruCache
            val screenImages = collectAllDisplayedImages(data)
            val imgReport = CustomerMediaUtils.prewarmBase64Images(
                context = app,
                base64List = screenImages,
                saveToInternalPack = true,
                maxRamWarmCount = 60
            )

            // Also ensure sound engine WAV cache is warmed
            AppSoundEngine.init(app)

            // 4. Write manifest & update prefs
            writeManifest(app, dbRecordsCount, imgReport.savedToInternalCount, now)
            prefs(app).edit()
                .putLong(KEY_LAST_SAVED_AT, now)
                .putLong(KEY_LAST_WARMED_AT, now)
                .putInt(KEY_LAST_DB_RECORDS, dbRecordsCount)
                .apply()

            val updated = refreshSnapshot(app)
            InternalPackSaveResult(
                uiSaved = true,
                databaseRecordsCount = dbRecordsCount,
                imagesSavedCount = imgReport.savedToInternalCount,
                warmedRamImagesCount = imgReport.warmedInRamCount,
                internalPackBytes = updated.internalPackBytes,
                fastCacheBytes = updated.fastCacheBytes
            )
        }
    }

    /**
     * Explicit user action: Aggressively warms RAM + fast disk cache for all active screen images
     * and UI settings so opening tabs, scrolling lists, and launching popups have near-zero latency.
     */
    suspend fun warmUpTurboCacheNow(
        context: Context,
        data: LedgerWorkspaceData,
        appearance: AppAppearancePreferences,
        soundPrefs: AppSoundPreferences,
        receiptPrefs: ReceiptDisplayPreferences,
        calculatorRates: CalculatorRatePreferences
    ): Int = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        CustomerMediaUtils.bindPersistentCacheDirs(app)
        CustomerMediaUtils.turboDiskImageCacheEnabled = true
        saveUiMotionMirror(
            context = app,
            appearance = appearance,
            soundPrefs = soundPrefs,
            appMode = data.appMode,
            receiptPrefs = receiptPrefs,
            calculatorRates = calculatorRates,
            forceWriteFiles = false
        )
        val screenImages = collectAllDisplayedImages(data)
        val report = CustomerMediaUtils.prewarmBase64Images(
            context = app,
            base64List = screenImages,
            saveToInternalPack = false,
            maxRamWarmCount = 60
        )
        runCatching {
            BukuKreditSevenLayerEngine.rebuildLayers5And7InMemory(data)
        }
        AppSoundEngine.init(app)
        prefs(app).edit().putLong(KEY_LAST_WARMED_AT, System.currentTimeMillis()).apply()
        refreshSnapshot(app)
        report.warmedInRamCount
    }

    /**
     * Restores saved UI, theme, animations, transitions, buttons & sound from internal memory pack.
     */
    suspend fun restoreUiFromInternalPack(
        context: Context
    ): Result<Pair<AppAppearancePreferences, AppSoundPreferences>> = withContext(Dispatchers.IO) {
        runCatching {
            val packFile = File(internalPackDir(context), FILE_UI_MOTION_BUNDLE)
            require(packFile.isFile && packFile.length() > 0L) {
                "Paket UI & animasi belum pernah disimpan di memori internal."
            }
            val root = JSONObject(packFile.readText())
            val appearance = ThemePackageManager.decodeAppearance(root.optJSONObject("appearance"))
            val sound = ThemePackageManager.decodeSound(root.optJSONObject("sound"))
            appearance to sound
        }
    }

    /**
     * Clears volatile fast disk & RAM cache while keeping the internal memory pack intact.
     */
    suspend fun clearFastCacheOnly(context: Context): Long = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val before = measureDirBytes(fastCacheDir(app)) + measureDirBytes(turboImageCacheDir(app))
        deleteDirContents(fastCacheDir(app))
        deleteDirContents(turboImageCacheDir(app))
        CustomerMediaUtils.clearRamImageCache()
        refreshSnapshot(app)
        before
    }

    /**
     * Clears internal pack files if user explicitly wants to reclaim internal storage.
     */
    suspend fun clearInternalPack(context: Context): Long = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val before = measureDirBytes(internalPackDir(app)) +
            BukuKreditSqliteVault.snapshot.value.totalStorageBytes
        deleteDirContents(internalPackDir(app))
        runCatching { BukuKreditSqliteVault.clearAllVaultTables(app) }
        prefs(app).edit()
            .remove(KEY_LAST_SAVED_AT)
            .remove(KEY_LAST_DB_RECORDS)
            .apply()
        refreshSnapshot(app)
        before
    }

    fun refreshSnapshot(context: Context): InternalMemoryCacheSnapshot {
        val app = context.applicationContext
        val p = prefs(app)
        val packDir = internalPackDir(app)
        val imgDir = internalImagesDir(app)
        val fastDir = fastCacheDir(app)
        val diskImgDir = turboImageCacheDir(app)

        val hasUi = File(packDir, FILE_UI_MOTION_BUNDLE).let { it.isFile && it.length() > 0L }
        val hasDb = File(packDir, FILE_DATABASE_SNAPSHOT).let { it.isFile && it.length() > 0L }
        val savedImgCount = imgDir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
        val cachedImgCount = diskImgDir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
        val internalBytes = measureDirBytes(packDir)
        val fastBytes = measureDirBytes(fastDir) + measureDirBytes(diskImgDir)
        val lastSaved = p.getLong(KEY_LAST_SAVED_AT, 0L)
        val lastWarmed = p.getLong(KEY_LAST_WARMED_AT, 0L)
        val dbCount = p.getInt(KEY_LAST_DB_RECORDS, 0)

        val summary = when {
            hasUi && hasDb -> "UI, Animasi, $dbCount data & $savedImgCount gambar tersimpan"
            hasUi -> "UI, Animasi & Tombol tersimpan"
            else -> "Belum diunduh ke memori internal"
        }

        val snap = InternalMemoryCacheSnapshot(
            autoSaveInternalEnabled = p.getBoolean(KEY_AUTO_SAVE_INTERNAL, true),
            turboCacheEnabled = p.getBoolean(KEY_TURBO_CACHE, true),
            hasUiPackSaved = hasUi,
            hasDatabaseSnapshotSaved = hasDb,
            savedDatabaseRecordsCount = dbCount,
            savedImagesCount = savedImgCount,
            cachedDiskImagesCount = cachedImgCount,
            ramCachedImagesCount = CustomerMediaUtils.ramCacheItemCount(),
            ramCacheUsedKb = CustomerMediaUtils.ramCacheUsedKb(),
            ramCacheMaxKb = CustomerMediaUtils.ramCacheMaxKb(),
            internalPackBytes = internalBytes,
            fastCacheBytes = fastBytes,
            lastSavedAtMillis = lastSaved,
            lastWarmedAtMillis = lastWarmed,
            savedSummaryLabel = summary
        )
        _snapshot.value = snap
        return snap
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L -> String.format("%.2f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format("%.1f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }

    private fun collectAllDisplayedImages(data: LedgerWorkspaceData): List<String> {
        val list = ArrayList<String>(64)
        data.profile?.storeLogoBase64?.takeIf { it.isNotBlank() }?.let(list::add)
        data.personalProfile?.storeLogoBase64?.takeIf { it.isNotBlank() }?.let(list::add)
        data.superUserBillingConfig?.qrisPhotoBase64?.takeIf { it.isNotBlank() }?.let(list::add)
        data.products.forEach { prod ->
            if (prod.photoBase64.isNotBlank()) list.add(prod.photoBase64)
        }
        data.customers.forEach { c ->
            if (c.facePhotoBase64.isNotBlank()) list.add(c.facePhotoBase64)
            if (c.ktpPhotoBase64.isNotBlank()) list.add(c.ktpPhotoBase64)
            if (c.signatureBase64.isNotBlank()) list.add(c.signatureBase64)
        }
        data.allStaffAccounts.forEach { staff ->
            if (staff.facePhotoBase64.isNotBlank()) list.add(staff.facePhotoBase64)
        }
        data.pendingSuperUserRenewals.take(15).forEach { r ->
            if (r.proofPhotoBase64.isNotBlank()) list.add(r.proofPhotoBase64)
        }
        data.ownSuperUserRenewals.take(10).forEach { r ->
            if (r.proofPhotoBase64.isNotBlank()) list.add(r.proofPhotoBase64)
        }
        data.superUserChats.takeLast(20).forEach { msg ->
            if (msg.videoThumbBase64.isNotBlank()) list.add(msg.videoThumbBase64)
            if (msg.mediaBase64.isNotBlank() && msg.mediaType == "PHOTO") list.add(msg.mediaBase64)
        }
        return list
    }

    private fun countDatabaseRecords(data: LedgerWorkspaceData): Int {
        return data.customers.size +
            data.products.size +
            data.credits.size +
            data.payments.size +
            data.dailyRemittances.size +
            data.availableRegions.size
    }

    private fun buildUiMotionBundleJson(
        appearanceJson: JSONObject,
        soundJson: JSONObject,
        appMode: AppOperatingMode,
        receiptPrefs: ReceiptDisplayPreferences?,
        calculatorRates: CalculatorRatePreferences?
    ): JSONObject = JSONObject().apply {
        put("schemaVersion", 1)
        put("appVersion", BuildConfig.VERSION_NAME)
        put("appBuild", BuildConfig.VERSION_CODE)
        put("savedAtMillis", System.currentTimeMillis())
        put("appMode", appMode.name)
        put("appearance", appearanceJson)
        put("sound", soundJson)
        if (receiptPrefs != null) {
            put(
                "receiptDisplay",
                JSONObject().apply {
                    put("showLogo", receiptPrefs.showLogo)
                    put("showStoreContact", receiptPrefs.showStoreContact)
                    put("showReceiptNumber", receiptPrefs.showReceiptNumber)
                    put("showCustomerName", receiptPrefs.showCustomerName)
                    put("showBillingDetail", receiptPrefs.showBillingDetail)
                    put("showRemainingBalance", receiptPrefs.showRemainingBalance)
                    put("showDueDate", receiptPrefs.showDueDate)
                    put("showOfficerName", receiptPrefs.showOfficerName)
                    put("showNotes", receiptPrefs.showNotes)
                    put("showFooterNote", receiptPrefs.showFooterNote)
                    put("fontSizeSp", receiptPrefs.fontSizeSp.toDouble())
                    put("fontStyle", receiptPrefs.fontStyle.name)
                    put("paperTheme", receiptPrefs.paperTheme.name)
                    put("dividerStyle", receiptPrefs.dividerStyle.name)
                }
            )
        }
        if (calculatorRates != null) {
            put(
                "calculatorRates",
                JSONObject().apply {
                    put("dailyPercentPerDay", calculatorRates.dailyPercentPerDay)
                    put("weeklyPercentPer7Days", calculatorRates.weeklyPercentPer7Days)
                    put("monthlyPercentPer30Days", calculatorRates.monthlyPercentPer30Days)
                    put("selectedFrequency", calculatorRates.selectedFrequency.name)
                    put("marginBasis", calculatorRates.marginBasis.name)
                    put("roundToThousand", calculatorRates.roundToThousand)
                }
            )
        }
    }

    private fun buildWorkspaceDatabaseJson(data: LedgerWorkspaceData): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("savedAtMillis", System.currentTimeMillis())
        root.put("appVersion", BuildConfig.VERSION_NAME)
        root.put("appMode", data.appMode.name)
        root.put("workspaceId", data.activeWorkspaceId)
        root.put("role", data.currentRole.name)
        root.put(
            "summary",
            JSONObject().apply {
                put("storeName", data.profile?.storeName.orEmpty())
                put("totalOutstandingReceivables", data.totalOutstandingReceivables)
                put("activeCreditsCount", data.activeCreditsCount)
                put("paidOffCreditsCount", data.paidOffCreditsCount)
                put("todayInflow", data.todayInflow)
                put("todayOutflow", data.todayOutflow)
                put("monthInflow", data.monthInflow)
                put("monthOutflow", data.monthOutflow)
                put("overdueCount", data.overdueCount)
                put("dueTodayCount", data.dueTodayCount)
            }
        )
        root.put(
            "customers",
            JSONArray().apply {
                data.customers.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("ktpNumber", c.ktpNumber)
                            put("phone", c.phone)
                            put("address", c.address)
                            put("regionCode", c.regionCode)
                            put("hasFacePhoto", c.facePhotoBase64.isNotBlank())
                            put("hasKtpPhoto", c.ktpPhotoBase64.isNotBlank())
                            put("hasSignature", c.signatureBase64.isNotBlank())
                        }
                    )
                }
            }
        )
        root.put(
            "products",
            JSONArray().apply {
                data.products.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("category", p.category)
                            put("cashPrice", p.cashPrice)
                            put("defaultCreditPrice", p.defaultCreditPrice)
                            put("stock", p.stock)
                            put("hasPhoto", p.photoBase64.isNotBlank())
                        }
                    )
                }
            }
        )
        root.put(
            "credits",
            JSONArray().apply {
                data.credits.forEach { cr ->
                    put(
                        JSONObject().apply {
                            put("id", cr.id)
                            put("customerId", cr.customerId)
                            put("customerName", cr.customerName)
                            put("productName", cr.productName)
                            put("totalPrice", cr.totalPrice)
                            put("downPayment", cr.downPayment)
                            put("remainingBalance", cr.remainingBalance)
                            put("installmentAmount", cr.installmentAmount)
                            put("paidInstallments", cr.paidInstallments)
                            put("totalInstallments", cr.totalInstallments)
                            put("status", cr.status)
                            put("nextDueDateMillis", cr.nextDueDateMillis)
                            put("regionCode", cr.regionCode)
                        }
                    )
                }
            }
        )
        root.put(
            "payments",
            JSONArray().apply {
                data.payments.forEach { pay ->
                    put(
                        JSONObject().apply {
                            put("id", pay.id)
                            put("creditId", pay.creditId)
                            put("customerName", pay.customerName)
                            put("direction", pay.direction)
                            put("entryType", pay.entryType)
                            put("amount", pay.amount)
                            put("paymentMethod", pay.paymentMethod)
                            put("paidAtMillis", pay.paidAtMillis)
                        }
                    )
                }
            }
        )
        root.put(
            "regions",
            JSONArray().apply {
                data.availableRegions.forEach { reg ->
                    put(
                        JSONObject().apply {
                            put("code", reg.code)
                            put("name", reg.name)
                        }
                    )
                }
            }
        )
        return root.toString()
    }

    private fun writeManifest(context: Context, dbRecordsCount: Int, imagesCount: Int, savedAtMillis: Long) {
        val sqliteSnap = BukuKreditSqliteVault.snapshot.value
        val sevenSnap = BukuKreditSevenLayerEngine.snapshot.value
        val manifest = JSONObject().apply {
            put("appVersion", BuildConfig.VERSION_NAME)
            put("appBuild", BuildConfig.VERSION_CODE)
            put("savedAtMillis", savedAtMillis)
            put("databaseRecordsCount", dbRecordsCount)
            put("savedImagesCount", imagesCount)
            put("includesUiAndMotion", true)
            put("includesButtonsAndTransitions", true)
            put("firestoreOfflineCacheUnlimited", true)
            put("sqliteLayer4WalEnabled", sqliteSnap.walEnabled)
            put("sqliteLayer4TotalRows", sqliteSnap.totalRowsCount)
            put("sqliteLayer4StorageBytes", sqliteSnap.totalStorageBytes)
            put("layer5HotRamIdentitiesCount", sevenSnap.layer5IndexedIdentitiesCount)
            put("layer6Fts4IndexedDocsCount", sqliteSnap.ftsDocsCount)
            put("layer6MmapSizeMb", sqliteSnap.mmapSizeMb)
            put("layer7FinancialCubeRegionsCount", sqliteSnap.financialCubeRegionsCount)
        }
        runCatching {
            File(internalPackDir(context), FILE_MANIFEST).writeText(manifest.toString(2))
        }
    }

    private fun measureDirBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length().coerceAtLeast(0L)
        var total = 0L
        file.listFiles()?.forEach { child -> total += measureDirBytes(child) }
        return total
    }

    private fun deleteDirContents(dir: File) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            runCatching {
                if (child.isDirectory) child.deleteRecursively() else child.delete()
            }
        }
    }
}
