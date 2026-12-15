package com.bukukredit.bukukredit.data.model

/**
 * Kategori besar fitur AI untuk pengelompokan yang rapi dan mudah dipahami
 * di dalam AI Studio Izin Akses Fitur (Mode Super Admin).
 */
enum class AiFeatureCategory(
    val id: String,
    val titleId: String,
    val subtitleId: String
) {
    BUSINESS(
        id = "BUSINESS",
        titleId = "AI Bisnis & Penagihan",
        subtitleId = "Asisten suara, skor kredit, pesan tagih WA, prediksi kas, audit fraud & analisa katalog"
    ),
    AUTOMATION(
        id = "AUTOMATION",
        titleId = "AI Otomatisasi Formulir & Foto",
        subtitleId = "Scan nota kertas, baca KTP otomatis, cek foto serah terima, pasal perjanjian & form bertahap"
    ),
    PRODUCTIVITY(
        id = "PRODUCTIVITY",
        titleId = "AI Produktivitas & Harian",
        subtitleId = "Ringkasan suara harian, kalender jatuh tempo, tempel WA jadi bayar, privasi & balas chat"
    ),
    STUDIO_UX(
        id = "STUDIO_UX",
        titleId = "AI Tampilan, Tema, Promo & Pemula",
        subtitleId = "Pembuat paket tema prompt, kenyamanan mata, gaya kwitansi, perapi data, promo WA & panduan"
    ),
    PERFORMANCE(
        id = "PERFORMANCE",
        titleId = "AI Performa, Keamanan & Self-Healing",
        subtitleId = "Kecerdasan AI & Self-Healing, pantau FPS 60–120Hz, suhu baterai, keamanan & optimasi Gemini AI"
    )
}

enum class AiFeatureTier(val labelId: String) {
    HARIAN("Harian"),
    BISNIS("Bisnis"),
    PRO_VIP("Pro / VIP")
}

/**
 * Katalog lengkap & detail seluruh 19 fitur AI terbaru yang dapat diatur izin aksesnya
 * per Super User melalui AI Studio Izin Akses Fitur di Mode Super Admin.
 */
