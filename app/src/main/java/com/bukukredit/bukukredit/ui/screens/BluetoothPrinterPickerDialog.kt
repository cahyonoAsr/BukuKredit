package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.service.BluetoothPrinterInfo
import com.bukukredit.bukukredit.service.BluetoothPrinterManager
import com.bukukredit.bukukredit.service.DiscoveredBluetoothDevice
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily

/**
 * Interactive Material 3 dialog for discovering nearby Bluetooth devices, pairing new thermal
 * printers, enabling Bluetooth, and selecting a printer for ESC/POS receipt printing.
 */
@Composable
fun BluetoothPrinterPickerDialog(
    printerManager: BluetoothPrinterManager,
    selectedAddress: String?,
    onSelect: (BluetoothPrinterInfo) -> Unit,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val discoveryState by printerManager.discoveryState.collectAsStateWithLifecycle()
    var localError by remember { mutableStateOf<String?>(null) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            localError = null
            printerManager.startDiscovery().onFailure { err ->
                localError = err.localizedMessage
            }
        } else {
            localError = "Izin Bluetooth diperlukan untuk memindai dan menyambungkan printer thermal."
        }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (printerManager.isBluetoothEnabled()) {
            localError = null
            printerManager.startDiscovery().onFailure { err ->
                localError = err.localizedMessage
            }
        } else {
            localError = "Bluetooth masih nonaktif."
        }
    }

    LaunchedEffect(Unit) {
        if (printerManager.hasPermissions() && printerManager.isBluetoothEnabled()) {
            printerManager.startDiscovery().onFailure { err ->
                localError = err.localizedMessage
            }
        } else {
            printerManager.refreshPairedDevices()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            printerManager.stopDiscovery()
        }
    }

    AlertDialog(
        onDismissRequest = {
            printerManager.stopDiscovery()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (discoveryState.isDiscovering) {
                        Icons.AutoMirrored.Rounded.BluetoothSearching
                    } else if (discoveryState.isBluetoothEnabled) {
                        Icons.Rounded.Bluetooth
                    } else {
                        Icons.Rounded.BluetoothDisabled
                    },
                    contentDescription = "Status Bluetooth",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Cari Printer Thermal",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Tersanding: ${discoveryState.pairedDevices.size} • Sekitar: ${discoveryState.discoveredDevices.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (discoveryState.isDiscovering) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                // Missing permissions prompt
                if (!discoveryState.hasPermissions) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Izin Bluetooth (Scan & Connect) belum aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = {
                                    btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bt_dialog_grant_permission_button")
                            ) {
                                Text("Berikan Izin Bluetooth")
                            }
                        }
                    }
                } else if (!discoveryState.isBluetoothSupported) {
                    Text(
                        text = "Perangkat ini tidak memiliki adapter Bluetooth.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else if (!discoveryState.isBluetoothEnabled) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Bluetooth sedang nonaktif. Nyalakan untuk memindai printer thermal di sekitar Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Button(
                                onClick = {
                                    enableBtLauncher.launch(printerManager.createEnableBluetoothIntent())
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("bt_dialog_enable_bluetooth_button")
                            ) {
                                Text("Nyalakan Bluetooth")
                            }
                        }
                    }
                } else {
                    // Scan action bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (discoveryState.isDiscovering) {
                            OutlinedButton(
                                onClick = { printerManager.stopDiscovery() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bt_stop_discovery_button")
                            ) {
                                Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hentikan Scan")
                            }
                        } else {
                            Button(
                                onClick = {
                                    localError = null
                                    printerManager.startDiscovery().onFailure { err ->
                                        localError = err.localizedMessage
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bt_start_discovery_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pindai Perangkat")
                            }
                        }
                    }

                    val infoBanner = localError ?: discoveryState.errorMessage ?: discoveryState.statusMessage
                    if (!infoBanner.isNullOrBlank()) {
                        Text(
                            text = infoBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (localError != null || discoveryState.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    val hasAnyDevice = discoveryState.pairedDevices.isNotEmpty() ||
                        discoveryState.discoveredDevices.isNotEmpty()

                    if (!hasAnyDevice && !discoveryState.isDiscovering) {
                        Text(
                            text = "Belum ada printer Bluetooth ditemukan. Pastikan printer thermal Anda menyala lalu tekan \"Pindai Perangkat\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 320.dp)
                                .testTag("bt_discovered_device_list")
                        ) {
                            if (discoveryState.pairedDevices.isNotEmpty()) {
                                item(key = "header_paired") {
                                    Text(
                                        text = "PERANGKAT TERSANDING (PAIRED)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                items(
                                    items = discoveryState.pairedDevices,
                                    key = { "paired_${it.address}" }
                                ) { device ->
                                    BluetoothDeviceListRow(
                                        device = device,
                                        isSelected = device.address == selectedAddress,
                                        isBonding = discoveryState.bondingAddress == device.address,
                                        onClick = {
                                            printerManager.stopDiscovery()
                                            onSelect(device.toPrinterInfo())
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            }

                            if (discoveryState.discoveredDevices.isNotEmpty()) {
                                item(key = "header_nearby") {
                                    Text(
                                        text = "PERANGKAT DITEMUKAN DI SEKITAR",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                                    )
                                }
                                items(
                                    items = discoveryState.discoveredDevices,
                                    key = { "nearby_${it.address}" }
                                ) { device ->
                                    BluetoothDeviceListRow(
                                        device = device,
                                        isSelected = false,
                                        isBonding = discoveryState.bondingAddress == device.address,
                                        onClick = {
                                            printerManager.pairDevice(device.address)
                                                .onSuccess {
                                                    onMessage("Memulai penyandingan dengan ${device.name}. Konfirmasi PIN jika diminta (biasanya 0000 atau 1234).")
                                                }
                                                .onFailure { err ->
                                                    localError = err.localizedMessage
                                                }
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    printerManager.stopDiscovery()
                    onDismiss()
                },
                modifier = Modifier.testTag("bt_dialog_close_button")
            ) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun BluetoothDeviceListRow(
    device: DiscoveredBluetoothDevice,
    isSelected: Boolean,
    isBonding: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = device.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (device.isLikelyPrinter || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (device.isLikelyPrinter) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Thermal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = device.address,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                device.signalStrengthLabel?.let { rssiLabel ->
                    Text(
                        text = rssiLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        leadingContent = {
            Icon(
                imageVector = if (device.isLikelyPrinter) Icons.Rounded.Print else Icons.Rounded.Bluetooth,
                contentDescription = if (device.isLikelyPrinter) "Printer Thermal" else "Perangkat Bluetooth",
                tint = if (isSelected || device.isLikelyPrinter) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        },
        trailingContent = {
            when {
                isBonding -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
                isSelected -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Printer terpilih",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                !device.isBonded -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = "Pasangkan perangkat",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Pasangkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        },
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !isBonding, onClick = onClick)
            .testTag("bt_device_row_${device.address}")
    )
}
