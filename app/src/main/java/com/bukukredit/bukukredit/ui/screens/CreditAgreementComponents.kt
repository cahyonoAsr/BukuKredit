package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.service.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LegalAgreementTemplate(
    val id: String,
    val shortTitle: String,
    val subtitle: String,
    val body: String
)

object CreditAgreementHelper {

    val LEGAL_TEMPLATES: List<LegalAgreementTemplate> = listOf(
        LegalAgreementTemplate(
            id = "FIDUSIA_KUHPERDATA",
            shortTitle = "Jual Beli Kredit (KUHPerdata)",
            subtitle = "Pasal 1320, 1338 & 1457 KUHPerdata + Jaminan Fidusia",
            body = """
                PERJANJIAN JUAL BELI BARANG SECARA KREDIT
                (Berdasarkan Pasal 1320, 1338, dan 1457 KUHPerdata Republik Indonesia)

                Pada hari ini, tanggal {{TANGGAL}}, yang bertanda tangan di bawah ini:
                1. PIHAK PERTAMA (KREDITUR): {{TOKO}}
                2. PIHAK KEDUA (DEBITUR/PELANGGAN): {{PELANGGAN}} | No. KTP: {{NO_KTP}} | No. HP: {{HP_PELANGGAN}} | Alamat: {{ALAMAT_PELANGGAN}}

                Kedua belah pihak secara sadar, tanpa paksaan, dan cakap hukum sepakat mengikatkan diri dalam Perjanjian Jual Beli Kredit dengan ketentuan:

                PASAL 1 — OBJEK & NILAI KREDIT
                - Barang Objek Kredit: {{BARANG}}
                - Harga Kredit Disepakati: {{HARGA_KREDIT}}
                - Uang Muka (DP): {{DP}}
                - Sisa Pokok Pembiayaan: {{POKOK}}
                - Skema Angsuran: {{TENOR}}x {{POLA}} sebesar {{ANGSURAN}} / {{UNIT_POLA}}
                - Jatuh Tempo Pertama: {{JATUH_TEMPO_1}}
                - Jatuh Tempo Akhir (Harus Lunas): {{HARUS_LUNAS}}

                PASAL 2 — HAK KEPEMILIKAN & LARANGAN PEMINDAHTANGANAN
                Selama angsuran belum dilunasi seluruhnya, hak milik yuridis atas barang tetap berada pada PIHAK PERTAMA. PIHAK KEDUA dilarang keras menjual, menggadaikan, menyewakan, atau memindahtangankan barang kepada pihak ketiga tanpa persetujuan tertulis dari PIHAK PERTAMA (Pasal 372 KUHP tentang Penggelapan).

                PASAL 3 — WANPRESTASI & PENYELESAIAN SENGKETA
                Apabila PIHAK KEDUA lalai membayar angsuran sesuai jadwal, PIHAK PERTAMA berhak melakukan penagihan resmi dan/atau penarikan kembali unit secara musyawarah. Apabila tidak tercapai mufakat, kedua pihak memilih domisili hukum tetap di Kepaniteraan Pengadilan Negeri setempat.

                Demikian perjanjian ini dibuat dengan itikad baik, disaksikan oleh para saksi, dan berlaku mengikat secara hukum sejak ditandatangani.
            """.trimIndent()
        ),
        LegalAgreementTemplate(
            id = "ANGSURAN_PENARIKAN",
            shortTitle = "Angsuran & Klausul Penarikan",
            subtitle = "Cocok untuk Elektronik, HP, Furnitur & Kendaraan",
            body = """
                SURAT PERJANJIAN ANGSURAN & KUASA PENARIKAN BARANG

                Pada tanggal {{TANGGAL}}, kami yang bertanda tangan di bawah ini:
                PIHAK PERTAMA: {{TOKO}} (Selaku Penjual / Kreditur)
                PIHAK KEDUA: {{PELANGGAN}}, NIK/KTP: {{NO_KTP}}, HP: {{HP_PELANGGAN}}, Alamat: {{ALAMAT_PELANGGAN}} (Selaku Pembeli / Debitur)

                Menerangkan bahwa PIHAK KEDUA telah menerima secara nyata dan dalam kondisi baik berupa:
                1. Jenis Barang: {{BARANG}}
                2. Total Harga Kredit: {{HARGA_KREDIT}} (DP: {{DP}}, Sisa Pokok: {{POKOK}})
                3. Kewajiban Angsuran: {{ANGSURAN}} setiap {{UNIT_POLA}} selama {{TENOR}}x {{POLA}}, dimulai jatuh tempo {{JATUH_TEMPO_1}}, dan harus lunas selambat-lambatnya pada {{HARUS_LUNAS}}.

                KETENTUAN HUKUM YANG MENGIKAT:
                1. PIHAK KEDUA bertanggung jawab penuh atas pemeliharaan dan keamanan barang sejak serah terima.
                2. Kehilangan atau kerusakan barang tidak menghapus kewajiban pelunasan sisa angsuran.
                3. Apabila PIHAK KEDUA menunggak melampaui 2 (dua) kali jadwal jatuh tempo berturut-turut, maka PIHAK KEDUA memberikan kuasa penuh kepada PIHAK PERTAMA untuk mengamankan/menarik barang objek kredit sebagai penyelesaian kewajiban tanpa tuntutan hukum balik, sesuai ketentuan Pasal 1338 KUHPerdata (Pacta Sunt Servanda).
                4. Surat perjanjian ini sah sebagai alat bukti hukum di wilayah Negara Kesatuan Republik Indonesia.
            """.trimIndent()
        ),
        LegalAgreementTemplate(
            id = "PENGAKUAN_HUTANG_MATERAI",
            shortTitle = "Surat Pengakuan Hutang",
            subtitle = "Kesanggupan Bayar Mutlak Bermaterai (Hukum Perdata RI)",
            body = """
                SURAT PENGAKUAN HUTANG & KESANGGUPAN PEMBAYARAN KREDIT

                Yang bertanda tangan di bawah ini:
                Nama: {{PELANGGAN}}
                Nomor KTP (NIK): {{NO_KTP}}
                Nomor HP/WA: {{HP_PELANGGAN}}
                Alamat Domisili: {{ALAMAT_PELANGGAN}}

                Dengan ini menyatakan dan mengakui secara sah serta mengikat menurut hukum Republik Indonesia bahwa saya benar-benar memiliki kewajiban hutang pembelian kredit kepada {{TOKO}} (PIHAK PERTAMA) dengan rincian:
                - Objek Pembelian: {{BARANG}}
                - Harga Total: {{HARGA_KREDIT}} | Uang Muka: {{DP}}
                - Sisa Hutang Pokok: {{POKOK}}
                - Jadwal Pelunasan: {{TENOR}}x {{POLA}} @ {{ANGSURAN}} per {{UNIT_POLA}} (Jatuh tempo awal: {{JATUH_TEMPO_1}}, Harus lunas: {{HARUS_LUNAS}})

                Saya berjanji melunasi seluruh kewajiban tersebut tepat waktu. Apabila di kemudian hari saya mengingkari janji (wanprestasi), saya bersedia bertanggung jawab secara perdata maupun pidana sesuai hukum yang berlaku di Indonesia, dan surat ini menjadi bukti autentik yang sah di hadapan hukum dengan disaksikan oleh 2 (dua) orang saksi.

                Dibuat pada tanggal {{TANGGAL}} dalam keadaan sehat jasmani dan rohani.
            """.trimIndent()
        ),
        LegalAgreementTemplate(
            id = "HUTANG_PIUTANG_KUHPERDATA",
            shortTitle = "Perjanjian Hutang Piutang (KUHPerdata)",
            subtitle = "Pasal 1754, 1320 & 1338 KUHPerdata • Harian / Mingguan / Bulanan",
            body = """
                SURAT PERJANJIAN HUTANG PIUTANG
                (Berdasarkan Pasal 1754, 1320, dan 1338 KUHPerdata Republik Indonesia)

                Pada hari ini, tanggal {{TANGGAL}}, yang bertanda tangan di bawah ini:
                1. PIHAK PERTAMA (KREDITUR / PEMBERI PINJAMAN): {{TOKO}}
                2. PIHAK KEDUA (DEBITUR / PENERIMA PINJAMAN): {{PELANGGAN}} | No. KTP: {{NO_KTP}} | No. HP: {{HP_PELANGGAN}} | Alamat: {{ALAMAT_PELANGGAN}}

                Kedua belah pihak secara sadar, cakap hukum, dan tanpa paksaan sepakat mengikatkan diri dalam Perjanjian Hutang Piutang dengan ketentuan sebagai berikut:

                PASAL 1 — JUMLAH PINJAMAN & SKEMA PENGEMBALIAN
                - Keterangan / Paket Pinjaman: {{BARANG}}
                - Total Kewajiban Pengembalian: {{HARGA_KREDIT}}
                - Potongan / Bayar Awal: {{DP}}
                - Sisa Pokok Hutang Terutang: {{POKOK}}
                - Skema Angsuran: {{TENOR}}x {{POLA}} sebesar {{ANGSURAN}} per {{UNIT_POLA}}
                - Jatuh Tempo Angsuran Pertama: {{JATUH_TEMPO_1}}
                - Jatuh Tempo Akhir (Harus Lunas): {{HARUS_LUNAS}}

                PASAL 2 — KEWAJIBAN PEMBAYARAN & BUKTI SAH
                PIHAK KEDUA mengakui telah menerima dana pinjaman dari PIHAK PERTAMA dan berjanji membayar angsuran tepat waktu secara {{POLA}} sesuai jadwal di atas. Setiap pembayaran angsuran wajib disertai kwitansi/struk resmi dari PIHAK PERTAMA.

                PASAL 3 — WANPRESTASI & PENYELESAIAN SENGKETA
                Apabila PIHAK KEDUA lalai memenuhi kewajiban pembayaran sesuai jadwal yang disepakati, PIHAK PERTAMA berhak melakukan penagihan resmi secara kekeluargaan maupun menempuh jalur hukum sesuai peraturan perundang-undangan yang berlaku di Republik Indonesia.

                Demikian Surat Perjanjian Hutang Piutang ini dibuat dengan itikad baik, disaksikan oleh para saksi, dan berlaku mengikat secara hukum sejak ditandatangani.
            """.trimIndent()
        )
    )