enum class AiManagedFeature(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val menuLocation: String,
    val category: AiFeatureCategory,
    val tier: AiFeatureTier
) {
    // 1. AI Bisnis & Penagihan
    AI_BUSINESS_HUB(
        id = "AI_BUSINESS_HUB",
        title = "Pusat AI Bisnis & Asisten Suara Kolektor",
        shortTitle = "Pusat AI Bisnis",
        description = "Spanduk Pusat AI di Beranda berisi asisten suara/chat input bayar, rute tagih cerdas, dan analisa tim & wilayah.",
        menuLocation = "Beranda",
        category = AiFeatureCategory.BUSINESS,
        tier = AiFeatureTier.BISNIS
    ),
    AI_CREDIT_RISK(
        id = "AI_CREDIT_RISK",
        title = "Skor Risiko & Rekomendasi DP AI",
        shortTitle = "Skor Risiko Kredit",
        description = "Menilai kelayakan pelanggan berdasarkan riwayat kredit serta menyarankan DP aman sebelum akad dibuat.",
        menuLocation = "Form Kredit Baru",
        category = AiFeatureCategory.BUSINESS,
        tier = AiFeatureTier.BISNIS
    ),
    AI_WHATSAPP_COLLECT(
        id = "AI_WHATSAPP_COLLECT",
        title = "Pesan Tagih WA & Restrukturisasi AI",
        shortTitle = "Tagih WA & Restruktur",
        description = "Membuat pesan penagihan WhatsApp yang sopan sesuai keterlambatan dan simulasi keringanan cicilan.",
        menuLocation = "Detail Kredit",
        category = AiFeatureCategory.BUSINESS,
        tier = AiFeatureTier.HARIAN
    ),
    AI_CASHFLOW_FRAUD(
        id = "AI_CASHFLOW_FRAUD",
        title = "Prediksi Arus Kas & Audit Fraud AI",
        shortTitle = "Prediksi Kas & Fraud",
        description = "Memprediksi arus kas masuk 7–30 hari ke depan dan mendeteksi kejanggalan setoran kolektor secara otomatis.",
        menuLocation = "Laporan",
        category = AiFeatureCategory.BUSINESS,
        tier = AiFeatureTier.PRO_VIP
    ),
    AI_LOYALTY_PRICING(
        id = "AI_LOYALTY_PRICING",
        title = "Analisa Loyalitas & Harga Katalog AI",
        shortTitle = "Loyalitas & Harga AI",
        description = "Menemukan pelanggan paling lancar untuk ditawari kredit ulang serta rekomendasi margin harga barang.",
        menuLocation = "Data / Katalog",
        category = AiFeatureCategory.BUSINESS,
        tier = AiFeatureTier.BISNIS
    ),

    // 2. AI Otomatisasi Formulir & Foto
    AI_PHOTO_NOTE_TO_FORM(
        id = "AI_PHOTO_NOTE_TO_FORM",
        title = "Foto Nota / Catatan Kertas ke Laporan",
        shortTitle = "Foto Nota -> Form",
        description = "Memotret nota belanja atau buku catatan kertas lalu mengubahnya otomatis menjadi entri laporan kas.",
        menuLocation = "Laporan",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.BISNIS
    ),
    AI_KTP_VISION_OCR(
        id = "AI_KTP_VISION_OCR",
        title = "Scan KTP Otomatis Gemini Vision",
        shortTitle = "Scan KTP Vision AI",
        description = "Membaca NIK, nama lengkap, dan alamat dari foto KTP (termasuk foto agak miring atau kurang terang).",
        menuLocation = "Form Pelanggan",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.BISNIS
    ),
    AI_DOC_PHOTO_VERIFY(
        id = "AI_DOC_PHOTO_VERIFY",
        title = "Verifikasi Kualitas Foto Serah Terima",
        shortTitle = "Cek Foto Serah Terima",
        description = "Memeriksa apakah foto serah terima barang/dana sudah jelas, terang, dan tidak buram sebelum disimpan.",
        menuLocation = "Form Kredit Baru",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.BISNIS
    ),
    AI_AGREEMENT_CLAUSE(
        id = "AI_AGREEMENT_CLAUSE",
        title = "Penyusun Pasal Perjanjian Khusus AI",
        shortTitle = "Pasal Perjanjian AI",
        description = "Membantu menulis pasal tambahan khusus pada surat perjanjian kredit dengan bahasa hukum yang rapi.",
        menuLocation = "Perjanjian Kredit",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.BISNIS
    ),
    AI_PRODUCT_FORMATTER(
        id = "AI_PRODUCT_FORMATTER",
        title = "Pelengkap Katalog Produk Otomatis",
        shortTitle = "Rapikan Produk AI",
        description = "Merapikan nama barang, memilih kategori otomatis, dan menyarankan harga kredit saat menambah produk.",
        menuLocation = "Form Barang",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.BISNIS
    ),
    AI_GUIDED_CREDIT_FORM(
        id = "AI_GUIDED_CREDIT_FORM",
        title = "Mode Formulir Kredit Bertahap (Guided)",
        shortTitle = "Form Bertahap",
        description = "Memecah form kredit baru menjadi 3 langkah ringkas agar pengguna baru tidak bingung saat mencatat.",
        menuLocation = "Form Kredit Baru",
        category = AiFeatureCategory.AUTOMATION,
        tier = AiFeatureTier.HARIAN
    ),

    // 3. AI Produktivitas & Harian
    AI_AUDIO_BRIEFING(
        id = "AI_AUDIO_BRIEFING",
        title = "Ringkasan Suara Harian (Audio Briefing)",
        shortTitle = "Ringkasan Suara",
        description = "Membacakan ringkasan tagihan hari ini, jatuh tempo, dan pemasukan lewat suara dalam 20 detik.",
        menuLocation = "Beranda",
        category = AiFeatureCategory.PRODUCTIVITY,
        tier = AiFeatureTier.HARIAN
    ),
    AI_HEAT_CALENDAR(
        id = "AI_HEAT_CALENDAR",
        title = "Kalender Visual Jatuh Tempo (Heat Calendar)",
        shortTitle = "Kalender Jatuh Tempo",
        description = "Menampilkan kalender berwarna untuk melihat tanggal padat tagihan beserta analisa hari tersibuk.",
        menuLocation = "Beranda",
        category = AiFeatureCategory.PRODUCTIVITY,
        tier = AiFeatureTier.HARIAN
    ),
    AI_PASTE_WA_TRANSACTION(
        id = "AI_PASTE_WA_TRANSACTION",
        title = "Tempel Pesan WA Jadi Transaksi",
        shortTitle = "Tempel WA -> Bayar",
        description = "Menempel pesan WhatsApp bukti transfer/bayar lalu otomatis mencocokkan nama pelanggan & nominal cicilan.",
        menuLocation = "Beranda",
        category = AiFeatureCategory.PRODUCTIVITY,
        tier = AiFeatureTier.HARIAN
    ),
    AI_PRIVACY_SHIELD(
        id = "AI_PRIVACY_SHIELD",
        title = "Mode Privasi Cerdas di Depan Pelanggan",
        shortTitle = "Privasi Cerdas",
        description = "Satu ketukan untuk menyamarkan total omzet, saldo kas, dan angka sensitif saat membuka HP di depan pelanggan.",
        menuLocation = "Beranda",
        category = AiFeatureCategory.PRODUCTIVITY,
        tier = AiFeatureTier.HARIAN
    ),
    AI_CHAT_SMART_REPLY(
        id = "AI_CHAT_SMART_REPLY",
        title = "Ringkasan Chat & Balasan Cepat 1 Ketukan",
        shortTitle = "Balasan Cepat Chat",
        description = "Merangkum pesan masuk dan menyarankan 3 balasan cepat yang sopan di jendela Chat Super User.",
        menuLocation = "Chat Super User",
        category = AiFeatureCategory.PRODUCTIVITY,
        tier = AiFeatureTier.PRO_VIP
    ),

    // 4. AI Tampilan, Tema, Promo & Pemula
    AI_THEME_PACKAGE_CREATOR(
        id = "AI_THEME_PACKAGE_CREATOR",
        title = "Pembuat Paket Tema AI (Kolom Prompt)",
        shortTitle = "Buat Paket Tema AI",
        description = "Membuat paket tema lengkap cukup dari teks prompt di dalam dropdown Paket Tema dan langsung menerapkannya.",
        menuLocation = "Pengaturan -> Paket Tema",
        category = AiFeatureCategory.STUDIO_UX,
        tier = AiFeatureTier.PRO_VIP
    ),
    AI_UX_STUDIO_HUB(
        id = "AI_UX_STUDIO_HUB",
        title = "Studio Tampilan, Kenyamanan Mata, Kwitansi, Perapi Data, Promo WA & Panduan",
        shortTitle = "Studio Tampilan & Promo",
        description = "Desain tema dari logo, mode lapangan/malam/huruf besar, gaya kwitansi, perapi data 1 ketukan, kartu promo WA & panduan pemula.",
        menuLocation = "Pengaturan & Beranda",
        category = AiFeatureCategory.STUDIO_UX,
        tier = AiFeatureTier.PRO_VIP
    ),

    // 5. AI Performa, Keamanan & Self-Healing
    AI_PERFORMANCE_BATTERY(
        id = "AI_PERFORMANCE_BATTERY",
        title = "AI Performa, Animasi 60–120Hz & Hemat Baterai",
        shortTitle = "AI Performa & Baterai",
        description = "Memantau FPS, jank, suhu baterai, dan RAM secara real-time lalu menyetel animasi & blur optimal dengan Gemini AI.",
        menuLocation = "Pengaturan",
        category = AiFeatureCategory.PERFORMANCE,
        tier = AiFeatureTier.PRO_VIP
    ),
    AI_INTELLIGENCE_GUARDIAN(
        id = "AI_INTELLIGENCE_GUARDIAN",
        title = "Kecerdasan AI, Self-Healing & Keamanan",
        shortTitle = "Kecerdasan AI & Keamanan",
        description = "Pemantauan kesehatan aplikasi, perbaikan bug mandiri (Self-Healing), analisa streaming Gemini AI, keamanan PIN/anti-screenshot, scan dokumen & pengaturan App Check.",
        menuLocation = "Mode Super Admin & Pengaturan",
        category = AiFeatureCategory.PERFORMANCE,
        tier = AiFeatureTier.PRO_VIP
    );

    companion object {
        val ALL_IDS: Set<String> = entries.map { it.id }.toSet()

        fun fromId(raw: String): AiManagedFeature? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }

        fun sanitizeIds(rawIds: Collection<String>): List<String> {
            val valid = rawIds.mapNotNull { fromId(it)?.id }.distinct()
            // Preserve canonical enum ordering for deterministic storage
            return entries.map { it.id }.filter { it in valid }
        }

        fun byCategory(category: AiFeatureCategory): List<AiManagedFeature> =
            entries.filter { it.category == category }
    }
}

