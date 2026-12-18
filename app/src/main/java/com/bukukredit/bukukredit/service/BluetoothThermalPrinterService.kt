package com.bukukredit.bukukredit.service

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Represents a Bluetooth device found either in the bonded (paired) list or via active
 * BluetoothAdapter discovery.
 */
data class DiscoveredBluetoothDevice(
    val name: String,
    val address: String,
    val isBonded: Boolean,
    val isLikelyPrinter: Boolean = false,
    val rssi: Int? = null,
    val bondState: Int = if (isBonded) BluetoothDevice.BOND_BONDED else BluetoothDevice.BOND_NONE
) {
    fun toPrinterInfo(): BluetoothPrinterInfo = BluetoothPrinterInfo(name = name, address = address)

    val signalStrengthLabel: String?
        get() = when (val value = rssi) {
            null -> null
            in -60..0 -> "Sinyal Kuat ($value dBm)"
            in -80..-61 -> "Sinyal Sedang ($value dBm)"
            else -> "Sinyal Lemah ($value dBm)"
        }
}

/**
 * Snapshot of the Bluetooth adapter status and discovered/paired devices.
 */
data class BluetoothDiscoveryState(
    val isBluetoothSupported: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val isDiscovering: Boolean = false,
    val pairedDevices: List<DiscoveredBluetoothDevice> = emptyList(),
    val discoveredDevices: List<DiscoveredBluetoothDevice> = emptyList(),
    val bondingAddress: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface BluetoothPrintJobState {
    data object Idle : BluetoothPrintJobState
    data class Connecting(val deviceName: String) : BluetoothPrintJobState
    data class Printing(val deviceName: String) : BluetoothPrintJobState
    data class Success(val deviceName: String, val completedAtMillis: Long) : BluetoothPrintJobState
    data class Error(val message: String) : BluetoothPrintJobState
}

/**
 * Dedicated Android Bluetooth discovery, pairing, and RFCOMM thermal printing service.
 *
 * Utilizes modern Android 12+ Bluetooth permissions (`BLUETOOTH_SCAN` with `neverForLocation`
 * and `BLUETOOTH_CONNECT`) as well as legacy `BLUETOOTH` / `BLUETOOTH_ADMIN` on API <= 30.
 */
class BluetoothThermalPrinterService(context: Context) {

    private val appContext: Context = context.applicationContext
    private val printMutex = Mutex()
    private val discoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var discoveryTimeoutJob: Job? = null
    private var receiverRegistered = false

    private val _discoveryState = MutableStateFlow(BluetoothDiscoveryState())
    val discoveryState: StateFlow<BluetoothDiscoveryState> = _discoveryState.asStateFlow()

    private val _printJobState = MutableStateFlow<BluetoothPrintJobState>(BluetoothPrintJobState.Idle)
    val printJobState: StateFlow<BluetoothPrintJobState> = _printJobState.asStateFlow()

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val CHUNK_SIZE_BYTES = 512
        private const val CHUNK_DELAY_MS = 18L
        private const val DISCOVERY_AUTO_STOP_MS = 20_000L

        private val THERMAL_PRINTER_KEYWORDS = listOf(
            "printer", "thermal", "pos", "rpp", "mpt", "mtp", "xp-", "xprinter",
            "bt-", "btp", "epp", "zj-", "kassen", "iware", "vsc", "panda",
            "bluebamboo", "sunmi", "gprint", "star", "epson", "bixolon",
            "rongta", "hoin", "goojprt", "peripage", "niimbot", "pt-", "mt-"
        )

        fun requiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            } else {
                arrayOf(
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN
                )
            }
        }

        fun isLikelyThermalPrinter(deviceName: String?, majorDeviceClass: Int?): Boolean {
            if (majorDeviceClass == BluetoothClass.Device.Major.IMAGING) return true
            val normalized = deviceName?.trim()?.lowercase().orEmpty()
            if (normalized.isEmpty()) return false
            return THERMAL_PRINTER_KEYWORDS.any { normalized.contains(it) }
        }

        fun sortDevices(devices: Collection<DiscoveredBluetoothDevice>): List<DiscoveredBluetoothDevice> {
            return devices.sortedWith(
                compareByDescending<DiscoveredBluetoothDevice> { it.isLikelyPrinter }
                    .thenByDescending { it.isBonded }
                    .thenByDescending { it.rssi ?: Int.MIN_VALUE }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _discoveryState.update {
                        it.copy(
                            isBluetoothEnabled = enabled,
                            isDiscovering = if (!enabled) false else it.isDiscovering,
                            errorMessage = if (!enabled) "Bluetooth dimatikan." else null
                        )
                    }
                    if (enabled && hasPermissions()) {
                        refreshPairedDevices()
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _discoveryState.update {
                        it.copy(
                            isDiscovering = true,
                            errorMessage = null,
                            statusMessage = "Memindai perangkat Bluetooth di sekitar..."
                        )
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    discoveryTimeoutJob?.cancel()
                    discoveryTimeoutJob = null
                    _discoveryState.update { current ->
                        val count = current.discoveredDevices.size
                        current.copy(
                            isDiscovering = false,
                            statusMessage = if (count > 0) {
                                "Pemindaian selesai: $count perangkat baru ditemukan."
                            } else {
                                "Pemindaian selesai."
                            }
                        )
                    }
                }

                BluetoothDevice.ACTION_FOUND -> {
                    if (!hasConnectPermission()) return
                    val device = extractBluetoothDevice(intent) ?: return
                    val address = device.address ?: return
                    val rawName = runCatching { device.name }.getOrNull()
                    val rssiShort = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
                    val rssi = if (rssiShort == Short.MIN_VALUE) null else rssiShort.toInt()
                    val bondState = runCatching { device.bondState }.getOrDefault(BluetoothDevice.BOND_NONE)
                    val isBonded = bondState == BluetoothDevice.BOND_BONDED
                    val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
                    val likelyPrinter = isLikelyThermalPrinter(rawName, majorClass)
                    val displayName = rawName?.takeIf { it.isNotBlank() }
                        ?: if (likelyPrinter) "Printer Thermal ($address)" else "Perangkat Bluetooth ($address)"

                    val discovered = DiscoveredBluetoothDevice(
                        name = displayName,
                        address = address,
                        isBonded = isBonded,
                        isLikelyPrinter = likelyPrinter,
                        rssi = rssi,
                        bondState = bondState
                    )

                    _discoveryState.update { current ->
                        if (isBonded) {
                            val mergedPaired = (current.pairedDevices.filterNot { it.address == address } + discovered)
                            current.copy(pairedDevices = sortDevices(mergedPaired))
                        } else {
                            val mergedNearby = (current.discoveredDevices.filterNot { it.address == address } + discovered)
                            current.copy(discoveredDevices = sortDevices(mergedNearby))
                        }
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    if (!hasConnectPermission()) return
                    val device = extractBluetoothDevice(intent) ?: return
                    val address = device.address ?: return
                    val newState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    when (newState) {
                        BluetoothDevice.BOND_BONDING -> {
                            _discoveryState.update {
                                it.copy(
                                    bondingAddress = address,
                                    statusMessage = "Menyandingkan perangkat..."
                                )
                            }
                        }
                        BluetoothDevice.BOND_BONDED -> {
                            _discoveryState.update { current ->
                                current.copy(
                                    bondingAddress = if (current.bondingAddress == address) null else current.bondingAddress,
                                    discoveredDevices = current.discoveredDevices.filterNot { it.address == address },
                                    statusMessage = "Perangkat berhasil disandingkan."
                                )
                            }
                            refreshPairedDevices()
                        }
                        BluetoothDevice.BOND_NONE -> {
                            _discoveryState.update { current ->
                                current.copy(
                                    bondingAddress = if (current.bondingAddress == address) null else current.bondingAddress,
                                    statusMessage = "Penyandingan dibatalkan atau gagal."
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun hasPermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_ADMIN) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothSupported(): Boolean = getBluetoothAdapter() != null

    fun isBluetoothEnabled(): Boolean = getBluetoothAdapter()?.isEnabled == true

    fun createEnableBluetoothIntent(): Intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices(): Result<List<DiscoveredBluetoothDevice>> {
        val adapter = getBluetoothAdapter()
        if (adapter == null) {
            val msg = "Perangkat ini tidak mendukung Bluetooth."
            _discoveryState.update {
                it.copy(
                    isBluetoothSupported = false,
                    isBluetoothEnabled = false,
                    hasPermissions = hasPermissions(),
                    errorMessage = msg
                )
            }
            return Result.failure(IllegalStateException(msg))
        }

        val permsOk = hasPermissions()
        val enabled = adapter.isEnabled
        if (!permsOk) {
            val msg = "Izin Bluetooth belum diberikan."
            _discoveryState.update {
                it.copy(
                    isBluetoothSupported = true,
                    isBluetoothEnabled = enabled,
                    hasPermissions = false,
                    errorMessage = msg
                )
            }
            return Result.failure(IllegalStateException(msg))
        }
        if (!enabled) {
            val msg = "Bluetooth belum aktif. Nyalakan Bluetooth terlebih dahulu."
            _discoveryState.update {
                it.copy(
                    isBluetoothSupported = true,
                    isBluetoothEnabled = false,
                    hasPermissions = true,
                    pairedDevices = emptyList(),
                    errorMessage = msg
                )
            }
            return Result.failure(IllegalStateException(msg))
        }

        val paired = adapter.bondedDevices.orEmpty().map { device ->
            val rawName = runCatching { device.name }.getOrNull()
            val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
            DiscoveredBluetoothDevice(
                name = rawName?.takeIf { it.isNotBlank() } ?: "Perangkat Bluetooth",
                address = device.address,
                isBonded = true,
                isLikelyPrinter = isLikelyThermalPrinter(rawName, majorClass),
                rssi = null,
                bondState = BluetoothDevice.BOND_BONDED
            )
        }
        val sorted = sortDevices(paired)
        _discoveryState.update {
            it.copy(
                isBluetoothSupported = true,
                isBluetoothEnabled = true,
                hasPermissions = true,
                pairedDevices = sorted,
                errorMessage = null
            )
        }
        return Result.success(sorted)
    }

    private fun ensureReceiverRegistered() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            discoveryReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        receiverRegistered = true
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(): Result<Unit> {
        val pairedRes = refreshPairedDevices()
        if (pairedRes.isFailure) {
            return Result.failure(pairedRes.exceptionOrNull() ?: IllegalStateException("Bluetooth tidak siap."))
        }
        if (!hasScanPermission()) {
            val msg = "Izin pindai Bluetooth (BLUETOOTH_SCAN) belum diberikan."
            _discoveryState.update { it.copy(errorMessage = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        val adapter = getBluetoothAdapter()
            ?: return Result.failure(IllegalStateException("Adapter Bluetooth tidak tersedia."))

        ensureReceiverRegistered()

        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        _discoveryState.update {
            it.copy(
                discoveredDevices = emptyList(),
                errorMessage = null,
                statusMessage = "Memulai pemindaian perangkat Bluetooth..."
            )
        }
        val started = runCatching { adapter.startDiscovery() }.getOrDefault(false)
        return if (started) {
            discoveryTimeoutJob?.cancel()
            discoveryTimeoutJob = discoveryScope.launch {
                delay(DISCOVERY_AUTO_STOP_MS)
                stopDiscovery()
            }
            _discoveryState.update {
                it.copy(
                    isDiscovering = true,
                    statusMessage = "Memindai perangkat Bluetooth di sekitar..."
                )
            }
            Result.success(Unit)
        } else {
            val msg = "Gagal memulai pemindaian Bluetooth. Pastikan Bluetooth aktif."
            _discoveryState.update { it.copy(isDiscovering = false, errorMessage = msg) }
            Result.failure(IllegalStateException(msg))
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        discoveryTimeoutJob?.cancel()
        discoveryTimeoutJob = null
        val adapter = getBluetoothAdapter()
        if (adapter != null && hasScanPermission()) {
            runCatching {
                if (adapter.isDiscovering) adapter.cancelDiscovery()
            }
        }
        _discoveryState.update { it.copy(isDiscovering = false) }
    }

    @SuppressLint("MissingPermission")
    fun pairDevice(address: String): Result<Unit> {
        if (!hasPermissions()) {
            return Result.failure(IllegalStateException("Izin Bluetooth belum diberikan."))
        }
        val adapter = getBluetoothAdapter()
            ?: return Result.failure(IllegalStateException("Adapter Bluetooth tidak ditemukan."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth sedang mati."))
        }
        ensureReceiverRegistered()
        stopDiscovery()

        val device = runCatching { adapter.getRemoteDevice(address) }.getOrElse {
            return Result.failure(IllegalArgumentException("Alamat MAC Bluetooth tidak valid."))
        }
        if (device.bondState == BluetoothDevice.BOND_BONDED) {
            refreshPairedDevices()
            return Result.success(Unit)
        }
        _discoveryState.update {
            it.copy(
                bondingAddress = address,
                statusMessage = "Meminta penyandingan (pairing) Bluetooth..."
            )
        }
        val initiated = runCatching { device.createBond() }.getOrDefault(false)
        return if (initiated) {
            Result.success(Unit)
        } else {
            _discoveryState.update { it.copy(bondingAddress = null) }
            Result.failure(IllegalStateException("Gagal memulai penyandingan. Coba pasangkan via Pengaturan Bluetooth Android."))
        }
    }

    fun release() {
        stopDiscovery()
        discoveryScope.cancel()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(discoveryReceiver) }
            receiverRegistered = false
        }
    }
}