    val DEFAULT_TEMPLATE: String = LEGAL_TEMPLATES.first().body

    fun defaultTemplateForMode(isHutang: Boolean): LegalAgreementTemplate =
        if (isHutang) findTemplateById("HUTANG_PIUTANG_KUHPERDATA") else LEGAL_TEMPLATES.first()

    fun findTemplateById(id: String): LegalAgreementTemplate =
        LEGAL_TEMPLATES.find { it.id == id } ?: LEGAL_TEMPLATES.first()

    val PLACEHOLDERS = listOf(
        "{{TOKO}}" to "Nama Toko",
        "{{PELANGGAN}}" to "Nama Pelanggan",
        "{{NO_KTP}}" to "No. KTP",
        "{{HP_PELANGGAN}}" to "No. HP",
        "{{ALAMAT_PELANGGAN}}" to "Alamat",
        "{{BARANG}}" to "Nama Barang",
        "{{HARGA_KREDIT}}" to "Harga Kredit",
        "{{DP}}" to "Uang Muka",
        "{{POKOK}}" to "Sisa Pokok",
        "{{ANGSURAN}}" to "Nominal Cicilan",
        "{{POLA}}" to "Harian/Mingguan/Bulanan",
        "{{TENOR}}" to "Jumlah Cicilan",
        "{{TANGGAL}}" to "Tgl Akad",
        "{{JATUH_TEMPO_1}}" to "JT Pertama",
        "{{HARUS_LUNAS}}" to "Harus Lunas"
    )