/**
 * Paket preset 1 ketukan agar Master Super Admin dapat mengatur izin AI
 * dalam hitungan detik tanpa bingung.
 */
enum class AiAccessPreset(
    val id: String,
    val label: String,
    val badgeText: String,
    val description: String,
    val features: Set<AiManagedFeature>
) {
    LOCKED(
        id = "LOCKED",
        label = "Terkunci",
        badgeText = "0/20",
        description = "Sembunyikan semua fitur AI baru (default standar untuk Super User lain).",
        features = emptySet()
    ),
    STARTER(
        id = "STARTER",
        label = "Harian",
        badgeText = "6/20",
        description = "Fitur harian paling aman: Tagih WA AI, Privasi, Kalender Jatuh Tempo, Tempel WA, Suara & Form Bertahap.",
        features = setOf(
            AiManagedFeature.AI_WHATSAPP_COLLECT,
            AiManagedFeature.AI_GUIDED_CREDIT_FORM,
            AiManagedFeature.AI_AUDIO_BRIEFING,
            AiManagedFeature.AI_HEAT_CALENDAR,
            AiManagedFeature.AI_PASTE_WA_TRANSACTION,
            AiManagedFeature.AI_PRIVACY_SHIELD
        )
    ),
    BUSINESS_PRO(
        id = "BUSINESS_PRO",
        label = "Bisnis Pro",
        badgeText = "14/20",
        description = "Lengkap untuk operasional & penagihan: semua fitur Harian + Pusat AI, Skor Kredit, Scan KTP, Foto Nota, Verifikasi Foto, Pasal & Katalog.",
        features = setOf(
            AiManagedFeature.AI_BUSINESS_HUB,
            AiManagedFeature.AI_CREDIT_RISK,
            AiManagedFeature.AI_WHATSAPP_COLLECT,
            AiManagedFeature.AI_LOYALTY_PRICING,
            AiManagedFeature.AI_PHOTO_NOTE_TO_FORM,
            AiManagedFeature.AI_KTP_VISION_OCR,
            AiManagedFeature.AI_DOC_PHOTO_VERIFY,
            AiManagedFeature.AI_AGREEMENT_CLAUSE,
            AiManagedFeature.AI_PRODUCT_FORMATTER,
            AiManagedFeature.AI_GUIDED_CREDIT_FORM,
            AiManagedFeature.AI_AUDIO_BRIEFING,
            AiManagedFeature.AI_HEAT_CALENDAR,
            AiManagedFeature.AI_PASTE_WA_TRANSACTION,
            AiManagedFeature.AI_PRIVACY_SHIELD
        )
    ),
    FULL_VIP(
        id = "FULL_VIP",
        label = "Full VIP",
        badgeText = "20/20",
        description = "Buka seluruh 20 fitur AI termasuk Prediksi Kas, Audit Fraud, Pembuat Paket Tema AI, Studio Tampilan, AI Performa & Kecerdasan AI Self-Healing.",
        features = AiManagedFeature.entries.toSet()
    );

    fun featureIdList(): List<String> = AiManagedFeature.sanitizeIds(features.map { it.id })
}

