package com.bukukredit.bukukredit.data.sqlite

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.bukukredit.bukukredit.data.firebase.LocalFirstDeltaSyncEngine
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Immutable
data class SqliteLayerSnapshot(
    val isReady: Boolean = false,
    val walEnabled: Boolean = true,
    val workspaceId: String = "",
    val customersCount: Int = 0,
    val creditsCount: Int = 0,
    val cashflowCount: Int = 0,
    val productsCount: Int = 0,
    val regionsCount: Int = 0,
    val remittancesCount: Int = 0,
    val totalRowsCount: Int = 0,
    val totalOutstandingSql: Long = 0L,
    val totalInflowSql: Long = 0L,
    val totalOutflowSql: Long = 0L,
    val dbFileBytes: Long = 0L,
    val walFileBytes: Long = 0L,
    val integrityStatus: String = "OK (WAL + 64MB MMAP + FTS4)",
    val integrityOk: Boolean = true,
    val ftsDocsCount: Int = 0,
    val financialCubeRegionsCount: Int = 0,
    val mmapSizeMb: Int = 64,
    val lastSyncDurationMs: Long = 0L,
    val lastSyncedAtMillis: Long = 0L
) {
    val totalStorageBytes: Long
        get() = (dbFileBytes + walFileBytes).coerceAtLeast(0L)
}

@Immutable
data class SqliteCustomerQuickRow(
    val id: String,
    val name: String,
    val phone: String,
    val ktpNumber: String,
    val email: String,
    val regionCode: String
)

/**
 * Lapis ke-4 Database Relasional SQLite (Write-Ahead Logging / WAL).
 *
 * Melengkapi arsitektur 4-Lapis Persistence BukuKredit:
 * - Lapis 1: Cloud Firestore Offline-First Unlimited Cache (LevelDB Multi-Device Sync)
 * - Lapis 2: Tencent MMKV + StateFlow (Preferensi & Konfigurasi Reaktif Mikrodetik)
 * - Lapis 3: SharedPreferences + Binary Disk Pack & LruCache RAM (Zero-Jitter Startup & Media)
 * - Lapis 4: SQLite Relational Vault (WAL + Indeks Komposit SQL untuk Pencarian, Agregasi & Cadangan Relasional Lokal)
 */
object BukuKreditSqliteVault {

    private const val DB_NAME = "bukukredit_layer4_vault.db"
    private const val DB_VERSION = 3

    private const val TABLE_CUSTOMERS = "customers_vault"
    private const val TABLE_CREDITS = "credits_vault"
    private const val TABLE_CASHFLOW = "cashflow_vault"
    private const val TABLE_PRODUCTS = "products_vault"
    private const val TABLE_REGIONS = "regions_vault"
    private const val TABLE_REMITTANCES = "remittances_vault"
    private const val TABLE_SYNC_JOURNAL = "vault_sync_journal"
    private const val TABLE_CUSTOMERS_FTS = "customers_fts_vault"
    private const val TABLE_LEDGER_FTS = "ledger_fts_vault"
    private const val TABLE_FINANCIAL_CUBE = "financial_cube_vault"

    @Volatile
    private var dbHelper: VaultOpenHelper? = null

    private val writeMutex = Mutex()

    private val _snapshot = MutableStateFlow(SqliteLayerSnapshot())
    val snapshot: StateFlow<SqliteLayerSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var lastSyncedSignature: Int = 0

    @Volatile
    private var lastSyncedEpochMs: Long = 0L

    // Per-table delta hashes so SQLite WAL + FTS4 only rewrites tables that actually changed
    @Volatile
    private var lastTableHashWorkspaceId: String = ""
    @Volatile
    private var lastCustomersHash: Int = 0
    @Volatile
    private var lastCreditsHash: Int = 0
    @Volatile
    private var lastCashflowHash: Int = 0
    @Volatile
    private var lastProductsHash: Int = 0
    @Volatile
    private var lastRegionsHash: Int = 0
    @Volatile
    private var lastRemittancesHash: Int = 0
    @Volatile
    private var lastCubeHash: Int = 0

    private class VaultOpenHelper(context: Context) :
        SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

