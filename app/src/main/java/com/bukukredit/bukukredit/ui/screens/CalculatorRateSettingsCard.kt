package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.util.MasterSecurityPreferences

/**
 * Pengaturan Bunga Kalkulator (Harian / Mingguan / Bulanan) khusus Super User di menu Akun.
 * Perubahan tarif bunga masuk ke Proteksi Transaksi Sensitif sehingga langsung terbaca
 * dan dilindungi oleh PIN Keamanan 6 Digit (PIN AI) & Biometrik.
 */
@Composable
fun CalculatorRateSettingsCard(
    calculatorRates: CalculatorRatePreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    onSaveCalculatorRates: (updated: CalculatorRatePreferences, onDone: () -> Unit) -> Unit
) {
    var showRateEditorPopup by remember { mutableStateOf(false) }

    val dailyLabel = CalculatorRatePreferences.formatRateNumber(calculatorRates.dailyPercentPerDay)
    val weeklyLabel = CalculatorRatePreferences.formatRateNumber(calculatorRates.weeklyPercentPer7Days)
    val monthlyLabel = CalculatorRatePreferences.formatRateNumber(calculatorRates.monthlyPercentPer30Days)

    val isAiPinActive = masterSecurityPrefs.pinEnabled &&
        masterSecurityPrefs.pinHash.isNotBlank() &&
        masterSecurityPrefs.requirePinForSensitiveActions

    CollapsibleSettingsDropdownCard(
        title = "Pengaturan Bunga Kalkulator",
        subtitle = "Harian $dailyLabel% • Mingguan $weeklyLabel% • Bulanan $monthlyLabel%",
        icon = Icons.Rounded.Calculate,
        badgeText = if (isAiPinActive) "PIN Sensitif Aktif" else "Transaksi Sensitif",
        badgeContainerColor = if (isAiPinActive) {
            LedgerTokens.InflowGreen.copy(alpha = 0.14f)
        } else {
            LedgerTokens.DueSoonAmber.copy(alpha = 0.16f)
        },
        badgeContentColor = if (isAiPinActive) {
            LedgerTokens.InflowGreen
        } else {
            LedgerTokens.DueSoonAmber
        },
        headerTestTag = "settings_dropdown_calculator_rates"
    ) {
        // Ringkasan tarif bunga terkunci saat ini
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockedRateMiniPill(
                label = "Harian",
                value = "$dailyLabel%",
                unit = "per 1 hari",
                modifier = Modifier.weight(1f)
            )
            LockedRateMiniPill(
                label = "Mingguan",
                value = "$weeklyLabel%",
                unit = "per 7 hari",
                modifier = Modifier.weight(1f)
            )
            LockedRateMiniPill(
                label = "Bulanan",
                value = "$monthlyLabel%",
                unit = "per 30 hari",
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            color = if (isAiPinActive) {
                LedgerTokens.InflowGreen.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
            },
            border = if (isAiPinActive) {
                BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.35f))
            } else null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isAiPinActive) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isAiPinActive) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isAiPinActive) {
                        "Bunga di Kalkulator terkunci. Perubahan bunga masuk Proteksi Transaksi Sensitif dan otomatis meminta PIN Keamanan 6 Digit (PIN AI)."
                    } else {
                        "Bunga di Kalkulator terkunci. Aktifkan PIN Keamanan 6 Digit di menu Keamanan AI agar perubahan bunga otomatis meminta verifikasi PIN AI."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Button(
            onClick = { showRateEditorPopup = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_calc_rate_editor_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Atur Bunga Harian, Mingguan & Bulanan",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showRateEditorPopup) {
        CalculatorRateEditorDialog(
            calculatorRates = calculatorRates,
            isAiPinActive = isAiPinActive,
            onSaveRates = { updated ->
                onSaveCalculatorRates(updated) {
                    showRateEditorPopup = false
                }
            },
            onDismiss = { showRateEditorPopup = false }
        )
    }
}

@Composable
private fun LockedRateMiniPill(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CalculatorRateEditorDialog(
    calculatorRates: CalculatorRatePreferences,
    isAiPinActive: Boolean,
    onSaveRates: (CalculatorRatePreferences) -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    var dailyText by remember(calculatorRates.dailyPercentPerDay) {
        mutableStateOf(CalculatorRatePreferences.formatRateNumber(calculatorRates.dailyPercentPerDay))
    }
    var weeklyText by remember(calculatorRates.weeklyPercentPer7Days) {
        mutableStateOf(CalculatorRatePreferences.formatRateNumber(calculatorRates.weeklyPercentPer7Days))
    }
    var monthlyText by remember(calculatorRates.monthlyPercentPer30Days) {
        mutableStateOf(CalculatorRatePreferences.formatRateNumber(calculatorRates.monthlyPercentPer30Days))
    }
    var rateError by remember { mutableStateOf<String?>(null) }

    fun sanitizeDecimal(raw: String): String {
        val sb = StringBuilder()
        var hasSep = false
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if ((ch == '.' || ch == ',') && !hasSep) {
                sb.append('.')
                hasSep = true
            }
            if (sb.length >= 6) break
        }
        return sb.toString()
    }

    fun parseRate(raw: String): Double? {
        if (raw.isBlank()) return 0.0
        return raw.replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..500.0 }
    }

    val dialogProperties = remember(isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            usePlatformDefaultWidth = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = dialogProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 520.dp)
                .imePadding()
                .testTag("calc_rate_editor_popup"),
            cornerRadiusDp = baseCorner,
            shape = RoundedCornerShape(baseCorner)
        ) {
            val scheme = MaterialTheme.colorScheme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
            ) {
                // === FIXED HEADER ===
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Atur Bunga Kalkulator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAiPinActive) {
                                    "Dilindungi PIN Transaksi Sensitif (6 Digit)"
                                } else {
                                    "Tarif Harian, Mingguan & Bulanan"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_calc_rate_editor_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup pengaturan bunga",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // === SCROLLABLE BODY ===
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isAiPinActive) {
                        Surface(
                            color = LedgerTokens.InflowGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = LedgerTokens.InflowGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Proteksi Transaksi Sensitif aktif: saat menekan Simpan, sistem akan meminta PIN Keamanan 6 Digit (PIN AI).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = dailyText,
                        onValueChange = { raw ->
                            dailyText = sanitizeDecimal(raw)
                            rateError = null
                        },
                        label = { Text("Bunga Harian (% per 1 hari)") },
                        suffix = { Text("% / 1 hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_settings_daily_rate_input")
                    )

                    OutlinedTextField(
                        value = weeklyText,
                        onValueChange = { raw ->
                            weeklyText = sanitizeDecimal(raw)
                            rateError = null
                        },
                        label = { Text("Bunga Mingguan (% per 7 hari)") },
                        suffix = { Text("% / 7 hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_settings_weekly_rate_input")
                    )

                    OutlinedTextField(
                        value = monthlyText,
                        onValueChange = { raw ->
                            monthlyText = sanitizeDecimal(raw)
                            rateError = null
                        },
                        label = { Text("Bunga Bulanan (% per 30 hari)") },
                        suffix = { Text("% / 30 hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_settings_monthly_rate_input")
                    )

                    // Simulasi cepat contoh Rp 1.000.000
                    val previewDaily = parseRate(dailyText) ?: 0.0
                    val previewWeekly = parseRate(weeklyText) ?: 0.0
                    val previewMonthly = parseRate(monthlyText) ?: 0.0
                    val qDaily = calculateCreditQuote(
                        1_000_000L, 0L, previewDaily, 30L,
                        InstallmentFrequency.DAILY, calculatorRates.marginBasis, calculatorRates.roundToThousand
                    )
                    val qWeekly = calculateCreditQuote(
                        1_000_000L, 0L, previewWeekly, 12L,
                        InstallmentFrequency.WEEKLY, calculatorRates.marginBasis, calculatorRates.roundToThousand
                    )
                    val qMonthly = calculateCreditQuote(
                        1_000_000L, 0L, previewMonthly, 6L,
                        InstallmentFrequency.MONTHLY, calculatorRates.marginBasis, calculatorRates.roundToThousand
                    )

                    Surface(
                        color = scheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Simulasi Contoh (Pokok Rp 1.000.000)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Harian 30x: ${FormatUtils.formatRupiah(qDaily.perInstallment)}/hr (Total ${FormatUtils.formatRupiah(qDaily.totalCreditPrice)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Mingguan 12x: ${FormatUtils.formatRupiah(qWeekly.perInstallment)}/mgg (Total ${FormatUtils.formatRupiah(qWeekly.totalCreditPrice)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Bulanan 6x: ${FormatUtils.formatRupiah(qMonthly.perInstallment)}/bln (Total ${FormatUtils.formatRupiah(qMonthly.totalCreditPrice)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!rateError.isNullOrBlank()) {
                        Surface(
                            color = scheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rateError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.08f),
                                    scheme.primary.copy(alpha = 0.34f),
                                    scheme.tertiary.copy(alpha = 0.30f),
                                    scheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.height(10.dp))

                // === PINNED BOTTOM FOOTER ===
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                    ) {
                        Text("Batal", maxLines = 1)
                    }

                    Button(
                        onClick = {
                            val d = parseRate(dailyText)
                            val w = parseRate(weeklyText)
                            val m = parseRate(monthlyText)
                            if (d == null || w == null || m == null) {
                                rateError = "Persentase bunga harus berupa angka 0 s/d 500."
                            } else {
                                rateError = null
                                onSaveRates(
                                    calculatorRates.copy(
                                        dailyPercentPerDay = d,
                                        weeklyPercentPer7Days = w,
                                        monthlyPercentPer30Days = m
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("save_calc_rates_button")
                    ) {
                        Icon(
                            imageVector = if (isAiPinActive) Icons.Rounded.Lock else Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAiPinActive) "Simpan (PIN AI)" else "Simpan Bunga",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
