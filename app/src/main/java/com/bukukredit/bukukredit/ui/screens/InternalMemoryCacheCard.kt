package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.firebase.LocalFirstDeltaSyncEngine
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSevenLayerEngine
import com.bukukredit.bukukredit.data.sqlite.BukuKreditSqliteVault
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.BackupBundle
import com.bukukredit.bukukredit.service.InternalMemoryCacheEngine
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Additional feature card in Akun / Settings allowing users to download & save all UI,
 * animations, transitions, buttons, database records, and displayed images into app
 * internal memory + expanded RAM/disk turbo cache + 7-Layer Ultra-Fast Database Engine.
 */
@Composable
fun InternalMemoryCacheCard(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    soundPrefs: AppSoundPreferences,
    receiptPrefs: ReceiptDisplayPreferences,
    calculatorRates: CalculatorRatePreferences,
    onBuildBackupBundle: ((photoFolderHint: String) -> BackupBundle?)? = null,
    onApplyRestoredUi: (AppAppearancePreferences, AppSoundPreferences) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snap by InternalMemoryCacheEngine.snapshot.collectAsStateWithLifecycle()
    val sqliteSnap by BukuKreditSqliteVault.snapshot.collectAsStateWithLifecycle()
    val sevenSnap by BukuKreditSevenLayerEngine.snapshot.collectAsStateWithLifecycle()
    val deltaStats by LocalFirstDeltaSyncEngine.stats.collectAsStateWithLifecycle()

    var isDownloading by remember { mutableStateOf(false) }
    var isWarming by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var isSyncingSqlite by remember { mutableStateOf(false) }
    var isOptimizingSqlite by remember { mutableStateOf(false) }

    LaunchedEffect(context, data.activeWorkspaceId, data.customers.size, data.credits.size, data.payments.size) {
        withContext(Dispatchers.IO) {
            InternalMemoryCacheEngine.refreshSnapshot(context)
            BukuKreditSqliteVault.syncWorkspaceToSqlite(
                context = context,
                data = data,
                trigger = "SCREEN_OPEN",
                force = false
            )
        }
    }

    val totalSavedBytes = snap.internalPackBytes + snap.fastCacheBytes + sqliteSnap.totalStorageBytes
    val badgeLabel = if (sevenSnap.layer5Ready || sqliteSnap.isReady || snap.hasUiPackSaved) {
        "7 Lapis DB • ${InternalMemoryCacheEngine.formatBytes(totalSavedBytes)}"
    } else if (snap.turboCacheEnabled) {
        "Cache Turbo"
    } else {
        "Siap Unduh"
    }

    CollapsibleSettingsDropdownCard(
        title = "Database 7 Lapis & Cache Ultra-Cepat",
        subtitle = "Local-First Delta Sync + MMKV StateFlow + Disk/RAM + SQLite WAL + Hot-RAM O(1) + FTS4 64MB MMAP + Financial Cube",
        icon = Icons.Rounded.Speed,
        iconTint = MaterialTheme.colorScheme.primary,
        badgeText = badgeLabel,
        badgeContainerColor = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
        badgeContentColor = LedgerTokens.InflowGreen,
        headerTestTag = "settings_dropdown_internal_memory_cache"
    ) {
        // Live 7-Layer Architecture status info banner
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = LedgerTokens.InflowGreen,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arsitektur 7 Lapis Database Aktif (Kecepatan Mikrodetik ~${sevenSnap.layer5LookupMicros} µs)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "L1–L3 Cloud/Cache • L4 SQLite WAL (${sqliteSnap.totalRowsCount} baris) • L5 Hot-RAM (${sevenSnap.layer5IndexedIdentitiesCount} ID) • L6 FTS4+64MB MMAP (${sqliteSnap.ftsDocsCount} dok) • L7 Financial Cube (${sevenSnap.layer7RegionCubes.size} wilayah)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4 live metric tiles (2x2 grid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InternalCacheMetricTile(
                icon = Icons.Rounded.Bolt,
                title = "Lapis 5: Hot-RAM O(1)",
                value = "${sevenSnap.layer5IndexedIdentitiesCount} ID • ${sevenSnap.layer5LookupMicros} µs",
                accent = LedgerTokens.InflowGreen,
                modifier = Modifier.weight(1f)
            )
            InternalCacheMetricTile(
                icon = Icons.Rounded.Storage,
                title = "Lapis 4 & 6: SQLite+FTS4",
                value = "${sqliteSnap.totalRowsCount} baris • ${sqliteSnap.mmapSizeMb}MB MMAP",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InternalCacheMetricTile(
                icon = Icons.Rounded.Tune,
                title = "Lapis 7: Financial Cube",
                value = "${sevenSnap.layer7RegionCubes.size} wilayah • ${sevenSnap.layer7ComputeMicros} µs",
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
            InternalCacheMetricTile(
                icon = Icons.Rounded.Memory,
                title = "Lapis 2–3: Disk & RAM",
                value = "${InternalMemoryCacheEngine.formatBytes(snap.internalPackBytes + sqliteSnap.totalStorageBytes)} / ${snap.ramCachedImagesCount} RAM",
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }

        // Dedicated Layers 4, 5, 6 & 7 Ultra-Fast Database Engine Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = LedgerTokens.InflowGreen,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Mesin Database Lapis 4 s/d Lapis 7 (Ultra-Cepat)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "WAL + 64MB MMAP • ${sqliteSnap.lastSyncDurationMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTokens.InflowGreen
                    )
                }

                Text(
                    text = "• Lapis 1 (Local-First + Delta Sync): Boot cache ${deltaStats.localBootLatencyMs} ms • ${deltaStats.totalDeltaEventsApplied} delta • ${deltaStats.documentsSavedFromReparse} dok hemat re-parse • -${deltaStats.duplicateListenersEliminated} listener ganda • ${deltaStats.optimisticWritesCount} tulis instan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "• Lapis 4 (SQLite WAL Delta): ${sqliteSnap.customersCount} Pelanggan, ${sqliteSnap.creditsCount} Kredit, ${sqliteSnap.cashflowCount} Kas, ${sqliteSnap.productsCount} Katalog, ${sqliteSnap.regionsCount} Wilayah, ${sqliteSnap.remittancesCount} Setoran (${deltaStats.sqliteTablesSkippedByDelta} tabel di-skip)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "• Lapis 5 (Hot-RAM Hash & Trie): ${sevenSnap.layer5IndexedIdentitiesCount} identitas O(1) & ${sevenSnap.layer5PrefixTokensCount} token prefix (${sevenSnap.layer5LookupMicros} µs tanpa disk)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "• Lapis 6 (SQLite FTS4 + 64MB MMAP): ${sqliteSnap.ftsDocsCount} dokumen teks penuh terindeks (pencarian ~${sevenSnap.layer6SearchMicros} µs)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val cubeSummary = if (sevenSnap.layer7RegionCubes.isNotEmpty()) {
                    sevenSnap.layer7RegionCubes.take(4).joinToString(" • ") { c ->
                        "${c.shortLabel}: ${FormatUtils.formatShortRupiah(c.totalOutstandingRupiah)} (${c.activeContractsCount} aktif)"
                    }
                } else {
                    "Siap menghitung rekap wilayah otomatis"
                }
                Text(
                    text = "• Lapis 7 (Pre-Computed Financial Cube ~${sevenSnap.layer7ComputeMicros} µs): $cubeSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Status Integritas: ${sqliteSnap.integrityStatus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sqliteSnap.integrityOk) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.error
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (isSyncingSqlite) return@FilledTonalButton
                            scope.launch {
                                isSyncingSqlite = true
                                val updated = BukuKreditSqliteVault.syncWorkspaceToSqlite(
                                    context = context,
                                    data = data,
                                    trigger = "MANUAL_7_LAYER_SYNC",
                                    force = true
                                )
                                isSyncingSqlite = false
                                onMessage(
                                    "7 Lapis Database disinkronkan: ${updated.totalRowsCount} baris SQLite, ${updated.ftsDocsCount} indeks FTS4 & ${updated.financialCubeRegionsCount} Cube Wilayah (${updated.lastSyncDurationMs}ms)"
                                )
                            }
                        },
                        enabled = !isSyncingSqlite && !isOptimizingSqlite,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("sync_sqlite_layer4_button")
                    ) {
                        if (isSyncingSqlite) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sinkron 7 Lapis", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (isOptimizingSqlite) return@OutlinedButton
                            scope.launch {
                                isOptimizingSqlite = true
                                val checked = BukuKreditSqliteVault.runIntegrityCheckAndOptimize(context)
                                val bench = BukuKreditSevenLayerEngine.runSevenLayerBenchmark(context, data)
                                isOptimizingSqlite = false
                                onMessage(
                                    "Benchmark 7 Lapis: L5 RAM ${bench.layer5LookupMicros}µs • L6 FTS4 ${bench.layer6SearchMicros}µs • L7 Cube ${bench.layer7ComputeMicros}µs (${checked.integrityStatus})"
                                )
                            }
                        },
                        enabled = !isOptimizingSqlite && !isSyncingSqlite,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("optimize_sqlite_layer4_button")
                    ) {
                        if (isOptimizingSqlite) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Benchmark & Optimasi", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        // Switch 1: Auto-save to internal memory
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-Simpan ke Memori Internal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Otomatis simpan UI, animasi, transisi, tombol, database & gambar layar di memori internal perangkat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = snap.autoSaveInternalEnabled,
                onCheckedChange = { checked ->
                    InternalMemoryCacheEngine.setAutoSaveInternalEnabled(context, checked)
                    onMessage(
                        if (checked) "Auto-simpan memori internal diaktifkan"
                        else "Auto-simpan memori internal dimatikan"
                    )
                },
                modifier = Modifier.testTag("internal_memory_auto_save_switch")
            )
        }

        // Switch 2: Expanded Turbo Cache (RAM + Disk)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cache Turbo Ekstra (Anti Ngadat)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Simpan lebih banyak gambar, UI & data di cache RAM (${snap.ramCacheMaxKb / 1024} MB) + disk agar buka pertama secepat kilat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = snap.turboCacheEnabled,
                onCheckedChange = { checked ->
                    InternalMemoryCacheEngine.setTurboCacheEnabled(context, checked)
                    onMessage(
                        if (checked) "Cache Turbo ekstra diaktifkan — respon awal lebih cepat"
                        else "Cache Turbo ekstra dimatikan"
                    )
                },
                modifier = Modifier.testTag("internal_memory_turbo_cache_switch")
            )
        }

        // Primary CTA: Download & Save ALL to Internal Memory + Warm Cache
        Button(
            onClick = {
                if (isDownloading) return@Button
                scope.launch {
                    isDownloading = true
                    val bundle = withContext(Dispatchers.Default) {
                        onBuildBackupBundle?.invoke("Memori Internal")
                    }
                    val res = InternalMemoryCacheEngine.downloadAndSaveFullInternalPack(
                        context = context,
                        data = data,
                        appearance = appearancePrefs,
                        soundPrefs = soundPrefs,
                        receiptPrefs = receiptPrefs,
                        calculatorRates = calculatorRates,
                        backupBundle = bundle
                    )
                    isDownloading = false
                    res.onSuccess { saved ->
                        onMessage(
                            "Berhasil unduh & simpan ke memori internal: UI/Animasi/Tombol, ${saved.databaseRecordsCount} data & ${saved.imagesSavedCount} gambar (${InternalMemoryCacheEngine.formatBytes(saved.internalPackBytes)})"
                        )
                    }.onFailure { err ->
                        onMessage(err.localizedMessage ?: "Gagal menyimpan paket ke memori internal")
                    }
                }
            },
            enabled = !isDownloading && !isCleaning,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("download_save_internal_pack_button")
        ) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mengunduh & Menyimpan ke Memori Internal...")
            } else {
                Icon(
                    imageVector = Icons.Rounded.DownloadForOffline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Unduh & Simpan Semua ke Memori Internal",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Secondary Actions: Warm Cache + Restore UI + Clear Cache
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    if (isWarming) return@FilledTonalButton
                    scope.launch {
                        isWarming = true
                        val warmed = InternalMemoryCacheEngine.warmUpTurboCacheNow(
                            context = context,
                            data = data,
                            appearance = appearancePrefs,
                            soundPrefs = soundPrefs,
                            receiptPrefs = receiptPrefs,
                            calculatorRates = calculatorRates
                        )
                        isWarming = false
                        onMessage("Cache Turbo dihangatkan: $warmed gambar & konfigurasi UI siap instan di RAM")
                    }
                },
                enabled = !isWarming && !isDownloading,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("warm_turbo_cache_button")
            ) {
                if (isWarming) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hangatkan Cache", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        InternalMemoryCacheEngine.restoreUiFromInternalPack(context)
                            .onSuccess { (restoredAppearance, restoredSound) ->
                                onApplyRestoredUi(restoredAppearance, restoredSound)
                                onMessage("UI, animasi, transisi, tombol & suara dipulihkan dari memori internal")
                            }
                            .onFailure { err ->
                                onMessage(err.localizedMessage ?: "Paket UI belum tersimpan di memori internal")
                            }
                    }
                },
                enabled = snap.hasUiPackSaved && !isDownloading,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("restore_ui_from_internal_button")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Pulihkan UI", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        // Clear fast cache button + last saved timestamp footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val timeText = if (snap.lastSavedAtMillis > 0L) {
                    "Tersimpan: ${FormatUtils.formatDateTime(snap.lastSavedAtMillis)}"
                } else {
                    "Lokasi: Memori Internal Aplikasi (aman & privat)"
                }
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Cache RAM Gambar: ${snap.ramCacheUsedKb} KB / ${snap.ramCacheMaxKb / 1024} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = {
                    if (isCleaning) return@OutlinedButton
                    scope.launch {
                        isCleaning = true
                        val freed = InternalMemoryCacheEngine.clearFastCacheOnly(context)
                        isCleaning = false
                        onMessage(
                            "Cache sementara dibersihkan (${InternalMemoryCacheEngine.formatBytes(freed)}). Paket memori internal tetap aman."
                        )
                    }
                },
                enabled = !isCleaning && !isDownloading,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("clear_fast_cache_only_button")
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hapus Cache", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun InternalCacheMetricTile(
    icon: ImageVector,
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
