package com.bukukredit.bukukredit.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.bukukredit.bukukredit.service.BluetoothPrinterManager

enum class DevicePermissionGroup(
    val titleId: String,
    val descriptionId: String
) {
    NOTIFICATIONS(
        titleId = "Notifikasi & Pengingat",
        descriptionId = "Pengingat jatuh tempo harian, pendaftaran & chat Super User"
    ),
    CAMERA(
        titleId = "Kamera Perangkat",
        descriptionId = "Foto wajah, KTP, barang kredit & serah terima langsung"
    ),
    BLUETOOTH(
        titleId = "Printer Thermal Bluetooth",
        descriptionId = "Cari, sambungkan & cetak kwitansi struk Bluetooth otomatis"
    ),
    NETWORK_AND_BACKGROUND(
        titleId = "Jaringan, Getar & Jadwal Latar",
        descriptionId = "Sinkron cloud otomatis, deteksi offline/online & pengingat pasca-restart"
    ),
    MEDIA_AND_BACKUP(
        titleId = "Galeri & Penyimpanan Backup",
        descriptionId = "Photo Picker & folder backup aman (tanpa izin penyimpanan berlebih)"
    )
}

data class DevicePermissionStatusItem(
    val group: DevicePermissionGroup,
    val granted: Boolean,
    val requiresRuntimeRequest: Boolean,
    val runtimePermissions: List<String> = emptyList()
)

data class DevicePermissionSummary(
    val items: List<DevicePermissionStatusItem>
) {
    val missingRuntimePermissions: List<String>
        get() = items
            .filter { it.requiresRuntimeRequest && !it.granted }
            .flatMap { it.runtimePermissions }
            .distinct()

    val missingGroupsCount: Int
        get() = items.count { it.requiresRuntimeRequest && !it.granted }

    val allRuntimeGranted: Boolean
        get() = missingRuntimePermissions.isEmpty()
}

object DevicePermissionHelper {

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasBluetoothPermissions(context: Context): Boolean {
        return BluetoothPrinterManager.requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun notificationRuntimePermissions(): List<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }
    }

    fun bluetoothRuntimePermissions(): List<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyList()
        }
    }

    fun cameraRuntimePermissions(): List<String> = listOf(Manifest.permission.CAMERA)

    @Volatile
    private var cachedSummary: DevicePermissionSummary? = null

    @Volatile
    private var cachedAtMillis: Long = 0L

    fun inspectAll(context: Context, forceRefresh: Boolean = false): DevicePermissionSummary {
        val now = System.currentTimeMillis()
        val existing = cachedSummary
        if (!forceRefresh && existing != null && (now - cachedAtMillis) < 2500L) {
            return existing
        }
        val notifPerms = notificationRuntimePermissions()
        val btPerms = bluetoothRuntimePermissions()
        val camPerms = cameraRuntimePermissions()

        val items = listOf(
            DevicePermissionStatusItem(
                group = DevicePermissionGroup.NOTIFICATIONS,
                granted = hasNotificationPermission(context),
                requiresRuntimeRequest = notifPerms.isNotEmpty(),
                runtimePermissions = notifPerms
            ),
            DevicePermissionStatusItem(
                group = DevicePermissionGroup.CAMERA,
                granted = hasCameraPermission(context),
                requiresRuntimeRequest = true,
                runtimePermissions = camPerms
            ),
            DevicePermissionStatusItem(
                group = DevicePermissionGroup.BLUETOOTH,
                granted = hasBluetoothPermissions(context),
                requiresRuntimeRequest = btPerms.isNotEmpty(),
                runtimePermissions = btPerms
            ),
            DevicePermissionStatusItem(
                group = DevicePermissionGroup.NETWORK_AND_BACKGROUND,
                granted = true,
                requiresRuntimeRequest = false
            ),
            DevicePermissionStatusItem(
                group = DevicePermissionGroup.MEDIA_AND_BACKUP,
                granted = true,
                requiresRuntimeRequest = false
            )
        )
        val summary = DevicePermissionSummary(items)
        cachedSummary = summary
        cachedAtMillis = now
        return summary
    }

    fun buildAppSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