    fun renderAgreement(
        templateOrNull: String?,
        storeName: String,
        customerName: String,
        customerPhone: String,
        customerKtp: String = "",
        customerAddress: String = "",
        productName: String,
        totalPrice: Long,
        downPayment: Long,
        principal: Long,
        installmentAmount: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        startDateMillis: Long,
        firstDueDateMillis: Long,
        finalDueDateMillis: Long = 0L
    ): String {
        val base = templateOrNull?.takeIf { it.isNotBlank() } ?: DEFAULT_TEMPLATE
        val resolvedFinalDue = if (finalDueDateMillis > 0L) {
            finalDueDateMillis
        } else {
            computeDefaultFinalDueDateMillis(firstDueDateMillis, frequency, totalInstallments)
        }
        return base
            .replace("{{TOKO}}", storeName.ifBlank { "BukuKredit" })
            .replace("{{PELANGGAN}}", customerName.ifBlank { "Pelanggan" })
            .replace("{{NO_KTP}}", customerKtp.ifBlank { "-" })
            .replace("{{HP_PELANGGAN}}", customerPhone.ifBlank { "-" })
            .replace("{{ALAMAT_PELANGGAN}}", customerAddress.ifBlank { "-" })
            .replace("{{BARANG}}", productName.ifBlank { "Barang Kredit" })
            .replace("{{HARGA_KREDIT}}", FormatUtils.formatRupiah(totalPrice))
            .replace("{{DP}}", FormatUtils.formatRupiah(downPayment))
            .replace("{{POKOK}}", FormatUtils.formatRupiah(principal))
            .replace("{{ANGSURAN}}", FormatUtils.formatRupiah(installmentAmount))
            .replace("{{POLA}}", frequency.labelId)
            .replace("{{UNIT_POLA}}", frequency.unitLabel)
            .replace("{{TENOR}}", totalInstallments.toString())
            .replace("{{TANGGAL}}", FormatUtils.formatDate(startDateMillis))
            .replace("{{JATUH_TEMPO_1}}", FormatUtils.formatDate(firstDueDateMillis))
            .replace("{{HARUS_LUNAS}}", FormatUtils.formatDate(resolvedFinalDue))
            .take(5500)
    }

    fun renderFallbackFromContract(
        credit: CreditContract,
        profile: UserProfile?
    ): String {
        if (credit.agreementText.isNotBlank()) return credit.agreementText
        val template = profile?.agreementTemplate?.takeIf { it.isNotBlank() }
            ?: findTemplateById(credit.agreementTemplateId).body
        return renderAgreement(
            templateOrNull = template,
            storeName = profile?.storeName.orEmpty(),
            customerName = credit.customerName,
            customerPhone = credit.customerPhone,
            customerKtp = credit.customerKtpNumber,
            customerAddress = "",
            productName = credit.productName,
            totalPrice = credit.totalPrice,
            downPayment = credit.downPayment,
            principal = credit.principalFinanced,
            installmentAmount = credit.installmentAmount,
            frequency = credit.frequencyEnum(),
            totalInstallments = credit.totalInstallments,
            startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
            firstDueDateMillis = credit.nextDueDateMillis,
            finalDueDateMillis = credit.effectiveFinalDueDateMillis()
        )
    }
}

private enum class SignatureRoleTarget(val title: String) {
    FIRST_PARTY("Tanda Tangan Pihak Pertama (Toko)"),
    CUSTOMER("Tanda Tangan Pihak Kedua (Pelanggan)"),
    WITNESS_1("Tanda Tangan Saksi I"),
    WITNESS_2("Tanda Tangan Saksi II")
}

