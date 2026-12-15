package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.Intent
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.data.preferences.MmkvKvBucket
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

enum class PrinterPaperWidth(val columns: Int, val label: String) {
    MM_58(32, "58mm (32 kol)"),
    MM_80(48, "80mm (48 kol)");

    companion object {
        fun fromColumns(cols: Int?): PrinterPaperWidth =
            entries.firstOrNull { it.columns == cols } ?: MM_58
    }
}

data class BluetoothPrinterInfo(
    val name: String,
    val address: String
)

data class PrinterSettings(
    val savedPrinter: BluetoothPrinterInfo? = null,
    val paperWidth: PrinterPaperWidth = PrinterPaperWidth.MM_58,
    val autoPrintOnPayment: Boolean = false,
    val autoCutPaper: Boolean = false,
    val receiptCopies: Int = 1
)

/**
 * Persistent settings facade backed by [PrinterManager] for discovering nearby Bluetooth thermal
 * printers, managing RFCOMM connections, and formatting/printing credit and debt receipts.
 */
class BluetoothPrinterManager(context: Context) {
    private val appContext: Context = context.applicationContext
    val service: BluetoothThermalPrinterService = BluetoothThermalPrinterService(appContext)
    val printerManager: PrinterManager = PrinterManager(appContext, service)

    private val kv: MmkvKvBucket = MmkvEngine.bucket(appContext, MMKV_PRINTER_ID)
    private val sharedSettingsState: MutableStateFlow<PrinterSettings> = getOrCreateSettingsState(kv)

    companion object {
        private const val MMKV_PRINTER_ID = "bukukredit_printer_mmkv"
        private const val KEY_SAVED_NAME = "saved_printer_name"
        private const val KEY_SAVED_ADDR = "saved_printer_address"
        private const val KEY_PAPER_COLS = "printer_paper_cols"
        private const val KEY_AUTO_PRINT = "printer_auto_print"
        private const val KEY_AUTO_CUT = "printer_auto_cut"
        private const val KEY_RECEIPT_COPIES = "printer_receipt_copies"

        @Volatile
        private var settingsStateInstance: MutableStateFlow<PrinterSettings>? = null

        private fun getOrCreateSettingsState(kv: MmkvKvBucket): MutableStateFlow<PrinterSettings> {
            settingsStateInstance?.let { return it }
            return synchronized(this) {
                settingsStateInstance?.let { return it }
                MutableStateFlow(readSettingsFromBucket(kv)).also { settingsStateInstance = it }
            }
        }

        private fun readSettingsFromBucket(kv: MmkvKvBucket): PrinterSettings {
            val addr = kv.getStringOrNull(KEY_SAVED_ADDR)
            val name = kv.getStringOrNull(KEY_SAVED_NAME)
            val printer = if (!addr.isNullOrBlank()) {
                BluetoothPrinterInfo(name ?: "Printer Thermal", addr)
            } else {
                null
            }
            return PrinterSettings(
                savedPrinter = printer,
                paperWidth = PrinterPaperWidth.fromColumns(
                    if (kv.containsKey(KEY_PAPER_COLS)) kv.getInt(KEY_PAPER_COLS, PrinterPaperWidth.MM_58.columns) else null
                ),
                autoPrintOnPayment = kv.getBoolean(KEY_AUTO_PRINT, false),
                autoCutPaper = kv.getBoolean(KEY_AUTO_CUT, false),
                receiptCopies = kv.getInt(KEY_RECEIPT_COPIES, 1).coerceIn(1, 2)
            )
        }

        fun requiredPermissions(): Array<String> = PrinterManager.requiredPermissions()
    }

    val discoveryState: StateFlow<BluetoothDiscoveryState> get() = printerManager.discoveryState
    val connectionState: StateFlow<PrinterConnectionState> get() = printerManager.connectionState
    val printJobState: StateFlow<BluetoothPrintJobState> get() = printerManager.printJobState

    val settingsFlow: StateFlow<PrinterSettings> = sharedSettingsState.asStateFlow()

    val savedPrinterFlow: Flow<BluetoothPrinterInfo?> = settingsFlow.map { it.savedPrinter }

    fun hasPermissions(): Boolean = printerManager.hasBluetoothPermissions()

    fun isBluetoothSupported(): Boolean = printerManager.isBluetoothSupported()

    fun isBluetoothEnabled(): Boolean = printerManager.isBluetoothEnabled()

    fun createEnableBluetoothIntent(): Intent = printerManager.createEnableBluetoothIntent()

