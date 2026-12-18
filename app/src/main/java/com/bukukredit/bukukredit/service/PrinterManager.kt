package com.bukukredit.bukukredit.service

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.coroutines.coroutineContext

sealed interface PrinterConnectionState {
    data object Disconnected : PrinterConnectionState
    data class Connecting(val deviceName: String, val address: String) : PrinterConnectionState
    data class Connected(val printer: BluetoothPrinterInfo) : PrinterConnectionState
    data class Error(val message: String) : PrinterConnectionState
}

/**
 * Manages discovering nearby Bluetooth thermal printers, establishing and maintaining an RFCOMM
 * SPP socket connection, and formatting/printing credit and debt (Hutang Piutang) transaction
 * receipt data strings for 58mm and 80mm thermal printers.
 */
class PrinterManager(
    context: Context,
    private val discoveryService: BluetoothThermalPrinterService =
        BluetoothThermalPrinterService(context.applicationContext)
) {
    private val appContext: Context = context.applicationContext
    private val connectionMutex = Mutex()

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    @Volatile
    private var connectedPrinter: BluetoothPrinterInfo? = null

    private val _connectionState = MutableStateFlow<PrinterConnectionState>(PrinterConnectionState.Disconnected)
    val connectionState: StateFlow<PrinterConnectionState> = _connectionState.asStateFlow()

    val discoveryState: StateFlow<BluetoothDiscoveryState> get() = discoveryService.discoveryState
    val printJobState: StateFlow<BluetoothPrintJobState> get() = discoveryService.printJobState

    /**
     * Emits all paired and newly discovered nearby Bluetooth devices sorted with likely thermal
     * printers first.
     */
    val nearbyPrintersFlow: Flow<List<DiscoveredBluetoothDevice>> = discoveryState.map { state ->
        val combined = LinkedHashMap<String, DiscoveredBluetoothDevice>()
        state.pairedDevices.forEach { combined[it.address] = it }
        state.discoveredDevices.forEach { combined.putIfAbsent(it.address, it) }
        BluetoothThermalPrinterService.sortDevices(combined.values)
    }

    /**
     * Emits only paired and nearby devices identified as likely thermal printers (by Bluetooth
     * imaging class or common thermal printer brand/model naming).
     */
    val nearbyThermalPrintersFlow: Flow<List<DiscoveredBluetoothDevice>> =
        nearbyPrintersFlow.map { devices -> devices.filter { it.isLikelyPrinter } }

    companion object {
        val SPP_UUID: UUID = BluetoothThermalPrinterService.SPP_UUID
        private const val WRITE_CHUNK_BYTES = 512
        private const val WRITE_CHUNK_DELAY_MS = 18L

        fun requiredPermissions(): Array<String> = BluetoothThermalPrinterService.requiredPermissions()

        /**
         * Formats a credit or debt (Hutang Piutang) payment transaction into a column-aligned,
         * ASCII-safe receipt string ready for 58mm (32-col) or 80mm (48-col) thermal printing
         * or plain-text sharing.
         */
        fun formatTransactionReceiptString(
            entry: CashflowEntry,
            profile: UserProfile?,
            relatedCredit: CreditContract? = null,
            nextDueDateMillis: Long = entry.nextDueDateMillis,
            paperWidth: PrinterPaperWidth = PrinterPaperWidth.MM_58,
            receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
        ): String {
            val maxCols = paperWidth.columns
            val isDebt = ThermalReceiptFormatter.isHutangReceipt(entry, relatedCredit)
            val dividerChar = when (receiptPrefs.dividerStyle) {
                ReceiptDividerStyle.DASHED -> "-"
                ReceiptDividerStyle.SOLID -> "_"
                ReceiptDividerStyle.DOUBLE -> "="
            }
            val divider = dividerChar.repeat(maxCols)
            val doubleDivider = "=".repeat(maxCols)

            val storeName = profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
            val storePhone = profile?.storePhone.orEmpty()
            val storeAddr = profile?.storeAddress.orEmpty()

            val sb = StringBuilder()

            fun appendCentered(raw: String) {
                ThermalReceiptFormatter.wrapLines(raw, maxCols).forEach { line ->
                    val pad = ((maxCols - line.length) / 2).coerceAtLeast(0)
                    sb.appendLine(" ".repeat(pad) + line)
                }
            }

            fun appendWrapped(raw: String) {
                ThermalReceiptFormatter.wrapLines(raw, maxCols).forEach { line ->
                    sb.appendLine(line)
                }
            }

            fun appendTwoCol(left: String, right: String) {
                ThermalReceiptFormatter.formatTwoColumn(left, right, maxCols).forEach { line ->
                    sb.appendLine(line)
                }
            }

            // Header
            sb.appendLine(doubleDivider)
            appendCentered(storeName.uppercase())
            if (receiptPrefs.showStoreContact) {
                if (storePhone.isNotBlank()) appendCentered("Telp: $storePhone")
                if (storeAddr.isNotBlank()) appendCentered(storeAddr)
            }
            appendCentered(if (isDebt) "KWITANSI HUTANG PIUTANG" else "KWITANSI KREDIT")
            sb.appendLine(doubleDivider)

            // Transaction Metadata
            if (receiptPrefs.showReceiptNumber) {
                appendTwoCol("No. Struk:", entry.receiptNumber)
            }
            appendTwoCol("Tanggal:", FormatUtils.formatDateTime(entry.paidAtMillis))
            val kindLabel = when {
                isDebt && entry.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
                isDebt && entry.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal"
                else -> entry.entryTypeEnum().labelId
            }
            appendTwoCol("Jenis:", kindLabel)
            if (receiptPrefs.showCustomerName && entry.customerName.isNotBlank()) {
                appendTwoCol(if (isDebt) "Debitur:" else "Pelanggan:", entry.customerName)
            }
            if (entry.productName.isNotBlank()) {
                appendWrapped("${if (isDebt) "Pinjaman" else "Barang"}: ${entry.productName}")
            }
            if (entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.totalInstallments > 0) {
                appendTwoCol(
                    if (isDebt) "Angsuran:" else "Cicilan:",
                    "Ke-${entry.installmentNumber} / ${entry.totalInstallments}"
                )
            }
            appendTwoCol("Metode:", entry.paymentMethodEnum().labelId)
            if (receiptPrefs.showOfficerName && entry.recordedByName.isNotBlank()) {
                appendTwoCol("Petugas:", entry.recordedByName)
            }

            // Credit / Debt Contract Breakdown
            if (receiptPrefs.showBillingDetail && entry.creditId.isNotBlank() && relatedCredit != null) {
                val totalPaidSoFar = (relatedCredit.totalPrice - entry.remainingAfterPayment)
                    .coerceIn(0L, relatedCredit.totalPrice)
                sb.appendLine(divider)
                appendWrapped(if (isDebt) "DETAIL TAGIHAN HUTANG" else "DETAIL TAGIHAN KREDIT")
                appendTwoCol(
                    if (isDebt) "Total Pinjam:" else "Total Kredit:",
                    FormatUtils.formatRupiah(relatedCredit.totalPrice)
                )
                if (relatedCredit.downPayment > 0L) {
                    appendTwoCol(
                        if (isDebt) "Bayar Awal:" else "Uang Muka/DP:",
                        FormatUtils.formatRupiah(relatedCredit.downPayment)
                    )
                }
                appendTwoCol(
                    if (isDebt) "Pokok Piutang:" else "Pokok Kredit:",
                    FormatUtils.formatRupiah(relatedCredit.principalFinanced)
                )
                appendTwoCol(
                    "Angsuran:",
                    "${FormatUtils.formatRupiah(relatedCredit.installmentAmount)}/${relatedCredit.frequencyEnum().unitLabel}"
                )
                appendTwoCol("Total Masuk:", FormatUtils.formatRupiah(totalPaidSoFar))
            }

            // Payment & Remaining Balance Summary
            sb.appendLine(divider)
            appendTwoCol("DIBAYAR:", FormatUtils.formatRupiah(entry.amount))
            if (entry.creditId.isNotBlank()) {
                val isPaidOff = entry.remainingAfterPayment == 0L
                if (receiptPrefs.showRemainingBalance) {
                    val balanceText = if (isPaidOff) "LUNAS (Rp 0)" else FormatUtils.formatRupiah(entry.remainingAfterPayment)
                    appendTwoCol(if (isDebt) "SISA HUTANG:" else "SISA SALDO:", balanceText)
                    if (entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.totalInstallments > 0) {
                        val remainingCount = (entry.totalInstallments - entry.installmentNumber).coerceAtLeast(0L)
                        appendTwoCol(
                            if (isDebt) "SISA ANGSUR:" else "SISA TENOR:",
                            if (isPaidOff) "0x (Lunas)" else "${remainingCount}x lagi"
                        )
                    }
                }
                if (receiptPrefs.showDueDate) {
                    val dueText = when {
                        isPaidOff -> "Lunas"
                        nextDueDateMillis > 0L -> FormatUtils.formatDate(nextDueDateMillis)
                        else -> "-"
                    }
                    appendTwoCol("Tagihan Berikutnya:", dueText)
                }
            }

            val resolvedNote = ThermalReceiptFormatter.resolveReceiptNoteDisplay(entry, relatedCredit)
            if (receiptPrefs.showNotes && resolvedNote.isNotBlank()) {
                sb.appendLine(divider)
                appendWrapped("Catatan: $resolvedNote")
            }

            sb.appendLine(doubleDivider)
            if (receiptPrefs.showFooterNote) {
                val footer = profile?.receiptFooterNote?.takeIf { it.isNotBlank() }
                    ?: "Simpan struk ini sebagai bukti sah"
                appendCentered("Terima Kasih")
                appendCentered(footer)
            }

            return sb.toString().trimEnd()
        }

        /**
         * Wraps a formatted receipt text string into an ESC/POS byte stream ready for transmission
         * over a thermal printer Bluetooth RFCOMM socket.
         */
        fun formatReceiptStringToEscPosBytes(
            receiptText: String,
            autoCutPaper: Boolean = false,
            feedLines: Int = 4
        ): ByteArray {
            val out = ByteArrayOutputStream()
            // ESC @ Initialize printer
            out.write(byteArrayOf(0x1B, 0x40))
            // ESC a 0 Left alignment (centering already applied in string)
            out.write(byteArrayOf(0x1B, 0x61, 0x00))
            val sanitizedLines = receiptText
                .replace("\r\n", "\n")
                .split("\n")
            sanitizedLines.forEach { rawLine ->
                out.write((ThermalReceiptFormatter.sanitizeAscii(rawLine) + "\n").toByteArray(Charsets.US_ASCII))
            }
            // ESC d n Feed lines
            out.write(byteArrayOf(0x1B, 0x64, feedLines.coerceIn(1, 8).toByte()))
            if (autoCutPaper) {
                // GS V 66 0 Partial cut
                out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
            }
            return out.toByteArray()
        }
    }

    fun hasBluetoothPermissions(): Boolean = discoveryService.hasPermissions()

    fun isBluetoothSupported(): Boolean = discoveryService.isBluetoothSupported()

    fun isBluetoothEnabled(): Boolean = discoveryService.isBluetoothEnabled()

    fun createEnableBluetoothIntent(): Intent = discoveryService.createEnableBluetoothIntent()

    fun refreshPairedPrinters(): Result<List<DiscoveredBluetoothDevice>> =
        discoveryService.refreshPairedDevices()

    fun startDiscovery(): Result<Unit> = discoveryService.startDiscovery()

    fun stopDiscovery() = discoveryService.stopDiscovery()

    fun pairPrinter(address: String): Result<Unit> = discoveryService.pairDevice(address)

    fun isConnected(address: String? = null): Boolean {
        val sock = activeSocket ?: return false
        if (!sock.isConnected) return false
        if (address == null) return true
        return connectedPrinter?.address.equals(address, ignoreCase = true)
    }

    /**
     * Establishes an RFCOMM SPP Bluetooth connection to the specified thermal printer MAC address.
     * Reuses the existing connection if already connected to the same printer.
     */
    @SuppressLint("MissingPermission")
    suspend fun connect(
        printerAddress: String,
        deviceName: String? = null
    ): Result<BluetoothPrinterInfo> = connectionMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!hasBluetoothPermissions()) {
                val msg = "Izin Bluetooth belum diberikan."
                _connectionState.value = PrinterConnectionState.Error(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val adapter = getBluetoothAdapter()
            if (adapter == null) {
                val msg = "Adapter Bluetooth tidak ditemukan pada perangkat ini."
                _connectionState.value = PrinterConnectionState.Error(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
            if (!adapter.isEnabled) {
                val msg = "Bluetooth sedang mati. Nyalakan Bluetooth terlebih dahulu."
                _connectionState.value = PrinterConnectionState.Error(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            // Reuse existing active connection if targeting the same device
            val existing = connectedPrinter
            if (activeSocket?.isConnected == true &&
                existing != null &&
                existing.address.equals(printerAddress, ignoreCase = true)
            ) {
                _connectionState.value = PrinterConnectionState.Connected(existing)
                return@withContext Result.success(existing)
            }

            // Close any previous socket before connecting to a new printer
            closeActiveSocketLocked()

            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(printerAddress)
            } catch (_: Exception) {
                val msg = "Alamat MAC printer tidak valid."
                _connectionState.value = PrinterConnectionState.Error(msg)
                return@withContext Result.failure(IllegalArgumentException(msg))
            }

            // Always cancel active discovery before RFCOMM connect
            discoveryService.stopDiscovery()

            val resolvedName = deviceName?.takeIf { it.isNotBlank() }
                ?: runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: "Printer Thermal"

            _connectionState.value = PrinterConnectionState.Connecting(resolvedName, printerAddress)

            try {
                val socket = openRfcommSocketWithFallback(device)
                val info = BluetoothPrinterInfo(name = resolvedName, address = printerAddress)
                activeSocket = socket
                connectedPrinter = info
                _connectionState.value = PrinterConnectionState.Connected(info)
                Result.success(info)
            } catch (e: Exception) {
                val msg = "Gagal terhubung ke $resolvedName: ${e.localizedMessage ?: "Pastikan printer menyala dan dalam jangkauan"}"
                _connectionState.value = PrinterConnectionState.Error(msg)
                Result.failure(IllegalStateException(msg))
            }
        }
    }

    /**
     * Cleanly closes the active Bluetooth thermal printer socket connection.
     */
    suspend fun disconnect() = connectionMutex.withLock {
        withContext(Dispatchers.IO) {
            closeActiveSocketLocked()
            _connectionState.value = PrinterConnectionState.Disconnected
        }
    }

    /**
     * Prints a formatted credit/debt transaction receipt using ESC/POS styling over the active
     * Bluetooth connection (automatically connecting to [printerAddress] if needed).
     */
    suspend fun printTransactionReceipt(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        printerAddress: String? = null,
        deviceName: String? = null,
        options: ThermalFormatOptions = ThermalFormatOptions()
    ): Result<Unit> {
        val payload = ThermalReceiptFormatter.buildEscPosReceipt(
            entry = entry,
            profile = profile,
            relatedCredit = relatedCredit,
            nextDueDateMillis = nextDueDateMillis,
            options = options
        )
        return writeEscPosPayload(
            payload = payload,
            printerAddress = printerAddress,
            deviceName = deviceName
        )
    }

    /**
     * Prints a thermal printer alignment and status test page.
     */
    suspend fun printTestPage(
        profile: UserProfile?,
        printerAddress: String? = null,
        deviceName: String? = null,
        options: ThermalFormatOptions = ThermalFormatOptions()
    ): Result<Unit> {
        val payload = ThermalReceiptFormatter.buildEscPosTestPage(
            profile = profile,
            options = options
        )
        return writeEscPosPayload(
            payload = payload,
            printerAddress = printerAddress,
            deviceName = deviceName
        )
    }

    /**
     * Writes raw ESC/POS bytes using the active Bluetooth socket if connected to the requested
     * printer, otherwise connects (with automatic one-time reconnect retry if the socket dropped).
     */
    @SuppressLint("MissingPermission")
    suspend fun writeEscPosPayload(
        payload: ByteArray,
        printerAddress: String? = null,
        deviceName: String? = null
    ): Result<Unit> = connectionMutex.withLock {
        withContext(Dispatchers.IO) {
            val targetAddress = printerAddress ?: connectedPrinter?.address
                ?: return@withContext Result.failure(
                    IllegalStateException("Belum ada printer Bluetooth yang dipilih atau terhubung.")
                )

            if (!hasBluetoothPermissions()) {
                return@withContext Result.failure(IllegalStateException("Izin Bluetooth belum diberikan."))
            }
            val adapter = getBluetoothAdapter()
                ?: return@withContext Result.failure(IllegalStateException("Adapter Bluetooth tidak ditemukan."))
            if (!adapter.isEnabled) {
                return@withContext Result.failure(IllegalStateException("Bluetooth sedang mati. Nyalakan Bluetooth terlebih dahulu."))
            }

            // Ensure socket is connected to targetAddress
            var socket = activeSocket
            val currentInfo = connectedPrinter
            if (socket == null ||
                !socket.isConnected ||
                currentInfo == null ||
                !currentInfo.address.equals(targetAddress, ignoreCase = true)
            ) {
                closeActiveSocketLocked()
                val device = try {
                    adapter.getRemoteDevice(targetAddress)
                } catch (_: Exception) {
                    return@withContext Result.failure(IllegalArgumentException("Alamat MAC printer tidak valid."))
                }
                discoveryService.stopDiscovery()
                val resolvedName = deviceName?.takeIf { it.isNotBlank() }
                    ?: runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Printer Thermal"
                _connectionState.value = PrinterConnectionState.Connecting(resolvedName, targetAddress)
                socket = try {
                    openRfcommSocketWithFallback(device).also { opened ->
                        val info = BluetoothPrinterInfo(resolvedName, targetAddress)
                        activeSocket = opened
                        connectedPrinter = info
                        _connectionState.value = PrinterConnectionState.Connected(info)
                    }
                } catch (e: Exception) {
                    val msg = "Gagal terhubung ke printer: ${e.localizedMessage ?: "Pastikan printer menyala"}"
                    _connectionState.value = PrinterConnectionState.Error(msg)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
            }

            try {
                streamChunks(socket, payload)
                Result.success(Unit)
            } catch (writeErr: Exception) {
                // Retry once with a fresh RFCOMM socket in case the printer closed the idle link
                closeActiveSocketLocked()
                try {
                    val device = adapter.getRemoteDevice(targetAddress)
                    val freshSocket = openRfcommSocketWithFallback(device)
                    val resolvedName = deviceName?.takeIf { it.isNotBlank() }
                        ?: runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: "Printer Thermal"
                    activeSocket = freshSocket
                    connectedPrinter = BluetoothPrinterInfo(resolvedName, targetAddress)
                    _connectionState.value = PrinterConnectionState.Connected(connectedPrinter!!)
                    streamChunks(freshSocket, payload)
                    Result.success(Unit)
                } catch (_: Exception) {
                    closeActiveSocketLocked()
                    val msg = "Gagal mencetak ke printer: ${writeErr.localizedMessage ?: "Koneksi terputus"}"
                    _connectionState.value = PrinterConnectionState.Error(msg)
                    Result.failure(IllegalStateException(msg))
                }
            }
        }
    }

    /**
     * Releases discovery receiver and closes any open Bluetooth printer connection.
     */
    fun release() {
        discoveryService.release()
        closeActiveSocketLocked()
        _connectionState.value = PrinterConnectionState.Disconnected
    }

    private suspend fun streamChunks(socket: BluetoothSocket, payload: ByteArray) {
        val out = socket.outputStream
        var offset = 0
        while (offset < payload.size) {
            coroutineContext.ensureActive()
            val len = (payload.size - offset).coerceAtMost(WRITE_CHUNK_BYTES)
            out.write(payload, offset, len)
            out.flush()
            offset += len
            if (offset < payload.size) {
                delay(WRITE_CHUNK_DELAY_MS)
            }
        }
        delay(100L)
    }

    private fun closeActiveSocketLocked() {
        runCatching { activeSocket?.close() }
        activeSocket = null
        connectedPrinter = null
    }

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    private fun openRfcommSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
        val secureSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        return try {
            if (Thread.currentThread().isInterrupted) {
                throw CancellationException("Bluetooth connect interrupted")
            }
            secureSocket.connect()
            secureSocket
        } catch (primaryErr: Exception) {
            runCatching { secureSocket.close() }
            if (primaryErr is CancellationException || Thread.currentThread().isInterrupted) {
                throw primaryErr
            }
            val insecureSocket = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            try {
                insecureSocket.connect()
                insecureSocket
            } catch (_: Exception) {
                runCatching { insecureSocket.close() }
                throw primaryErr
            }
        }
    }
}