@Composable
fun CreditAgreementFormSection(
    selectedTemplateId: String,
    onTemplateSelected: (LegalAgreementTemplate) -> Unit,
    agreementText: String,
    isCustomEdited: Boolean,
    firstPartySignatureBase64: String,
    accountFirstPartySignatureBase64: String = "",
    customerSignatureBase64: String,
    profileSavedSignatureBase64: String,
    witness1Name: String,
    witness1SignatureBase64: String,
    accountWitness1Name: String = "",
    accountWitness1SignatureBase64: String = "",
    witness2Name: String,
    witness2SignatureBase64: String,
    accountWitness2Name: String = "",
    accountWitness2SignatureBase64: String = "",
    canSaveDefaultTemplate: Boolean,
    onAgreementChanged: (String) -> Unit,
    onResetFromTemplate: () -> Unit,
    onSaveAsDefaultTemplate: ((String) -> Unit)? = null,
    onFirstPartySignatureChanged: (String) -> Unit,
    onCustomerSignatureChanged: (String) -> Unit,
    onWitness1NameChanged: (String) -> Unit,
    onWitness1SignatureChanged: (String) -> Unit,
    onWitness2NameChanged: (String) -> Unit,
    onWitness2SignatureChanged: (String) -> Unit
) {
    var showEditAgreementDialog by remember { mutableStateOf(false) }
    var activeSignatureTarget by remember { mutableStateOf<SignatureRoleTarget?>(null) }
    var isExpanded by remember { mutableStateOf(false) }

    val resolvedCustomerSigPreview = customerSignatureBase64.ifBlank { profileSavedSignatureBase64 }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(12.dp)
                    .testTag("credit_agreement_dropdown_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Perjanjian Kredit & Para Pihak",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (resolvedCustomerSigPreview.isNotBlank()) {
                                "Siap • Ketuk untuk buka/edit perjanjian & TTD"
                            } else {
                                "Ketuk untuk pilih template & tanda tangan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (resolvedCustomerSigPreview.isNotBlank()) {
                                LedgerTokens.InflowGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Tutup perjanjian" else "Buka perjanjian",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    if (isCustomEdited) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onResetFromTemplate,
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Template")
                            }
                        }
                    }

                    // Legal Template Selector Chips
                    Text(
                        text = "Pilih Template Hukum Indonesia:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CreditAgreementHelper.LEGAL_TEMPLATES.forEach { tmpl ->
                            FilterChip(
                                selected = selectedTemplateId == tmpl.id,
                                onClick = { onTemplateSelected(tmpl) },
                                label = { Text(tmpl.shortTitle, maxLines = 1) },
                                modifier = Modifier.testTag("template_chip_${tmpl.id.lowercase()}")
                            )
                        }
                    }

                    // Agreement Preview Box
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = agreementText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 12,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { showEditAgreementDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_credit_agreement_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ubah / Edit Kata Perjanjian")
                    }

                    HorizontalDivider()

                    // 1. Pihak Pertama (Kreditur / Toko) — otomatis dari Akun (TTD Pihak Pertama)
                    val resolvedFirstPartySig = firstPartySignatureBase64.ifBlank { accountFirstPartySignatureBase64 }
                    val isFirstPartyAutoFromAccount = accountFirstPartySignatureBase64.isNotBlank() &&
                        resolvedFirstPartySig == accountFirstPartySignatureBase64
                    SignatureSlotCard(
                        label = if (isFirstPartyAutoFromAccount) {
                            "Tanda Tangan Pihak Pertama (Otomatis dari Akun)"
                        } else {
                            "Tanda Tangan Pihak Pertama (Toko/Kreditur)"
                        },
                        signatureBase64 = resolvedFirstPartySig,
                        testTag = "credit_sign_first_party_button",
                        onSignClick = { activeSignatureTarget = SignatureRoleTarget.FIRST_PARTY },
                        extraActionLabel = if (accountFirstPartySignatureBase64.isNotBlank() && !isFirstPartyAutoFromAccount) {
                            "TTD Akun"
                        } else {
                            null
                        },
                        onExtraAction = { onFirstPartySignatureChanged(accountFirstPartySignatureBase64) }
                    )

                    // 2. Pihak Kedua (Pelanggan) — otomatis diambil dari Data Pelanggan
                    val resolvedCustomerSig = customerSignatureBase64.ifBlank { profileSavedSignatureBase64 }
                    val isCustomerSigAutoFromProfile = profileSavedSignatureBase64.isNotBlank() &&
                        resolvedCustomerSig == profileSavedSignatureBase64
                    SignatureSlotCard(
                        label = if (isCustomerSigAutoFromProfile) {
                            "Tanda Tangan Pihak Kedua (Otomatis dari Data Pelanggan) *"
                        } else {
                            "Tanda Tangan Pihak Kedua (Pelanggan) *"
                        },
                        signatureBase64 = resolvedCustomerSig,
                        testTag = "credit_sign_agreement_button",
                        onSignClick = { activeSignatureTarget = SignatureRoleTarget.CUSTOMER },
                        extraActionLabel = if (profileSavedSignatureBase64.isNotBlank() && !isCustomerSigAutoFromProfile) {
                            "TTD Pelanggan"
                        } else {
                            null
                        },
                        onExtraAction = { onCustomerSignatureChanged(profileSavedSignatureBase64) }
                    )

                    HorizontalDivider()

                    // 3. Saksi I — otomatis dari Akun (jika sudah diatur)
                    val resolvedW1Sig = witness1SignatureBase64.ifBlank { accountWitness1SignatureBase64 }
                    val isW1SigAutoFromAccount = accountWitness1SignatureBase64.isNotBlank() &&
                        resolvedW1Sig == accountWitness1SignatureBase64
                    Text("Saksi-Saksi Perjanjian (Otomatis dari Akun)", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = witness1Name,
                        onValueChange = onWitness1NameChanged,
                        label = {
                            Text(
                                if (accountWitness1Name.isNotBlank() && witness1Name.trim() == accountWitness1Name.trim()) {
                                    "Nama Saksi I (Otomatis dari Akun)"
                                } else {
                                    "Nama Saksi I"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("witness1_name_input")
                    )
                    SignatureSlotCard(
                        label = if (isW1SigAutoFromAccount) {
                            "Tanda Tangan Saksi I (Otomatis dari Akun)"
                        } else {
                            "Tanda Tangan Saksi I"
                        },
                        signatureBase64 = resolvedW1Sig,
                        testTag = "credit_sign_witness1_button",
                        onSignClick = { activeSignatureTarget = SignatureRoleTarget.WITNESS_1 },
                        extraActionLabel = if (accountWitness1SignatureBase64.isNotBlank() && !isW1SigAutoFromAccount) {
                            "TTD Akun"
                        } else {
                            null
                        },
                        onExtraAction = { onWitness1SignatureChanged(accountWitness1SignatureBase64) }
                    )

                    // 4. Saksi II — otomatis dari Akun (jika sudah diatur)
                    val resolvedW2Sig = witness2SignatureBase64.ifBlank { accountWitness2SignatureBase64 }
                    val isW2SigAutoFromAccount = accountWitness2SignatureBase64.isNotBlank() &&
                        resolvedW2Sig == accountWitness2SignatureBase64
                    OutlinedTextField(
                        value = witness2Name,
                        onValueChange = onWitness2NameChanged,
                        label = {
                            Text(
                                if (accountWitness2Name.isNotBlank() && witness2Name.trim() == accountWitness2Name.trim()) {
                                    "Nama Saksi II (Otomatis dari Akun)"
                                } else {
                                    "Nama Saksi II (Opsional)"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("witness2_name_input")
                    )
                    SignatureSlotCard(
                        label = if (isW2SigAutoFromAccount) {
                            "Tanda Tangan Saksi II (Otomatis dari Akun)"
                        } else {
                            "Tanda Tangan Saksi II"
                        },
                        signatureBase64 = resolvedW2Sig,
                        testTag = "credit_sign_witness2_button",
                        onSignClick = { activeSignatureTarget = SignatureRoleTarget.WITNESS_2 },
                        extraActionLabel = if (accountWitness2SignatureBase64.isNotBlank() && !isW2SigAutoFromAccount) {
                            "TTD Akun"
                        } else {
                            null
                        },
                        onExtraAction = { onWitness2SignatureChanged(accountWitness2SignatureBase64) }
                    )
                }
            }
        }
    }

    if (showEditAgreementDialog) {
        EditAgreementTextDialog(
            title = "Edit Kata Perjanjian Kredit",
            initialText = agreementText,
            showTemplatePlaceholderHelpers = false,
            canSaveAsDefaultTemplate = canSaveDefaultTemplate && onSaveAsDefaultTemplate != null,
            onDismiss = { showEditAgreementDialog = false },
            onSave = { updated ->
                showEditAgreementDialog = false
                onAgreementChanged(updated)
            },
            onSaveAsDefault = { updated ->
                onSaveAsDefaultTemplate?.invoke(updated)
            },
            onResetDefault = {
                onResetFromTemplate()
                showEditAgreementDialog = false
            }
        )
    }

    val target = activeSignatureTarget
    if (target != null) {
        SignaturePadDialog(
            title = target.title,
            onDismiss = { activeSignatureTarget = null },
            onSave = { base64 ->
                when (target) {
                    SignatureRoleTarget.FIRST_PARTY -> onFirstPartySignatureChanged(base64)
                    SignatureRoleTarget.CUSTOMER -> onCustomerSignatureChanged(base64)
                    SignatureRoleTarget.WITNESS_1 -> onWitness1SignatureChanged(base64)
                    SignatureRoleTarget.WITNESS_2 -> onWitness2SignatureChanged(base64)
                }
                activeSignatureTarget = null
            }
        )
    }
}

@Composable
private fun SignatureSlotCard(
    label: String,
    signatureBase64: String,
    testTag: String,
    onSignClick: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    val bmp = rememberDecodedImageBitmap(signatureBase64)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (bmp != null) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = LedgerTokens.InflowGreen,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (bmp != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurface
            )
        }
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSignClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (bmp == null) "TTD / Foto" else "Ubah / Foto TTD", maxLines = 1)
            }
            if (extraActionLabel != null && onExtraAction != null) {
                OutlinedButton(
                    onClick = onExtraAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(extraActionLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun CreditAgreementTabContent(
    credit: CreditContract,
    profile: UserProfile?,
    linkedCustomer: Customer? = null,
    canEditAgreement: Boolean,
    onUpdateAgreement: (
        agreementText: String,
        newCustomerSig: String?,
        newFirstPartySig: String?,
        newWitness1Name: String?,
        newWitness1Sig: String?,
        newWitness2Name: String?,
        newWitness2Sig: String?
    ) -> Unit,
    onSavePdfToBackup: (fileName: String, pdfBytes: ByteArray) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resolvedText = remember(credit, profile) {
        CreditAgreementHelper.renderFallbackFromContract(credit, profile)
    }
    val handoverBmp = rememberDecodedImageBitmap(credit.handoverPhotoBase64)
    val accountFirstPartySig = profile?.firstPartySignatureBase64.orEmpty()
    val firstPartyRaw = accountFirstPartySig.ifBlank { credit.firstPartySignatureBase64 }
    val isFirstPartyAutoFromAccount = accountFirstPartySig.isNotBlank()
    val firstPartyBmp = rememberDecodedImageBitmap(firstPartyRaw)

    val customerProfileSig = linkedCustomer?.signatureBase64.orEmpty()
    val customerSigRaw = customerProfileSig.ifBlank { credit.customerSignatureBase64 }
    val isCustomerSigFromProfile = customerProfileSig.isNotBlank()
    val sigBmp = rememberDecodedImageBitmap(customerSigRaw)

    val accountW1Name = profile?.defaultWitness1Name.orEmpty().trim()
    val accountW1Sig = profile?.defaultWitness1SignatureBase64.orEmpty()
    val resolvedW1Name = credit.witness1Name.ifBlank { accountW1Name }
    val resolvedW1Sig = credit.witness1SignatureBase64.ifBlank { accountW1Sig }
    val isW1FromAccount = (credit.witness1Name.isBlank() && accountW1Name.isNotBlank()) ||
        (credit.witness1SignatureBase64.isBlank() && accountW1Sig.isNotBlank())
    val w1Bmp = rememberDecodedImageBitmap(resolvedW1Sig)

    val accountW2Name = profile?.defaultWitness2Name.orEmpty().trim()
    val accountW2Sig = profile?.defaultWitness2SignatureBase64.orEmpty()
    val resolvedW2Name = credit.witness2Name.ifBlank { accountW2Name }
    val resolvedW2Sig = credit.witness2SignatureBase64.ifBlank { accountW2Sig }
    val isW2FromAccount = (credit.witness2Name.isBlank() && accountW2Name.isNotBlank()) ||
        (credit.witness2SignatureBase64.isBlank() && accountW2Sig.isNotBlank())
    val w2Bmp = rememberDecodedImageBitmap(resolvedW2Sig)

    var showEditDialog by remember { mutableStateOf(false) }
    var showEditWitnessNamesDialog by remember { mutableStateOf(false) }
    var activeSignatureTarget by remember { mutableStateOf<SignatureRoleTarget?>(null) }
    var zoomedSignaturePreview by remember { mutableStateOf<Pair<String, androidx.compose.ui.graphics.ImageBitmap>?>(null) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    val customerFacePhotoBase64 = linkedCustomer?.facePhotoBase64.orEmpty()
    val customerKtpPhotoBase64 = linkedCustomer?.ktpPhotoBase64.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Foto Pelanggan & Foto KTP diambil langsung dari Data Pelanggan (juga otomatis digabung ke PDF)
        CustomerIdentityPhotosCard(
            customerName = linkedCustomer?.name?.ifBlank { credit.customerName } ?: credit.customerName,
            customerKtpNumber = linkedCustomer?.ktpNumber?.ifBlank { credit.customerKtpNumber } ?: credit.customerKtpNumber,
            facePhotoBase64 = customerFacePhotoBase64,
            ktpPhotoBase64 = customerKtpPhotoBase64,
            onZoomPhoto = { title, bmp -> zoomedSignaturePreview = title to bmp }
        )

        // Handover Photo if present
        if (handoverBmp != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Foto Pelanggan Dengan Barang", style = MaterialTheme.typography.labelLarge)
                    Image(
                        bitmap = handoverBmp,
                        contentDescription = "Foto serah terima barang ${credit.customerName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }

        // Full legal agreement text
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = resolvedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }

        // Signatures summary card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tanda Tangan Para Pihak & Saksi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (credit.agreementSignedAtMillis > 0L) {
                    Text(
                        text = "Ditandatangani pada ${FormatUtils.formatDateTime(credit.agreementSignedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTokens.InflowGreen
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fpTitle = if (isFirstPartyAutoFromAccount) "Pihak Pertama (Akun)" else "Pihak Pertama"
                    val fpName = profile?.storeName?.ifBlank { "Toko" } ?: "Toko"
                    CompactSignaturePreview(
                        title = fpTitle,
                        name = fpName,
                        bmp = firstPartyBmp,
                        onClick = firstPartyBmp?.let { bmp -> { zoomedSignaturePreview = "$fpTitle • $fpName" to bmp } },
                        modifier = Modifier.weight(1f)
                    )
                    val custTitle = if (isCustomerSigFromProfile) "Pihak Kedua (Pelanggan)" else "Pihak Kedua"
                    CompactSignaturePreview(
                        title = custTitle,
                        name = credit.customerName,
                        bmp = sigBmp,
                        onClick = sigBmp?.let { bmp -> { zoomedSignaturePreview = "$custTitle • ${credit.customerName}" to bmp } },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (resolvedW1Name.isNotBlank() || w1Bmp != null || resolvedW2Name.isNotBlank() || w2Bmp != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val w1Title = if (isW1FromAccount) "Saksi I (Akun)" else "Saksi I"
                        val w1Display = resolvedW1Name.ifBlank { "-" }
                        CompactSignaturePreview(
                            title = w1Title,
                            name = w1Display,
                            bmp = w1Bmp,
                            onClick = w1Bmp?.let { bmp -> { zoomedSignaturePreview = "$w1Title • $w1Display" to bmp } },
                            modifier = Modifier.weight(1f)
                        )
                        val w2Title = if (isW2FromAccount) "Saksi II (Akun)" else "Saksi II"
                        val w2Display = resolvedW2Name.ifBlank { "-" }
                        CompactSignaturePreview(
                            title = w2Title,
                            name = w2Display,
                            bmp = w2Bmp,
                            onClick = w2Bmp?.let { bmp -> { zoomedSignaturePreview = "$w2Title • $w2Display" to bmp } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (canEditAgreement) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_agreement_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Kata", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { activeSignatureTarget = SignatureRoleTarget.CUSTOMER },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_sign_agreement_button")
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TTD / Foto", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { activeSignatureTarget = SignatureRoleTarget.FIRST_PARTY },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("TTD Pihak 1", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { activeSignatureTarget = SignatureRoleTarget.WITNESS_1 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("TTD Saksi 1", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { activeSignatureTarget = SignatureRoleTarget.WITNESS_2 },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("TTD Saksi 2", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = { showEditWitnessNamesDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_edit_witness_names_button")
            ) {
                Icon(Icons.Rounded.People, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ubah Nama Saksi I & II", maxLines = 1)
            }
        }

        // PDF Save to Backup Folder & Share PDF Buttons (generated off main thread, merged with Foto Pelanggan & KTP)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                enabled = !isGeneratingPdf,
                onClick = {
                    scope.launch {
                        isGeneratingPdf = true
                        val effectiveCredit = credit.copy(
                            firstPartySignatureBase64 = firstPartyRaw,
                            customerSignatureBase64 = customerSigRaw,
                            witness1Name = resolvedW1Name,
                            witness1SignatureBase64 = resolvedW1Sig,
                            witness2Name = resolvedW2Name,
                            witness2SignatureBase64 = resolvedW2Sig
                        )
                        val fileName = CreditAgreementPdfGenerator.buildSuggestedFileName(effectiveCredit)
                        val pdfBytes = withContext(Dispatchers.IO) {
                            CreditAgreementPdfGenerator.generatePdfBytes(
                                credit = effectiveCredit,
                                profile = profile,
                                resolvedAgreementText = resolvedText,
                                customerFacePhotoBase64 = customerFacePhotoBase64,
                                customerKtpPhotoBase64 = customerKtpPhotoBase64
                            )
                        }
                        isGeneratingPdf = false
                        onSavePdfToBackup(fileName, pdfBytes)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_agreement_pdf_backup_button")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGeneratingPdf) "Memproses..." else "Simpan PDF", maxLines = 1)
            }
            OutlinedButton(
                enabled = !isGeneratingPdf,
                onClick = {
                    scope.launch {
                        isGeneratingPdf = true
                        val effectiveCredit = credit.copy(
                            firstPartySignatureBase64 = firstPartyRaw,
                            customerSignatureBase64 = customerSigRaw,
                            witness1Name = resolvedW1Name,
                            witness1SignatureBase64 = resolvedW1Sig,
                            witness2Name = resolvedW2Name,
                            witness2SignatureBase64 = resolvedW2Sig
                        )
                        val fileName = CreditAgreementPdfGenerator.buildSuggestedFileName(effectiveCredit)
                        val pdfBytes = withContext(Dispatchers.IO) {
                            CreditAgreementPdfGenerator.generatePdfBytes(
                                credit = effectiveCredit,
                                profile = profile,
                                resolvedAgreementText = resolvedText,
                                customerFacePhotoBase64 = customerFacePhotoBase64,
                                customerKtpPhotoBase64 = customerKtpPhotoBase64
                            )
                        }
                        isGeneratingPdf = false
                        CreditAgreementPdfGenerator.sharePdf(context, fileName, pdfBytes)
                            .onFailure { onMessage("Gagal membagikan PDF: ${it.localizedMessage}") }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_agreement_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGeneratingPdf) "Memproses..." else "Bagikan PDF", maxLines = 1)
            }
        }
    }

    if (showEditDialog) {
        EditAgreementTextDialog(
            title = "Edit Kata Perjanjian Kredit",
            initialText = resolvedText,
            showTemplatePlaceholderHelpers = false,
            canSaveAsDefaultTemplate = false,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                showEditDialog = false
                onUpdateAgreement(updated, null, null, null, null, null, null)
            },
            onResetDefault = {
                val regenerated = CreditAgreementHelper.renderAgreement(
                    templateOrNull = profile?.agreementTemplate,
                    storeName = profile?.storeName.orEmpty(),
                    customerName = credit.customerName,
                    customerPhone = credit.customerPhone,
                    customerKtp = credit.customerKtpNumber,
                    productName = credit.productName,
                    totalPrice = credit.totalPrice,
                    downPayment = credit.downPayment,
                    principal = credit.principalFinanced,
                    installmentAmount = credit.installmentAmount,
                    frequency = credit.frequencyEnum(),
                    totalInstallments = credit.totalInstallments,
                    startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    firstDueDateMillis = credit.nextDueDateMillis
                )
                showEditDialog = false
                onUpdateAgreement(regenerated, null, null, null, null, null, null)
            }
        )
    }

    if (showEditWitnessNamesDialog) {
        var w1Input by remember(resolvedW1Name) { mutableStateOf(resolvedW1Name) }
        var w2Input by remember(resolvedW2Name) { mutableStateOf(resolvedW2Name) }
        AlertDialog(
            onDismissRequest = { showEditWitnessNamesDialog = false },
            title = { Text("Ubah Nama Saksi I & II") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = w1Input,
                        onValueChange = { w1Input = it.take(80) },
                        label = { Text("Nama Saksi I") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = w2Input,
                        onValueChange = { w2Input = it.take(80) },
                        label = { Text("Nama Saksi II") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditWitnessNamesDialog = false
                        onUpdateAgreement(
                            resolvedText,
                            null,
                            null,
                            w1Input.trim(),
                            null,
                            w2Input.trim(),
                            null
                        )
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditWitnessNamesDialog = false }) { Text("Batal") }
            }
        )
    }

    val zoomed = zoomedSignaturePreview
    if (zoomed != null) {
        AlertDialog(
            onDismissRequest = { zoomedSignaturePreview = null },
            title = { Text(zoomed.first, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Image(
                    bitmap = zoomed.second,
                    contentDescription = zoomed.first,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = { zoomedSignaturePreview = null }) { Text("Tutup") }
            }
        )
    }

    val target = activeSignatureTarget
    if (target != null) {
        SignaturePadDialog(
            title = target.title,
            onDismiss = { activeSignatureTarget = null },
            onSave = { base64 ->
                when (target) {
                    SignatureRoleTarget.CUSTOMER -> onUpdateAgreement(resolvedText, base64, null, null, null, null, null)
                    SignatureRoleTarget.FIRST_PARTY -> onUpdateAgreement(resolvedText, null, base64, null, null, null, null)
                    SignatureRoleTarget.WITNESS_1 -> onUpdateAgreement(resolvedText, null, null, null, base64, null, null)
                    SignatureRoleTarget.WITNESS_2 -> onUpdateAgreement(resolvedText, null, null, null, null, null, base64)
                }
                activeSignatureTarget = null
            }
        )
    }
}

@Composable
private fun CompactSignaturePreview(
    title: String,
    name: String,
    bmp: androidx.compose.ui.graphics.ImageBitmap?,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "$title $name",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                )
            } else {
                Text(
                    text = "Belum TTD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }
            Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
fun EditAgreementTextDialog(
    title: String,
    initialText: String,
    showTemplatePlaceholderHelpers: Boolean,
    canSaveAsDefaultTemplate: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onSaveAsDefault: ((String) -> Unit)? = null,
    onResetDefault: (() -> Unit)? = null
) {
    var draftText by remember(initialText) { mutableStateOf(initialText) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showTemplatePlaceholderHelpers) {
                    Text(
                        text = "Pilih template hukum bawaan Indonesia:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CreditAgreementHelper.LEGAL_TEMPLATES.forEach { tmpl ->
                            AssistChip(
                                onClick = { draftText = tmpl.body },
                                label = { Text(tmpl.shortTitle) }
                            )
                        }
                    }

                    Text(
                        text = "Sisipkan variabel otomatis:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CreditAgreementHelper.PLACEHOLDERS.forEach { (token, label) ->
                            AssistChip(
                                onClick = {
                                    draftText = if (draftText.isBlank()) token else "$draftText $token"
                                },
                                label = { Text("$label ($token)") }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Anda dapat mengubah atau menambahkan pasal perjanjian kredit sesuai kesepakatan dengan pelanggan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = {
                        draftText = it.take(5500)
                        errorMsg = null
                    },
                    label = { Text("Isi Naskah Perjanjian Kredit") },
                    minLines = 8,
                    maxLines = 15,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agreement_text_editor")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onResetDefault != null) {
                        TextButton(onClick = onResetDefault) {
                            Text("Reset Template")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (canSaveAsDefaultTemplate && onSaveAsDefault != null) {
                        TextButton(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    onSaveAsDefault(draftText)
                                }
                            }
                        ) {
                            Text("Jadikan Default Toko")
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = draftText.trim()
                    if (clean.isEmpty()) {
                        errorMsg = "Kata perjanjian kredit tidak boleh kosong."
                    } else {
                        onSave(clean)
                    }
                },
                modifier = Modifier.testTag("save_agreement_text_button")
            ) {
                Text("Simpan Perjanjian")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

/**
 * Displays Customer Face Photo and KTP Photo directly from Data Pelanggan (side-by-side)
 * with tap-to-zoom preview. Used in Catatan Kredit (CreateCreditDialog / Perjanjian) and Detail Cicilan.
 */
@Composable
fun CustomerIdentityPhotosCard(
    customerName: String,
    customerKtpNumber: String,
    facePhotoBase64: String,
    ktpPhotoBase64: String,
    onZoomPhoto: (title: String, bitmap: androidx.compose.ui.graphics.ImageBitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val faceBmp = rememberDecodedImageBitmap(facePhotoBase64)
    val ktpBmp = rememberDecodedImageBitmap(ktpPhotoBase64)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_identity_photos_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Foto Pelanggan & KTP (Data Pelanggan)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (customerKtpNumber.isNotBlank()) {
                Text(
                    text = "NIK: $customerKtpNumber • Otomatis digabung ke PDF Perjanjian",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomerIdentityPhotoTile(
                    label = "Foto Pelanggan",
                    emptyHint = "Belum ada foto",
                    bmp = faceBmp,
                    onClick = faceBmp?.let { bmp -> { onZoomPhoto("Foto Pelanggan • $customerName", bmp) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_identity_face_tile")
                )
                CustomerIdentityPhotoTile(
                    label = "Foto KTP",
                    emptyHint = "Belum ada KTP",
                    bmp = ktpBmp,
                    onClick = ktpBmp?.let { bmp -> { onZoomPhoto("Foto KTP • $customerName", bmp) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_identity_ktp_tile")
                )
            }
        }
    }
}

@Composable
private fun CustomerIdentityPhotoTile(
    label: String,
    emptyHint: String,
    bmp: androidx.compose.ui.graphics.ImageBitmap?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Text(
                    text = "Ketuk untuk perbesar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