    fun refreshPairedDevices(): Result<List<DiscoveredBluetoothDevice>> =
        printerManager.refreshPairedPrinters()

    fun startDiscovery(): Result<Unit> = printerManager.startDiscovery()

    fun stopDiscovery() = printerManager.stopDiscovery()

    fun pairDevice(address: String): Result<Unit> = printerManager.pairPrinter(address)

    suspend fun connect(printer: BluetoothPrinterInfo): Result<BluetoothPrinterInfo> =
        printerManager.connect(printer.address, printer.name)

    suspend fun disconnect() = printerManager.disconnect()

    fun isConnected(address: String? = null): Boolean = printerManager.isConnected(address)

    fun release() = printerManager.release()

    suspend fun savePreferredPrinter(printer: BluetoothPrinterInfo) {
        val updated = kv.withLock {
            kv.write {
                putString(KEY_SAVED_NAME, printer.name)
                putString(KEY_SAVED_ADDR, printer.address)
            }
            sharedSettingsState.value.copy(savedPrinter = printer)
        }
        sharedSettingsState.value = updated
    }

    suspend fun savePaperWidth(width: PrinterPaperWidth) {
        val updated = kv.withLock {
            kv.write { putInt(KEY_PAPER_COLS, width.columns) }
            sharedSettingsState.value.copy(paperWidth = width)
        }
        sharedSettingsState.value = updated
    }

    suspend fun setAutoPrintOnPayment(enabled: Boolean) {
        val updated = kv.withLock {
            kv.write { putBoolean(KEY_AUTO_PRINT, enabled) }
            sharedSettingsState.value.copy(autoPrintOnPayment = enabled)
        }
        sharedSettingsState.value = updated
    }

    suspend fun setAutoCutPaper(enabled: Boolean) {
        val updated = kv.withLock {
            kv.write { putBoolean(KEY_AUTO_CUT, enabled) }
            sharedSettingsState.value.copy(autoCutPaper = enabled)
        }
        sharedSettingsState.value = updated
    }

    suspend fun saveReceiptCopies(copies: Int) {
        val safeCopies = copies.coerceIn(1, 2)
        val updated = kv.withLock {
            kv.write { putInt(KEY_RECEIPT_COPIES, safeCopies) }
            sharedSettingsState.value.copy(receiptCopies = safeCopies)
        }
        sharedSettingsState.value = updated
    }

    suspend fun printReceipt(
        printerAddress: String,
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
    ): Result<Unit> {
        val settings = settingsFlow.value
        return printerManager.printTransactionReceipt(
            entry = entry,
            profile = profile,
            relatedCredit = relatedCredit,
            nextDueDateMillis = nextDueDateMillis,
            printerAddress = printerAddress,
            deviceName = settings.savedPrinter?.name,
            options = ThermalFormatOptions(
                paperWidth = settings.paperWidth,
                autoCutPaper = settings.autoCutPaper,
                copies = settings.receiptCopies,
                receiptPrefs = receiptPrefs
            )
        )
    }

    suspend fun printTestPage(
        printerAddress: String,
        profile: UserProfile?
    ): Result<Unit> {
        val settings = settingsFlow.value
        return printerManager.printTestPage(
            profile = profile,
            printerAddress = printerAddress,
            deviceName = settings.savedPrinter?.name,
            options = ThermalFormatOptions(
                paperWidth = settings.paperWidth,
                autoCutPaper = settings.autoCutPaper,
                copies = settings.receiptCopies
            )
        )
    }

    fun buildPlainTextReceipt(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
    ): String = PrinterManager.formatTransactionReceiptString(
        entry = entry,
        profile = profile,
        relatedCredit = relatedCredit,
        nextDueDateMillis = nextDueDateMillis,
        paperWidth = PrinterPaperWidth.MM_58,
        receiptPrefs = receiptPrefs
    )

    fun buildEscPosReceipt(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        maxCols: Int = 32,
        autoCutPaper: Boolean = false,
        copies: Int = 1,
        receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
    ): ByteArray = ThermalReceiptFormatter.buildEscPosReceipt(
        entry = entry,
        profile = profile,
        relatedCredit = relatedCredit,
        nextDueDateMillis = nextDueDateMillis,
        options = ThermalFormatOptions(
            paperWidth = PrinterPaperWidth.fromColumns(maxCols),
            autoCutPaper = autoCutPaper,
            copies = copies,
            receiptPrefs = receiptPrefs
        )
    )
}