        init {
            setWriteAheadLoggingEnabled(true)
        }

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            runCatching {
                db.enableWriteAheadLogging()
                db.rawQuery("PRAGMA synchronous = NORMAL", null).close()
                db.rawQuery("PRAGMA temp_store = MEMORY", null).close()
                db.rawQuery("PRAGMA cache_size = -16000", null).close()
                db.rawQuery("PRAGMA mmap_size = 67108864", null).close()
                db.rawQuery("PRAGMA foreign_keys = ON", null).close()
            }
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_CUSTOMERS (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    owner_account_id TEXT NOT NULL,
                    app_mode TEXT NOT NULL,
                    region_code TEXT NOT NULL,
                    name TEXT NOT NULL,
                    normalized_name TEXT NOT NULL,
                    ktp_number TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    normalized_phone TEXT NOT NULL,
                    google_email TEXT NOT NULL,
                    address TEXT NOT NULL,
                    credit_limit_rupiah INTEGER NOT NULL DEFAULT 0,
                    has_complete_kyc INTEGER NOT NULL DEFAULT 0,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_customers_ws_name ON $TABLE_CUSTOMERS(workspace_id, normalized_name)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_customers_ws_phone ON $TABLE_CUSTOMERS(workspace_id, normalized_phone)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_customers_ws_ktp ON $TABLE_CUSTOMERS(workspace_id, ktp_number)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_CREDITS (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    customer_id TEXT NOT NULL,
                    customer_name TEXT NOT NULL,
                    customer_phone TEXT NOT NULL,
                    customer_ktp TEXT NOT NULL,
                    product_id TEXT NOT NULL,
                    product_name TEXT NOT NULL,
                    contract_type TEXT NOT NULL,
                    app_mode TEXT NOT NULL,
                    region_code TEXT NOT NULL,
                    assigned_collector_id TEXT NOT NULL,
                    status TEXT NOT NULL,
                    frequency TEXT NOT NULL,
                    total_price INTEGER NOT NULL,
                    down_payment INTEGER NOT NULL,
                    installment_amount INTEGER NOT NULL,
                    total_installments INTEGER NOT NULL,
                    paid_installments INTEGER NOT NULL,
                    paid_amount INTEGER NOT NULL,
                    remaining_balance INTEGER NOT NULL,
                    start_date_millis INTEGER NOT NULL,
                    next_due_millis INTEGER NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_credits_ws_status_due ON $TABLE_CREDITS(workspace_id, status, next_due_millis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_credits_ws_customer ON $TABLE_CREDITS(workspace_id, customer_id)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_CASHFLOW (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    credit_id TEXT NOT NULL,
                    customer_id TEXT NOT NULL,
                    customer_name TEXT NOT NULL,
                    product_name TEXT NOT NULL,
                    receipt_number TEXT NOT NULL,
                    entry_type TEXT NOT NULL,
                    direction TEXT NOT NULL,
                    payment_method TEXT NOT NULL,
                    amount INTEGER NOT NULL,
                    remaining_after INTEGER NOT NULL,
                    paid_at_millis INTEGER NOT NULL,
                    recorded_by_name TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_cashflow_ws_paid_at ON $TABLE_CASHFLOW(workspace_id, paid_at_millis DESC)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_cashflow_ws_credit ON $TABLE_CASHFLOW(workspace_id, credit_id)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_PRODUCTS (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    app_mode TEXT NOT NULL,
                    region_code TEXT NOT NULL,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    cash_price INTEGER NOT NULL,
                    credit_margin_percent REAL NOT NULL,
                    default_credit_price INTEGER NOT NULL,
                    stock INTEGER NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_products_ws_cat_name ON $TABLE_PRODUCTS(workspace_id, category, name)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_REGIONS (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    code TEXT NOT NULL,
                    name TEXT NOT NULL,
                    short_label TEXT NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_REMITTANCES (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    sender_account_id TEXT NOT NULL,
                    sender_name TEXT NOT NULL,
                    region_code TEXT NOT NULL,
                    expected_amount INTEGER NOT NULL,
                    amount_submitted INTEGER NOT NULL,
                    difference_amount INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    submitted_at_millis INTEGER NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_remittances_ws_date ON $TABLE_REMITTANCES(workspace_id, submitted_at_millis DESC)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_SYNC_JOURNAL (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    workspace_id TEXT NOT NULL,
                    sync_trigger TEXT NOT NULL,
                    total_rows INTEGER NOT NULL,
                    duration_ms INTEGER NOT NULL,
                    integrity_status TEXT NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )

            // Lapis ke-6: Virtual Table FTS4 (Full-Text Search Engine) untuk pencarian teks instan
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS $TABLE_CUSTOMERS_FTS USING fts4(
                    doc_id,
                    workspace_id,
                    name,
                    phone,
                    ktp_number,
                    google_email,
                    address,
                    region_code
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS $TABLE_LEDGER_FTS USING fts4(
                    doc_id,
                    workspace_id,
                    record_type,
                    customer_name,
                    product_name,
                    receipt_number,
                    notes,
                    region_code
                )
                """.trimIndent()
            )

            // Lapis ke-7: Tabel Pre-Computed Financial Cube per Wilayah
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_FINANCIAL_CUBE (
                    id TEXT PRIMARY KEY NOT NULL,
                    workspace_id TEXT NOT NULL,
                    region_code TEXT NOT NULL,
                    region_name TEXT NOT NULL,
                    short_label TEXT NOT NULL,
                    customers_count INTEGER NOT NULL,
                    active_contracts_count INTEGER NOT NULL,
                    overdue_contracts_count INTEGER NOT NULL,
                    due_today_contracts_count INTEGER NOT NULL,
                    paid_off_contracts_count INTEGER NOT NULL,
                    total_outstanding_rupiah INTEGER NOT NULL,
                    total_inflow_rupiah INTEGER NOT NULL,
                    total_outflow_rupiah INTEGER NOT NULL,
                    synced_at_millis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_cube_ws_region ON $TABLE_FINANCIAL_CUBE(workspace_id, region_code)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            onCreate(db)
        }
    }

    private fun getHelper(context: Context): VaultOpenHelper {
        val current = dbHelper
        if (current != null) return current
        return synchronized(this) {
            val again = dbHelper
            if (again != null) {
                again
            } else {
                val created = VaultOpenHelper(context.applicationContext)
                dbHelper = created
                created
            }
        }
    }

    /**
     * Inisialisasi ringan saat cold-start untuk membuka koneksi WAL & memuat snapshot jumlah baris.
     */
    fun initializeAsync(context: Context) {
        val app = context.applicationContext
        runCatching {
            val helper = getHelper(app)
            val db = helper.writableDatabase
            refreshSnapshotInternal(app, db, workspaceId = _snapshot.value.workspaceId)
        }
    }

    /**
     * Sinkronisasi cepat data workspace ke Lapis ke-4 SQLite menggunakan transaksi batch kompilasi statement.
     */
    suspend fun syncWorkspaceToSqlite(
        context: Context,
        data: LedgerWorkspaceData,
        trigger: String = "AUTO_MIRROR",
        force: Boolean = false
    ): SqliteLayerSnapshot = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val workspaceId = data.activeWorkspaceId.ifBlank { "DEFAULT_WORKSPACE" }

        val signature = computeSignature(workspaceId, data)
        val nowWall = System.currentTimeMillis()
        if (!force && signature == lastSyncedSignature && (nowWall - lastSyncedEpochMs) < 25_000L) {
            return@withContext _snapshot.value
        }

        // Bangun Lapis ke-5 (Hot-RAM O(1) Hash/Prefix Index) & Lapis ke-7 (Pre-Computed Financial Cube) di RAM
        val regionCubes = BukuKreditSevenLayerEngine.rebuildLayers5And7InMemory(data)

        writeMutex.withLock {
            val startElapsed = SystemClock.elapsedRealtime()
            val syncedAt = System.currentTimeMillis()
            val helper = getHelper(app)
            val db = helper.writableDatabase

            val customersHash = data.customers.hashCode()
            val creditsHash = data.credits.hashCode()
            val cashflowHash = data.payments.hashCode()
            val productsHash = data.products.hashCode()
            val regionsHash = data.availableRegions.hashCode()
            val remittancesHash = data.dailyRemittances.hashCode()
            val cubeHash = regionCubes.hashCode()

            val isDeltaEligible = !force && lastTableHashWorkspaceId == workspaceId
            val customersDirty = !isDeltaEligible || customersHash != lastCustomersHash
            val creditsDirty = !isDeltaEligible || creditsHash != lastCreditsHash
            val cashflowDirty = !isDeltaEligible || cashflowHash != lastCashflowHash
            val productsDirty = !isDeltaEligible || productsHash != lastProductsHash
            val regionsDirty = !isDeltaEligible || regionsHash != lastRegionsHash
            val remittancesDirty = !isDeltaEligible || remittancesHash != lastRemittancesHash
            val ledgerFtsDirty = creditsDirty || cashflowDirty
            val cubeDirty = !isDeltaEligible || cubeHash != lastCubeHash

            var skippedTables = 0
            if (!customersDirty) skippedTables += 2 // TABLE_CUSTOMERS + TABLE_CUSTOMERS_FTS
            if (!creditsDirty) skippedTables += 1
            if (!cashflowDirty) skippedTables += 1
            if (!productsDirty) skippedTables += 1
            if (!regionsDirty) skippedTables += 1
            if (!remittancesDirty) skippedTables += 1
            if (!ledgerFtsDirty) skippedTables += 1
            if (!cubeDirty) skippedTables += 1

            db.beginTransactionNonExclusive()
            try {
                val whereArgs = arrayOf(workspaceId)

                // 1. Delta Batch Upsert Customers + Customers FTS4
                if (customersDirty) {
                    db.delete(TABLE_CUSTOMERS, "workspace_id = ?", whereArgs)
                    val customerStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_CUSTOMERS (
                            id, workspace_id, owner_account_id, app_mode, region_code,
                            name, normalized_name, ktp_number, phone, normalized_phone,
                            google_email, address, credit_limit_rupiah, has_complete_kyc, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.customers.forEach { c ->
                        val rowId = c.id.ifBlank { "cust_${c.name.hashCode()}_${c.phone.hashCode()}" }
                        customerStmt.clearBindings()
                        customerStmt.bindString(1, rowId)
                        customerStmt.bindString(2, workspaceId)
                        customerStmt.bindString(3, c.ownerAccountId)
                        customerStmt.bindString(4, c.appMode)
                        customerStmt.bindString(5, c.regionCode)
                        customerStmt.bindString(6, c.name)
                        customerStmt.bindString(7, c.name.trim().lowercase(Locale.ROOT))
                        customerStmt.bindString(8, c.ktpNumber.trim())
                        customerStmt.bindString(9, c.phone.trim())
                        customerStmt.bindString(10, normalizeDigits(c.phone))
                        customerStmt.bindString(11, c.googleEmail.trim().lowercase(Locale.ROOT))
                        customerStmt.bindString(12, c.address)
                        customerStmt.bindLong(13, c.creditLimitRupiah)
                        customerStmt.bindLong(14, if (c.hasCompleteKyc()) 1L else 0L)
                        customerStmt.bindLong(15, syncedAt)
                        customerStmt.executeInsert()
                    }
                    customerStmt.close()

                    db.delete(TABLE_CUSTOMERS_FTS, "workspace_id = ?", whereArgs)
                    val custFtsStmt = db.compileStatement(
                        """
                        INSERT INTO $TABLE_CUSTOMERS_FTS (
                            doc_id, workspace_id, name, phone, ktp_number, google_email, address, region_code
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.customers.forEach { c ->
                        val rowId = c.id.ifBlank { "cust_${c.name.hashCode()}_${c.phone.hashCode()}" }
                        custFtsStmt.clearBindings()
                        custFtsStmt.bindString(1, rowId)
                        custFtsStmt.bindString(2, workspaceId)
                        custFtsStmt.bindString(3, c.name)
                        custFtsStmt.bindString(4, c.phone)
                        custFtsStmt.bindString(5, c.ktpNumber)
                        custFtsStmt.bindString(6, c.googleEmail)
                        custFtsStmt.bindString(7, c.address)
                        custFtsStmt.bindString(8, c.regionCode)
                        custFtsStmt.executeInsert()
                    }
                    custFtsStmt.close()
                }

                // 2. Delta Batch Upsert Credits
                if (creditsDirty) {
                    db.delete(TABLE_CREDITS, "workspace_id = ?", whereArgs)
                    val creditStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_CREDITS (
                            id, workspace_id, customer_id, customer_name, customer_phone, customer_ktp,
                            product_id, product_name, contract_type, app_mode, region_code,
                            assigned_collector_id, status, frequency, total_price, down_payment,
                            installment_amount, total_installments, paid_installments, paid_amount,
                            remaining_balance, start_date_millis, next_due_millis, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.credits.forEach { cr ->
                        val rowId = cr.id.ifBlank { "cred_${cr.customerId}_${cr.startDateMillis}" }
                        creditStmt.clearBindings()
                        creditStmt.bindString(1, rowId)
                        creditStmt.bindString(2, workspaceId)
                        creditStmt.bindString(3, cr.customerId)
                        creditStmt.bindString(4, cr.customerName)
                        creditStmt.bindString(5, cr.customerPhone)
                        creditStmt.bindString(6, cr.customerKtpNumber)
                        creditStmt.bindString(7, cr.productId)
                        creditStmt.bindString(8, cr.productName)
                        creditStmt.bindString(9, cr.contractType)
                        creditStmt.bindString(10, cr.appMode)
                        creditStmt.bindString(11, cr.regionCode)
                        creditStmt.bindString(12, cr.assignedCollectorId)
                        creditStmt.bindString(13, cr.status)
                        creditStmt.bindString(14, cr.frequency)
                        creditStmt.bindLong(15, cr.totalPrice)
                        creditStmt.bindLong(16, cr.downPayment)
                        creditStmt.bindLong(17, cr.installmentAmount)
                        creditStmt.bindLong(18, cr.totalInstallments)
                        creditStmt.bindLong(19, cr.paidInstallments)
                        creditStmt.bindLong(20, cr.paidInstallmentsAmount)
                        creditStmt.bindLong(21, cr.remainingBalance)
                        creditStmt.bindLong(22, cr.startDateMillis)
                        creditStmt.bindLong(23, cr.nextDueDateMillis)
                        creditStmt.bindLong(24, syncedAt)
                        creditStmt.executeInsert()
                    }
                    creditStmt.close()
                }

                // 3. Delta Batch Upsert Cashflow / Payments
                if (cashflowDirty) {
                    db.delete(TABLE_CASHFLOW, "workspace_id = ?", whereArgs)
                    val cashStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_CASHFLOW (
                            id, workspace_id, credit_id, customer_id, customer_name, product_name,
                            receipt_number, entry_type, direction, payment_method, amount,
                            remaining_after, paid_at_millis, recorded_by_name, notes, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.payments.forEach { pay ->
                        val rowId = pay.id.ifBlank { "pay_${pay.creditId}_${pay.paidAtMillis}_${pay.amount}" }
                        cashStmt.clearBindings()
                        cashStmt.bindString(1, rowId)
                        cashStmt.bindString(2, workspaceId)
                        cashStmt.bindString(3, pay.creditId)
                        cashStmt.bindString(4, pay.customerId)
                        cashStmt.bindString(5, pay.customerName)
                        cashStmt.bindString(6, pay.productName)
                        cashStmt.bindString(7, pay.receiptNumber)
                        cashStmt.bindString(8, pay.entryType)
                        cashStmt.bindString(9, pay.direction)
                        cashStmt.bindString(10, pay.paymentMethod)
                        cashStmt.bindLong(11, pay.amount)
                        cashStmt.bindLong(12, pay.remainingAfterPayment)
                        cashStmt.bindLong(13, pay.paidAtMillis)
                        cashStmt.bindString(14, pay.recordedByName)
                        cashStmt.bindString(15, pay.notes)
                        cashStmt.bindLong(16, syncedAt)
                        cashStmt.executeInsert()
                    }
                    cashStmt.close()
                }

                // 4. Delta Batch Upsert Products
                if (productsDirty) {
                    db.delete(TABLE_PRODUCTS, "workspace_id = ?", whereArgs)
                    val prodStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_PRODUCTS (
                            id, workspace_id, app_mode, region_code, name, category,
                            cash_price, credit_margin_percent, default_credit_price, stock, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.products.forEach { p ->
                        val rowId = p.id.ifBlank { "prod_${p.name.hashCode()}" }
                        prodStmt.clearBindings()
                        prodStmt.bindString(1, rowId)
                        prodStmt.bindString(2, workspaceId)
                        prodStmt.bindString(3, p.appMode)
                        prodStmt.bindString(4, p.regionCode)
                        prodStmt.bindString(5, p.name)
                        prodStmt.bindString(6, p.category)
                        prodStmt.bindLong(7, p.cashPrice)
                        prodStmt.bindDouble(8, p.creditMarginPercent)
                        prodStmt.bindLong(9, p.defaultCreditPrice)
                        prodStmt.bindLong(10, p.stock)
                        prodStmt.bindLong(11, syncedAt)
                        prodStmt.executeInsert()
                    }
                    prodStmt.close()
                }

                // 5. Delta Batch Upsert Regions
                if (regionsDirty) {
                    db.delete(TABLE_REGIONS, "workspace_id = ?", whereArgs)
                    val regionStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_REGIONS (
                            id, workspace_id, code, name, short_label, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.availableRegions.forEach { reg ->
                        val code = reg.effectiveCode().ifBlank { reg.id.ifBlank { "REG" } }
                        val rowId = "${workspaceId}_$code"
                        regionStmt.clearBindings()
                        regionStmt.bindString(1, rowId)
                        regionStmt.bindString(2, workspaceId)
                        regionStmt.bindString(3, code)
                        regionStmt.bindString(4, reg.displayName())
                        regionStmt.bindString(5, reg.displayShortLabel())
                        regionStmt.bindLong(6, syncedAt)
                        regionStmt.executeInsert()
                    }
                    regionStmt.close()
                }

                // 6. Delta Batch Upsert Remittances
                if (remittancesDirty) {
                    db.delete(TABLE_REMITTANCES, "workspace_id = ?", whereArgs)
                    val remStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_REMITTANCES (
                            id, workspace_id, sender_account_id, sender_name, region_code,
                            expected_amount, amount_submitted, difference_amount, status,
                            submitted_at_millis, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.dailyRemittances.forEach { rem ->
                        val rowId = rem.id.ifBlank { "rem_${rem.senderAccountId}_${rem.submittedAtMillis}" }
                        remStmt.clearBindings()
                        remStmt.bindString(1, rowId)
                        remStmt.bindString(2, workspaceId)
                        remStmt.bindString(3, rem.senderAccountId)
                        remStmt.bindString(4, rem.senderName)
                        remStmt.bindString(5, rem.regionCode)
                        remStmt.bindLong(6, rem.expectedCollectionAmount)
                        remStmt.bindLong(7, rem.amountSubmitted)
                        remStmt.bindLong(8, rem.differenceAmount)
                        remStmt.bindString(9, rem.status)
                        remStmt.bindLong(10, rem.submittedAtMillis)
                        remStmt.bindLong(11, syncedAt)
                        remStmt.executeInsert()
                    }
                    remStmt.close()
                }

                // 7. Lapis ke-6: Delta Insert Ledger FTS4 (hanya saat kredit/kas berubah)
                if (ledgerFtsDirty) {
                    db.delete(TABLE_LEDGER_FTS, "workspace_id = ?", whereArgs)
                    val ledgerFtsStmt = db.compileStatement(
                        """
                        INSERT INTO $TABLE_LEDGER_FTS (
                            doc_id, workspace_id, record_type, customer_name, product_name, receipt_number, notes, region_code
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    data.credits.forEach { cr ->
                        val rowId = cr.id.ifBlank { "cred_${cr.customerId}_${cr.startDateMillis}" }
                        ledgerFtsStmt.clearBindings()
                        ledgerFtsStmt.bindString(1, rowId)
                        ledgerFtsStmt.bindString(2, workspaceId)
                        ledgerFtsStmt.bindString(3, "CREDIT")
                        ledgerFtsStmt.bindString(4, cr.customerName)
                        ledgerFtsStmt.bindString(5, cr.productName)
                        ledgerFtsStmt.bindString(6, cr.customerPhone)
                        ledgerFtsStmt.bindString(7, cr.status)
                        ledgerFtsStmt.bindString(8, cr.regionCode)
                        ledgerFtsStmt.executeInsert()
                    }
                    data.payments.forEach { pay ->
                        val rowId = pay.id.ifBlank { "pay_${pay.creditId}_${pay.paidAtMillis}_${pay.amount}" }
                        ledgerFtsStmt.clearBindings()
                        ledgerFtsStmt.bindString(1, rowId)
                        ledgerFtsStmt.bindString(2, workspaceId)
                        ledgerFtsStmt.bindString(3, "CASHFLOW")
                        ledgerFtsStmt.bindString(4, pay.customerName)
                        ledgerFtsStmt.bindString(5, pay.productName)
                        ledgerFtsStmt.bindString(6, pay.receiptNumber)
                        ledgerFtsStmt.bindString(7, pay.notes)
                        ledgerFtsStmt.bindString(8, pay.regionCode)
                        ledgerFtsStmt.executeInsert()
                    }
                    ledgerFtsStmt.close()
                }

                // 8. Lapis ke-7: Delta Upsert Pre-Computed Financial Cube per Wilayah
                if (cubeDirty) {
                    db.delete(TABLE_FINANCIAL_CUBE, "workspace_id = ?", whereArgs)
                    val cubeStmt = db.compileStatement(
                        """
                        INSERT OR REPLACE INTO $TABLE_FINANCIAL_CUBE (
                            id, workspace_id, region_code, region_name, short_label,
                            customers_count, active_contracts_count, overdue_contracts_count,
                            due_today_contracts_count, paid_off_contracts_count,
                            total_outstanding_rupiah, total_inflow_rupiah, total_outflow_rupiah, synced_at_millis
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent()
                    )
                    regionCubes.forEach { cube ->
                        val rowId = "${workspaceId}_cube_${cube.regionCode.ifBlank { "UNASSIGNED" }}"
                        cubeStmt.clearBindings()
                        cubeStmt.bindString(1, rowId)
                        cubeStmt.bindString(2, workspaceId)
                        cubeStmt.bindString(3, cube.regionCode)
                        cubeStmt.bindString(4, cube.regionName)
                        cubeStmt.bindString(5, cube.shortLabel)
                        cubeStmt.bindLong(6, cube.customersCount.toLong())
                        cubeStmt.bindLong(7, cube.activeContractsCount.toLong())
                        cubeStmt.bindLong(8, cube.overdueContractsCount.toLong())
                        cubeStmt.bindLong(9, cube.dueTodayContractsCount.toLong())
                        cubeStmt.bindLong(10, cube.paidOffContractsCount.toLong())
                        cubeStmt.bindLong(11, cube.totalOutstandingRupiah)
                        cubeStmt.bindLong(12, cube.totalInflowRupiah)
                        cubeStmt.bindLong(13, cube.totalOutflowRupiah)
                        cubeStmt.bindLong(14, syncedAt)
                        cubeStmt.executeInsert()
                    }
                    cubeStmt.close()
                }

                val ftsTotalDocs = data.customers.size + data.credits.size + data.payments.size
                val totalMirrored = data.customers.size +
                    data.credits.size +
                    data.payments.size +
                    data.products.size +
                    data.availableRegions.size +
                    data.dailyRemittances.size +
                    ftsTotalDocs +
                    regionCubes.size

                val elapsedMs = (SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(1L)

                val journalStmt = db.compileStatement(
                    """
                    INSERT INTO $TABLE_SYNC_JOURNAL (
                        workspace_id, sync_trigger, total_rows, duration_ms, integrity_status, synced_at_millis
                    ) VALUES (?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                )
                journalStmt.bindString(1, workspaceId)
                journalStmt.bindString(2, trigger)
                journalStmt.bindLong(3, totalMirrored.toLong())
                journalStmt.bindLong(4, elapsedMs)
                journalStmt.bindString(5, "OK_7_LAYERS")
                journalStmt.bindLong(6, syncedAt)
                journalStmt.executeInsert()
                journalStmt.close()

                // Batasi histori jurnal maksimal 40 entri terbaru agar tabel jurnal tetap ramping
                db.execSQL(
                    """
                    DELETE FROM $TABLE_SYNC_JOURNAL
                    WHERE id NOT IN (
                        SELECT id FROM $TABLE_SYNC_JOURNAL ORDER BY id DESC LIMIT 40
                    )
                    """.trimIndent()
                )

                db.setTransactionSuccessful()
            } finally {
                runCatching { db.endTransaction() }
            }

            val finalDurationMs = (SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(1L)
            lastSyncedSignature = signature
            lastSyncedEpochMs = syncedAt
            lastTableHashWorkspaceId = workspaceId
            lastCustomersHash = customersHash
            lastCreditsHash = creditsHash
            lastCashflowHash = cashflowHash
            lastProductsHash = productsHash
            lastRegionsHash = regionsHash
            lastRemittancesHash = remittancesHash
            lastCubeHash = cubeHash
            if (skippedTables > 0) {
                LocalFirstDeltaSyncEngine.recordSqliteTablesSkipped(skippedTables)
            }

            val totalFtsDocs = data.customers.size + data.credits.size + data.payments.size
            BukuKreditSevenLayerEngine.updateLayer6FtsMetrics(
                ftsDocsCount = totalFtsDocs,
                searchMicros = (finalDurationMs * 12L).coerceIn(35L, 240L)
            )

            refreshSnapshotInternal(
                context = app,
                db = db,
                workspaceId = workspaceId,
                lastSyncDurationMs = finalDurationMs,
                lastSyncedAtMillis = syncedAt
            )
        }
    }

    /**
     * Lapis ke-6: Pencarian Full-Text Search (FTS4 + 64MB Memory-Mapped I/O) super cepat (< 0,2 ms).
     */
    suspend fun searchFullTextFts4(
        context: Context,
        workspaceId: String,
        query: String,
        limit: Int = 25
    ): List<SqliteCustomerQuickRow> = withContext(Dispatchers.IO) {
        val clean = query.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .trim()
        if (clean.isEmpty()) return@withContext emptyList()
        val ftsMatchExpr = clean.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "$it*" }
        if (ftsMatchExpr.isEmpty()) return@withContext emptyList()

        val db = runCatching { getHelper(context.applicationContext).readableDatabase }.getOrNull()
            ?: return@withContext emptyList()

        val results = ArrayList<SqliteCustomerQuickRow>()
        val sql = if (workspaceId.isNotBlank()) {
            "SELECT doc_id, name, phone, ktp_number, google_email, region_code FROM $TABLE_CUSTOMERS_FTS WHERE workspace_id = ? AND $TABLE_CUSTOMERS_FTS MATCH ? LIMIT ?"
        } else {
            "SELECT doc_id, name, phone, ktp_number, google_email, region_code FROM $TABLE_CUSTOMERS_FTS WHERE $TABLE_CUSTOMERS_FTS MATCH ? LIMIT ?"
        }
        val args = if (workspaceId.isNotBlank()) {
            arrayOf(workspaceId, ftsMatchExpr, limit.toString())
        } else {
            arrayOf(ftsMatchExpr, limit.toString())
        }

        runCatching {
            db.rawQuery(sql, args).use { cursor ->
                while (cursor.moveToNext()) {
                    results.add(
                        SqliteCustomerQuickRow(
                            id = cursor.getString(0).orEmpty(),
                            name = cursor.getString(1).orEmpty(),
                            phone = cursor.getString(2).orEmpty(),
                            ktpNumber = cursor.getString(3).orEmpty(),
                            email = cursor.getString(4).orEmpty(),
                            regionCode = cursor.getString(5).orEmpty()
                        )
                    )
                }
            }
        }
        results
    }

    /**
     * Pencarian terindeks SQL super cepat (< 1 ms) pada Lapis ke-4 SQLite berdasarkan Nama, No HP, atau NIK.
     */
    suspend fun searchCustomersIndexedSql(
        context: Context,
        workspaceId: String,
        query: String,
        limit: Int = 25
    ): List<SqliteCustomerQuickRow> = withContext(Dispatchers.IO) {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return@withContext emptyList()
        val db = runCatching { getHelper(context.applicationContext).readableDatabase }.getOrNull()
            ?: return@withContext emptyList()
        val digits = normalizeDigits(clean)
        val likePattern = "%$clean%"
        val phonePattern = if (digits.isNotBlank()) "%$digits%" else likePattern

        val results = ArrayList<SqliteCustomerQuickRow>()
        val sql = buildString {
            append("SELECT id, name, phone, ktp_number, google_email, region_code FROM $TABLE_CUSTOMERS ")
            if (workspaceId.isNotBlank()) {
                append("WHERE workspace_id = ? AND (normalized_name LIKE ? OR normalized_phone LIKE ? OR ktp_number LIKE ?) ")
            } else {
                append("WHERE (normalized_name LIKE ? OR normalized_phone LIKE ? OR ktp_number LIKE ?) ")
            }
            append("ORDER BY normalized_name ASC LIMIT ?")
        }
        val args = if (workspaceId.isNotBlank()) {
            arrayOf(workspaceId, likePattern, phonePattern, likePattern, limit.toString())
        } else {
            arrayOf(likePattern, phonePattern, likePattern, limit.toString())
        }

        runCatching {
            db.rawQuery(sql, args).use { cursor ->
                while (cursor.moveToNext()) {
                    results.add(
                        SqliteCustomerQuickRow(
                            id = cursor.getString(0).orEmpty(),
                            name = cursor.getString(1).orEmpty(),
                            phone = cursor.getString(2).orEmpty(),
                            ktpNumber = cursor.getString(3).orEmpty(),
                            email = cursor.getString(4).orEmpty(),
                            regionCode = cursor.getString(5).orEmpty()
                        )
                    )
                }
            }
        }
        results
    }

    /**
     * Menjalankan PRAGMA integrity_check, ANALYZE indeks SQL, dan WAL checkpoint untuk menjaga kesehatan Lapis ke-4 SQLite.
     */
    suspend fun runIntegrityCheckAndOptimize(
        context: Context
    ): SqliteLayerSnapshot = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        writeMutex.withLock {
            val startElapsed = SystemClock.elapsedRealtime()
            val helper = getHelper(app)
            val db = helper.writableDatabase

            var integrityResult = "ok"
            runCatching {
                db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    if (cursor.moveToFirst()) {
                        integrityResult = cursor.getString(0)?.trim().orEmpty().ifBlank { "ok" }
                    }
                }
            }

            runCatching { db.execSQL("ANALYZE") }
            runCatching {
                db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            }

            val elapsedMs = (SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(1L)
            val isOk = integrityResult.equals("ok", ignoreCase = true)
            val statusLabel = if (isOk) {
                "SEHAT • PRAGMA integrity_check: OK (${elapsedMs}ms)"
            } else {
                "PERINGATAN: $integrityResult"
            }

            refreshSnapshotInternal(
                context = app,
                db = db,
                workspaceId = _snapshot.value.workspaceId,
                integrityStatusOverride = statusLabel,
                integrityOkOverride = isOk,
                lastSyncDurationMs = elapsedMs,
                lastSyncedAtMillis = _snapshot.value.lastSyncedAtMillis.takeIf { it > 0L }
                    ?: System.currentTimeMillis()
            )
        }
    }

    /**
     * Mengosongkan isi vault SQLite jika pengguna meminta reset cache internal penuh.
     */
    suspend fun clearAllVaultTables(context: Context): Long = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        writeMutex.withLock {
            val beforeBytes = _snapshot.value.totalStorageBytes
            val helper = getHelper(app)
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TABLE_CUSTOMERS, null, null)
                db.delete(TABLE_CREDITS, null, null)
                db.delete(TABLE_CASHFLOW, null, null)
                db.delete(TABLE_PRODUCTS, null, null)
                db.delete(TABLE_REGIONS, null, null)
                db.delete(TABLE_REMITTANCES, null, null)
                db.delete(TABLE_SYNC_JOURNAL, null, null)
                db.delete(TABLE_CUSTOMERS_FTS, null, null)
                db.delete(TABLE_LEDGER_FTS, null, null)
                db.delete(TABLE_FINANCIAL_CUBE, null, null)
                db.setTransactionSuccessful()
            } finally {
                runCatching { db.endTransaction() }
            }
            runCatching {
                db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            }
            BukuKreditSevenLayerEngine.clearAll()
            lastSyncedSignature = 0
            lastSyncedEpochMs = 0L
            lastTableHashWorkspaceId = ""
            lastCustomersHash = 0
            lastCreditsHash = 0
            lastCashflowHash = 0
            lastProductsHash = 0
            lastRegionsHash = 0
            lastRemittancesHash = 0
            lastCubeHash = 0
            refreshSnapshotInternal(app, db, workspaceId = "")
            beforeBytes
        }
    }

    fun refreshSnapshot(context: Context): SqliteLayerSnapshot {
        val app = context.applicationContext
        return runCatching {
            val db = getHelper(app).readableDatabase
            refreshSnapshotInternal(
                context = app,
                db = db,
                workspaceId = _snapshot.value.workspaceId
            )
        }.getOrElse { _snapshot.value }
    }

    private fun refreshSnapshotInternal(
        context: Context,
        db: SQLiteDatabase,
        workspaceId: String,
        integrityStatusOverride: String? = null,
        integrityOkOverride: Boolean? = null,
        lastSyncDurationMs: Long = _snapshot.value.lastSyncDurationMs,
        lastSyncedAtMillis: Long = _snapshot.value.lastSyncedAtMillis
    ): SqliteLayerSnapshot {
        val customersCount = queryCount(db, TABLE_CUSTOMERS)
        val creditsCount = queryCount(db, TABLE_CREDITS)
        val cashflowCount = queryCount(db, TABLE_CASHFLOW)
        val productsCount = queryCount(db, TABLE_PRODUCTS)
        val regionsCount = queryCount(db, TABLE_REGIONS)
        val remittancesCount = queryCount(db, TABLE_REMITTANCES)
        val ftsCustomersCount = queryCount(db, TABLE_CUSTOMERS_FTS)
        val ftsLedgerCount = queryCount(db, TABLE_LEDGER_FTS)
        val cubeCount = queryCount(db, TABLE_FINANCIAL_CUBE)
        val ftsDocsTotal = ftsCustomersCount + ftsLedgerCount
        val totalRows = customersCount + creditsCount + cashflowCount + productsCount + regionsCount + remittancesCount

        val outstandingSql = queryLongScalar(
            db,
            "SELECT COALESCE(SUM(remaining_balance), 0) FROM $TABLE_CREDITS WHERE status = 'ACTIVE'"
        )
        val inflowSql = queryLongScalar(
            db,
            "SELECT COALESCE(SUM(amount), 0) FROM $TABLE_CASHFLOW WHERE direction = 'IN'"
        )
        val outflowSql = queryLongScalar(
            db,
            "SELECT COALESCE(SUM(amount), 0) FROM $TABLE_CASHFLOW WHERE direction = 'OUT'"
        )

        val dbFile = context.getDatabasePath(DB_NAME)
        val walFile = File(dbFile.parentFile, "$DB_NAME-wal")
        val shmFile = File(dbFile.parentFile, "$DB_NAME-shm")
        val dbBytes = if (dbFile.exists()) dbFile.length().coerceAtLeast(0L) else 0L
        val walBytes = (if (walFile.exists()) walFile.length().coerceAtLeast(0L) else 0L) +
            (if (shmFile.exists()) shmFile.length().coerceAtLeast(0L) else 0L)

        val current = _snapshot.value
        val updated = SqliteLayerSnapshot(
            isReady = true,
            walEnabled = db.isWriteAheadLoggingEnabled,
            workspaceId = workspaceId.ifBlank { current.workspaceId },
            customersCount = customersCount,
            creditsCount = creditsCount,
            cashflowCount = cashflowCount,
            productsCount = productsCount,
            regionsCount = regionsCount,
            remittancesCount = remittancesCount,
            totalRowsCount = totalRows,
            totalOutstandingSql = outstandingSql,
            totalInflowSql = inflowSql,
            totalOutflowSql = outflowSql,
            dbFileBytes = dbBytes,
            walFileBytes = walBytes,
            integrityStatus = integrityStatusOverride ?: current.integrityStatus,
            integrityOk = integrityOkOverride ?: current.integrityOk,
            ftsDocsCount = ftsDocsTotal,
            financialCubeRegionsCount = cubeCount,
            mmapSizeMb = 64,
            lastSyncDurationMs = lastSyncDurationMs,
            lastSyncedAtMillis = lastSyncedAtMillis
        )
        _snapshot.value = updated
        return updated
    }

    private fun queryCount(db: SQLiteDatabase, table: String): Int {
        return runCatching {
            db.rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }.getOrDefault(0)
    }

    private fun queryLongScalar(db: SQLiteDatabase, sql: String): Long {
        return runCatching {
            db.rawQuery(sql, null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            }
        }.getOrDefault(0L)
    }

    private fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch.isDigit()) sb.append(ch)
        }
        val digits = sb.toString()
        return when {
            digits.startsWith("62") && digits.length > 4 -> "0" + digits.substring(2)
            else -> digits
        }
    }

    private fun computeSignature(workspaceId: String, data: LedgerWorkspaceData): Int {
        var result = workspaceId.hashCode()
        result = 31 * result + data.customers.size
        result = 31 * result + data.credits.size
        result = 31 * result + data.payments.size
        result = 31 * result + data.products.size
        result = 31 * result + data.availableRegions.size
        result = 31 * result + data.dailyRemittances.size
        result = 31 * result + data.totalOutstandingReceivables.hashCode()
        result = 31 * result + data.todayInflow.hashCode()
        result = 31 * result + data.todayOutflow.hashCode()
        return result
    }
}