/**
 * Kebijakan akses AI yang aktif pada sesi pengguna saat ini.
 * Master Super User selalu memiliki semua fitur aktif; Super User lain mengikuti
 * daftar `allowedAiFeatures` pada lisensi Firestore mereka secara real-time.
 */
data class AiFeatureAccessPolicy(
    val isMasterOwner: Boolean = false,
    val grantedFeatureIds: Set<String> = emptySet()
) {
    fun isEnabled(feature: AiManagedFeature): Boolean =
        isMasterOwner || grantedFeatureIds.contains(feature.id)

    fun isAnyEnabled(vararg features: AiManagedFeature): Boolean =
        isMasterOwner || features.any { grantedFeatureIds.contains(it.id) }

    fun hasAnyEnabled(): Boolean = isMasterOwner || grantedFeatureIds.isNotEmpty()

    val enabledCount: Int
        get() = if (isMasterOwner) {
            AiManagedFeature.entries.size
        } else {
            AiManagedFeature.entries.count { grantedFeatureIds.contains(it.id) }
        }

    companion object {
        val ALL_ENABLED = AiFeatureAccessPolicy(
            isMasterOwner = true,
            grantedFeatureIds = AiManagedFeature.ALL_IDS
        )

        val ALL_HIDDEN = AiFeatureAccessPolicy(
            isMasterOwner = false,
            grantedFeatureIds = emptySet()
        )

        fun fromWorkspace(
            isMasterOwner: Boolean,
            role: WorkspaceRole,
            ownLicense: SuperUserLicense?
        ): AiFeatureAccessPolicy {
            if (isMasterOwner || role == WorkspaceRole.SUPER_USER) return ALL_ENABLED
            val sanitized = AiManagedFeature.sanitizeIds(ownLicense?.allowedAiFeatures.orEmpty()).toSet()
            return if (sanitized.isEmpty()) {
                ALL_HIDDEN
            } else {
                AiFeatureAccessPolicy(
                    isMasterOwner = false,
                    grantedFeatureIds = sanitized
                )
            }
        }
    }
}
