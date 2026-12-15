package com.bukukredit.bukukredit.data.preferences

import android.content.Context
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.InternalMemoryCacheEngine
import com.bukukredit.bukukredit.service.SoundClip
import com.bukukredit.bukukredit.service.SoundPackPreset
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val labelId: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang Hangat"),
    SEPIA("Kertas Sepia"),
    DARK("Gelap Elegan"),
    MIDNIGHT("Biru Malam"),
    FOREST("Hutan Malam"),
    AMOLED("Hitam AMOLED"),
    NEON_CYBER("Neon Cyber"),
    GLASS("Kaca / Glass"),
    GLASS_LIGHT("Kaca Cerah"),
    GLASS_DARK("Kaca Gelap"),
    AURORA_GLASS("Kaca Aurora")
}

enum class AppColorPalette(val labelId: String, val primaryHex: Long, val secondaryHex: Long, val tertiaryHex: Long) {
    EMERALD("Zamrud Bisnis", 0xFF0D5C46, 0xFFB86300, 0xFF1F5D73),
    OCEAN("Biru Samudra", 0xFF0D4F8B, 0xFF00838F, 0xFF455A64),
    INDIGO("Indigo Royal", 0xFF3949AB, 0xFFE65100, 0xFF00695C),
    CRIMSON("Merah Marun", 0xFF9C1D35, 0xFFC27803, 0xFF37474F),
    ROSE("Mawar Elegan", 0xFFC2185B, 0xFF7B1FA2, 0xFF00796B),
    SUNSET("Senja Oranye", 0xFFD84315, 0xFFF9A825, 0xFF5D4037),
    AMBER("Emas Nusantara", 0xFF9E5A00, 0xFF0D5C46, 0xFF4E342E),
    GOLD("Emas Mewah", 0xFFB28704, 0xFF1E3A5F, 0xFF5D4037),
    TEAL("Toska Modern", 0xFF00695C, 0xFFD84315, 0xFF283593),
    MINT("Mint Segar", 0xFF00897B, 0xFF0288D1, 0xFF43A047),
    VIOLET("Ungu Eksekutif", 0xFF6A1B9A, 0xFF00796B, 0xFFAD1457),
    COFFEE("Kopi Klasik", 0xFF5D4037, 0xFF8D6E63, 0xFF37474F),
    SLATE("Grafit Minimalis", 0xFF37474F, 0xFF00897B, 0xFF5D4037),
    IOS_BLUE("Biru iOS", 0xFF007AFF, 0xFF5856D6, 0xFF34C759),
    ONE_UI_BLUE("Biru One UI", 0xFF1A73E8, 0xFF00ACC1, 0xFF5C6BC0),
    HYPER_ORANGE("Oranye HyperOS", 0xFFFF6900, 0xFF2962FF, 0xFF00C853),
    PIXEL_CLAY("Biru PixelOS", 0xFF1B6EF3, 0xFF4C8DF6, 0xFF6DD58C),
    CRYSTAL_AQUA("Kristal Bening", 0xFF0284C7, 0xFF06B6D4, 0xFF6366F1),
    MIST_LILAC("Embun Lilac", 0xFF6366F1, 0xFFA855F7, 0xFFEC4899),
    LEAF_GREEN("Hijau Daun", 0xFF2E7D32, 0xFF66BB6A, 0xFF00897B),
    RAINBOW_PRISM("Pelangi Spektrum", 0xFFE91E63, 0xFF00BCD4, 0xFFFFB300),
    MILKY_PEARL("Putih Susu Mutiara", 0xFF5C6B7A, 0xFF8E9AAF, 0xFF38BDF8),
    RED_APPLE("Apel Merah", 0xFFD32F2F, 0xFF43A047, 0xFFFF7043),
    RED_ROSE("Mawar Merah", 0xFFB71C1C, 0xFFAD1457, 0xFFE53935),
    TULIP_BLOOM("Bunga Tulip", 0xFFEC407A, 0xFFFF9800, 0xFF7E57C2),
    BLACK_ROSE("Mawar Hitam", 0xFF880E4F, 0xFF4A148C, 0xFFC2185B),
    WHITE_ROSE("Mawar Putih", 0xFF607D8B, 0xFFB0BEC5, 0xFFF06292),
    LIQUID_CRYSTAL("Kaca Kristal Cair", 0xFF0088CC, 0xFF7C3AED, 0xFF38BDF8),
    WATER_BLUR("Blur Air Jernih", 0xFF0284C7, 0xFF00B4D8, 0xFF48CAE4),
    CLOUD_MIST("Blur Awan Sutra", 0xFF7C3AED, 0xFFEC4899, 0xFF60A5FA),
    GLASS_TUMBLER("Gelas Kaca Bening", 0xFFFF2D55, 0xFF38BDF8, 0xFFF59E0B),
    MOUNTAIN_SPRING("Air Gunung Alami", 0xFF059669, 0xFF0EA5E9, 0xFF34D399),
    TRANSLUCENT_BLUR_SKY("Blur Transparansi", 0xFF6D28D9, 0xFF0EA5E9, 0xFFF43F5E),
    TRANSPARENT_GLASS_CYAN("Kaca Transparan", 0xFF00A6FB, 0xFF06D6A0, 0xFF38BDF8),
    CUSTOM("Warna Kustom", 0xFF0D5C46, 0xFFB86300, 0xFF1F5D73)
}

enum class ColorHarmonyMode(val labelId: String) {
    AUTO("Otomatis"),
    ANALOGOUS("Analog Lembut"),
    COMPLEMENTARY("Komplementer"),
    TRIADIC("Triadik Kaya"),
    MONOCHROME("Monokrom"),
    CUSTOM_DUAL("Dual Hue Kustom")
}

enum class BlurStylePreset(val labelId: String) {
    OFF("Mati (Solid)"),
    WINDOWS_11_MICA("Windows 11 (Mica/Acrylic)"),
    IPHONE_IOS_BLUR("iPhone (iOS Glass)"),
    HARMONY_OS_BLUR("HarmonyOS (Frost)"),
    SOFT_FROST("Embun Lembut"),
    CRYSTAL_GLASS("Kaca Kristal"),
    DEEP_FROST("Kaca Dalam"),
    LIQUID_AURORA("Aurora Cair"),
    AURORA_VELVET("Aurora Beludru"),
    SAPPHIRE_FROST("Kaca Safir"),
    GOLDEN_MIST("Embun Emas"),
    ROSE_CRYSTAL("Kristal Mawar"),
    SMOKED_GLASS("Kaca Gelap Asap"),
    FROSTED_MILK("Kaca Susu Lembut"),
    PRISM_GLASS("Kaca Prisma"),
    NEON_GLASS("Kaca Neon Cyber"),
    ULTRA_CLEAR("Kaca Bening Tipis"),
    CUSTOM("Kustom")
}

enum class GlassMaterialStyle(val labelId: String) {
    STANDARD("Kaca Standar"),
    WINDOWS_11_ACRYLIC("Windows 11 Mica"),
    IPHONE_VIBRANCY("iPhone iOS Vibrancy"),
    HARMONY_OS_FROST("HarmonyOS Frost"),
    GLOSSY_SHEEN("Kilap Cermin"),
    SATIN_MATTE("Satin Buram"),
    PRISMATIC("Prisma Pelangi"),
    ICE_CRYSTAL("Kristal Es"),
    LIQUID_CRYSTAL_OPTIC("Optik Kaca Kristal"),
    LIQUID_WATER_GLASS("Kaca Air Cair"),
    CLOUD_VEIL_BLUR("Blur Awan Sutra"),
    CLEAR_TUMBLER_LENS("Lensa Gelas Kaca"),
    MOUNTAIN_SPRING_GLASS("Kaca Air Gunung"),
    FROSTED_TRANSLUCENT_GLASS("Blur Transparansi Kaca"),
    ULTRA_TRANSPARENT_GLASS("Kaca Transparan Bening");

    val isTrueTranslucentInterior: Boolean
        get() = this == FROSTED_TRANSLUCENT_GLASS ||
            this == ULTRA_TRANSPARENT_GLASS

    val isLiquidGlassOptic: Boolean
        get() = this == LIQUID_CRYSTAL_OPTIC ||
            this == LIQUID_WATER_GLASS ||
            this == CLOUD_VEIL_BLUR ||
            this == CLEAR_TUMBLER_LENS ||
            this == MOUNTAIN_SPRING_GLASS ||
            isTrueTranslucentInterior
}

/**
 * Curated multi-tone Monet Blur & Glass themes dedicated to ALL popups, forms, bottom sheets,
 * and dialogs across the app — guaranteeing rich multi-tone framing + crystal-clear text readability.
 */
enum class PopupGlassThemePreset(
    val labelId: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val materialStyle: GlassMaterialStyle
) {
    AUTO_MONET("Monet Otomatis", 0L, 0L, 0L, GlassMaterialStyle.SATIN_MATTE),
    WINDOWS_11_MICA("Windows 11 Mica", 0xFF0078D4, 0xFF4CC2FF, 0xFF60CDFF, GlassMaterialStyle.WINDOWS_11_ACRYLIC),
    IPHONE_IOS_GLASS("iPhone iOS Glass", 0xFF007AFF, 0xFF5856D6, 0xFF5AC8FA, GlassMaterialStyle.IPHONE_VIBRANCY),
    HARMONY_OS_FROST("HarmonyOS Frost", 0xFF0A59F7, 0xFF4E8CFF, 0xFF7B61FF, GlassMaterialStyle.HARMONY_OS_FROST),
    AURORA_FROST("Aurora Embun", 0xFF00C9A7, 0xFF4D88FF, 0xFF9B5DE5, GlassMaterialStyle.GLOSSY_SHEEN),
    CRYSTAL_PRISM("Kristal Prisma", 0xFF00D2FF, 0xFFFF4D94, 0xFFFFB703, GlassMaterialStyle.PRISMATIC),
    VELVET_GLASS("Kaca Beludru", 0xFF9D4EDD, 0xFFE05780, 0xFFF4A261, GlassMaterialStyle.SATIN_MATTE),
    SMOKED_OBSIDIAN("Kaca Asap", 0xFF4CC9F0, 0xFF72EFDD, 0xFF8E9AAF, GlassMaterialStyle.SATIN_MATTE),
    MILKY_PEARL("Kaca Susu Mutiara", 0xFF38BDF8, 0xFFA78BFA, 0xFFFB7185, GlassMaterialStyle.ICE_CRYSTAL),
    EMERALD_MIST("Embun Zamrud", 0xFF10B981, 0xFF06B6D4, 0xFFF59E0B, GlassMaterialStyle.GLOSSY_SHEEN),
    SAPPHIRE_ICE("Es Safir", 0xFF2563EB, 0xFF38BDF8, 0xFF818CF8, GlassMaterialStyle.ICE_CRYSTAL),
    SUNSET_AMBER("Kaca Senja", 0xFFFF6B35, 0xFFFFB703, 0xFFE63946, GlassMaterialStyle.GLOSSY_SHEEN),
    ROSE_QUARTZ("Mawar Kristal", 0xFFEC4899, 0xFFA855F7, 0xFFFB923C, GlassMaterialStyle.ICE_CRYSTAL),
    NEON_CYBER_GLASS("Kaca Neon Cyber", 0xFF00F5D4, 0xFFFF2E93, 0xFF7B2CBF, GlassMaterialStyle.PRISMATIC),
    ROYAL_AMETHYST("Ametis Royal", 0xFF7C3AED, 0xFF06B6D4, 0xFFEAB308, GlassMaterialStyle.GLOSSY_SHEEN),
    LIQUID_CRYSTAL_POPUP("Kaca Kristal Cair", 0xFF00A8E8, 0xFF8B5CF6, 0xFF67E8F9, GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC),
    WATER_BLUR_POPUP("Blur Air Jernih", 0xFF00B4D8, 0xFF0077B6, 0xFF90E0EF, GlassMaterialStyle.LIQUID_WATER_GLASS),
    CLOUD_BLUR_POPUP("Blur Awan Sutra", 0xFF8B5CF6, 0xFFF472B6, 0xFF93C5FD, GlassMaterialStyle.CLOUD_VEIL_BLUR),
    TUMBLER_GLASS_POPUP("Gelas Kaca Bening", 0xFFFF2D55, 0xFF38BDF8, 0xFFFBBF24, GlassMaterialStyle.CLEAR_TUMBLER_LENS),
    MOUNTAIN_SPRING_POPUP("Air Gunung Alami", 0xFF10B981, 0xFF0EA5E9, 0xFF6EE7B7, GlassMaterialStyle.MOUNTAIN_SPRING_GLASS),
    FROSTED_TRANSLUCENT_POPUP("Blur Transparansi Kaca", 0xFF60A5FA, 0xFFF472B6, 0xFFA78BFA, GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS),
    ULTRA_TRANSPARENT_POPUP("Kaca Transparan Bening", 0xFF38BDF8, 0xFF22D3EE, 0xFFE2E8F0, GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS)
}

/**
 * Tahap 5: Rich stationary background blur, transparent glass, and color-wash presets
 * painted behind all floating screens, top boundary, and bottom dock.
 */
enum class BackdropStylePreset(
    val labelId: String,
    val accentHex1: Long,
    val accentHex2: Long,
    val accentHex3: Long,
    val veilTintLightHex: Long,
    val veilTintDarkHex: Long
) {
    SYSTEM_CLEAN("Bersih Sistem", 0xFF0E7C5B, 0xFF2DD4BF, 0xFF38BDF8, 0xFFF4F8F6, 0xFF0C1414),
    CRYSTAL_GLASS_CLEAR("Kaca Bening Jernih", 0xFF38BDF8, 0xFF06B6D4, 0xFFBAE6FD, 0xFFF2FAFF, 0xFF081420),
    SOFT_BLUR_MIST("Blur Halus Embun", 0xFF818CF8, 0xFFC084FC, 0xFFF472B6, 0xFFF6F5FF, 0xFF121024),
    IOS_VIBRANCY_MESH("Mesh Kaca iOS", 0xFF007AFF, 0xFF5856D6, 0xFF5AC8FA, 0xFFF4F7FC, 0xFF0E1018),
    ONE_UI_SILK_GRADIENT("Gradasi Sutra One UI", 0xFF1A73E8, 0xFF26C6DA, 0xFF7986CB, 0xFFF2F6FC, 0xFF0C1422),
    HYPER_OS_PRISM_GLOW("Prisma HyperOS", 0xFFFF6900, 0xFF3B82F6, 0xFFFFB74D, 0xFFFFF8F2, 0xFF16110D),
    PIXEL_MATERIAL_YOU("Material You PixelOS", 0xFF1B6EF3, 0xFF7CACF8, 0xFF6DD58C, 0xFFF3F6FC, 0xFF0E131A),
    LEAF_CANOPY_MIST("Embun Hijau Daun", 0xFF2E7D32, 0xFF66BB6A, 0xFF26A69A, 0xFFF1F8F2, 0xFF09160E),
    RAINBOW_SPECTRUM_GLASS("Kaca Pelangi", 0xFFFF3D7F, 0xFF00D2FF, 0xFFFFC107, 0xFFFFF7FA, 0xFF140C1C),
    MILKY_CREAM_FROST("Kaca Putih Susu", 0xFFD6CFC2, 0xFFEAE4D8, 0xFF94A3B8, 0xFFFAF8F3, 0xFF19191C),
    CRIMSON_APPLE_GLOW("Kilau Apel Merah", 0xFFE53935, 0xFF43A047, 0xFFFF7043, 0xFFFFF4F4, 0xFF1B0D0E),
    VELVET_RED_ROSE("Kelopak Mawar Merah", 0xFFC62828, 0xFFAD1457, 0xFFFF5252, 0xFFFFF3F5, 0xFF1B0A10),
    TULIP_GARDEN_WASH("Gradasi Bunga Tulip", 0xFFEC407A, 0xFFFFA726, 0xFFAB47BC, 0xFFFFF5F8, 0xFF1A0E18),
    OBSIDIAN_BLACK_ROSE("Mawar Hitam Obsidian", 0xFF880E4F, 0xFF311B92, 0xFF263238, 0xFFF3EEF4, 0xFF09070D),
    PEARL_WHITE_ROSE("Mawar Putih Mutiara", 0xFFB0BEC5, 0xFFF8BBD0, 0xFFE1F5FE, 0xFFFAFBFC, 0xFF14181F),
    LIQUID_CRYSTAL_GLASS("Kaca Kristal Cair", 0xFF38BDF8, 0xFFA78BFA, 0xFF67E8F9, 0xFFF1F8FF, 0xFF07131E),
    WATER_RIPPLE_BLUR("Blur Air Mengalir", 0xFF00B4D8, 0xFF0284C7, 0xFF90E0EF, 0xFFEDF9FF, 0xFF061620),
    CLOUD_DREAM_BLUR("Blur Awan Lembut", 0xFFF472B6, 0xFFA78BFA, 0xFFFDE68A, 0xFFFAF5FF, 0xFF130F21),
    CLEAR_TUMBLER_GLASS("Gelas Kaca Bening", 0xFFFB7185, 0xFF38BDF8, 0xFFFBBF24, 0xFFF7F9FC, 0xFF0C1219),
    MOUNTAIN_SPRING_MIST("Air Gunung Jernih", 0xFF10B981, 0xFF38BDF8, 0xFFA7F3D0, 0xFFEDFBF5, 0xFF061714),
    TRANSLUCENT_BLOOM_BLUR("Blur Transparansi Langit", 0xFF60A5FA, 0xFFF472B6, 0xFFC084FC, 0xFFF3F8FF, 0xFF0E1324),
    CRYSTAL_TRANSPARENT_REFRACT("Kaca Transparan Optik", 0xFF00B4D8, 0xFF38BDF8, 0xFF94A3B8, 0xFFF6F9FC, 0xFF02070C);

    val isLiquidGlassBackdrop: Boolean
        get() = this == LIQUID_CRYSTAL_GLASS ||
            this == WATER_RIPPLE_BLUR ||
            this == CLOUD_DREAM_BLUR ||
            this == CLEAR_TUMBLER_GLASS ||
            this == MOUNTAIN_SPRING_MIST ||
            this == TRANSLUCENT_BLOOM_BLUR ||
            this == CRYSTAL_TRANSPARENT_REFRACT
}

/**
 * Tahap 6: Controls translucency, glass depth, and elevation of floating UI layers over the stationary background.
 */
enum class FloatingLayerStylePreset(
    val labelId: String,
    val sheetAlphaLight: Float,
    val sheetAlphaDark: Float,
    val topCapAlphaLight: Float,
    val topCapAlphaDark: Float
) {
    CLEAN_FLOAT("Mengambang Bersih", 0.78f, 0.76f, 0.86f, 0.84f),
    CRYSTAL_TRANSPARENT("Kaca Bening Tipis", 0.34f, 0.32f, 0.46f, 0.44f),
    SILKY_FROST_GLASS("Blur Halus Embun", 0.50f, 0.48f, 0.62f, 0.60f),
    ACRYLIC_DEPTH("Kedalaman Akrilik", 0.62f, 0.58f, 0.74f, 0.70f),
    MILKY_SATIN_LAYER("Lapisan Susu Satin", 0.68f, 0.62f, 0.78f, 0.72f),
    PRISM_REFRACTION("Bias Kaca Prisma", 0.44f, 0.42f, 0.56f, 0.54f),
    VELVET_SHADOW_FLOAT("Bayangan Beludru", 0.70f, 0.66f, 0.80f, 0.76f),
    AIRY_MINIMAL_SHEET("Lembaran Udara Ringan", 0.56f, 0.54f, 0.68f, 0.66f),
    LIQUID_LENS_FLOAT("Lensa Kaca Cair", 0.30f, 0.28f, 0.44f, 0.40f),
    CLOUD_MIST_FLOAT("Embun Awan Melayang", 0.46f, 0.42f, 0.58f, 0.54f),
    SPRING_WATER_FLOAT("Air Gunung Bening", 0.38f, 0.36f, 0.52f, 0.48f),
    TRANSLUCENT_BLUR_LAYER("Lapisan Blur Transparansi", 0.34f, 0.32f, 0.48f, 0.44f),
    ULTRA_TRANSPARENT_LAYER("Lapisan Kaca Transparan", 0.24f, 0.22f, 0.36f, 0.32f)
}

/**
 * Tahap 7: Controls floating surface silhouette geometry across cards, panels, and overlays.
 */
enum class FloatingSurfaceShapePreset(val labelId: String) {
    STANDARD_ROUNDED("Lengkung Standar"),
    SOFT_SQUIRCLE("Squircle Halus"),
    CAPSULE_PILL("Kapsul Bulat"),
    CUT_CHAMFER("Potong Kristal"),
    LEAF_ASYMMETRIC("Bentuk Daun"),
    PETAL_BLOOM("Kelopak Bunga"),
    CRISP_TECH("Tegas Presisi"),
    FLOATING_TICKET("Kartu Melayang")
}

enum class AnimationSmoothnessPreset(
    val labelId: String,
    val springDamping: Float,
    val springStiffness: Float,
    val durationFactor: Float
) {
    ULTRA_SILK("Ultra Halus 120Hz", 0.90f, 290f, 1.12f),
    BALANCED("Seimbang 60Hz", 0.86f, 380f, 0.98f),
    SNAPPY("Responsif Instan", 0.92f, 620f, 0.76f),
    BATTERY_SAVER("Hemat Baterai", 0.96f, 820f, 0.65f)
}

/**
 * 14 mathematically left-right mirror-symmetric top drawer boundary silhouettes
 * rendered directly below the topmost screen header on Beranda, Kredit, Data, Laporan, and Akun.
 */
enum class TopBoundaryShapePreset(val labelId: String) {
    ANDROID_17_ARCH("Laci Android 17"),
    ROUNDED_SQUARE("Persegi Lengkung"),
    SOFT_PILLOW_RECT("Persegi Bantal"),
    SHARP_CHAMFER("Potong Diagonal"),
    NOTCH_CREST("Puncak Tengah"),
    VALLEY_CRADLE("Cekung Tengah"),
    DOUBLE_WAVE("Gelombang Kembar"),
    GENTLE_HILL("Bukit Lembut"),
    STEPPED_TERRACE("Teras Bertingkat"),
    TRAPEZOID_DECK("Trapesium Presisi"),
    CROWN_SCOOP("Mahkota Lengkung"),
    CAPSULE_ISLAND("Kapsul Melayang"),
    MINIMAL_FLAT("Datar Presisi"),
    DIAMOND_PEAK("Puncak Berlian")
}

/**
 * 10 precision border / rim rendering styles for the top drawer boundary.
 */
enum class TopBoundaryEdgeStylePreset(val labelId: String) {
    MONET_SILK("Monet Halus"),
    DOUBLE_PRECISION("Garis Ganda Presisi"),
    NEON_BEAM("Cahaya Neon"),
    CRYSTAL_BEVEL("Bevel Kristal 3D"),
    PRISM_AURORA("Prisma Pelangi"),
    FROSTED_GLASS_RIM("Tepi Kaca Embun"),
    DASHED_CYBER("Putus Presisi"),
    METALLIC_CHROME("Krom Metalik"),
    GOLD_FILIGREE("Garis Emas Mewah"),
    SOFT_AMBIENT("Embun Tanpa Garis")
}

/**
 * 6 centered Android 17 drawer handle / grabber styles nestled symmetrically beneath the top lip.
 */
enum class TopBoundaryHandleStylePreset(val labelId: String) {
    ANDROID_17_PILL("Kapsul Android 17"),
    DUAL_DOTS_PILL("Kapsul + Titik"),
    SLIM_NEEDLE("Garis Tipis Elegan"),
    CHEVRON_GRIP("Panah Laci"),
    WIDE_BAR("Bilah Lebar"),
    HIDDEN("Tanpa Pegangan")
}

/**
 * 8 silky scroll-aware animated visual effects along the top boundary.
 */
enum class TopBoundaryEffectPreset(val labelId: String) {
    SILK_SHIMMER("Kilau Sutra"),
    BREATHING_AURA("Aura Bernapas"),
    CENTER_PULSE("Denyut Tengah"),
    AURORA_FLOW("Aliran Aurora"),
    LIQUID_GLINT("Kilap Kaca Cair"),
    STARLIGHT_SPARK("Bintang Tepi"),
    TAB_REACTIVE("Reaktif Pindah Tab"),
    STATIC_CLEAN("Tenang / Hemat Daya")
}

enum class AppFontChoice(val labelId: String) {
    OUTFIT_JAKARTA("Outfit & Jakarta (Default)"),
    INTER("Inter Modern"),
    POPPINS("Poppins Bulat"),
    MONTSERRAT("Montserrat Tegas"),
    SPACE_GROTESK("Space Grotesk Tech"),
    PLAYFAIR("Playfair Klasik"),
    ROBOTO_MONO("Roboto Mono Ledger")
}

enum class ButtonSizePreset(val labelId: String, val heightDp: Int, val horizontalPaddingDp: Int) {
    COMPACT("Kecil (48dp)", 48, 14),
    NORMAL("Normal (52dp)", 52, 18),
    LARGE("Besar (58dp)", 58, 22),
    EXTRA_LARGE("Sangat Besar (64dp)", 64, 26)
}

enum class CornerStylePreset(val labelId: String, val baseRadiusDp: Int) {
    SHARP("Tegas (6dp)", 6),
    ROUNDED("Standar (16dp)", 16),
    PILL("Lembut Bulat (24dp)", 24)
}

enum class CardStylePreset(val labelId: String) {
    ELEVATED("Bayangan Lembut"),
    OUTLINED("Garis Tepi Tegas"),
    GLASS("Kaca Transparan"),
    FROSTED_GLASS("Kaca Buram Tebal"),
    NEON_CARD("Kartu Neon"),
    GRADIENT_GLASS("Kaca Gradasi"),
    FLAT("Minimalis Datar")
}

enum class LayoutDensityPreset(val labelId: String, val itemSpacingDp: Int, val cardPaddingDp: Int) {
    COMPACT("Padat", 8, 12),
    COMFORTABLE("Nyaman", 14, 16),
    SPACIOUS("Lega", 18, 20)
}

enum class NavBarStylePreset(val labelId: String) {
    STANDARD("Standar"),
    FLOATING_PILL("Kapsul Melayang"),
    GLASS_DOCK("Dok Kaca Buram"),
    NEON_FLOATING("Kapsul Neon"),
    TOP_ACCENT_BAR("Garis Atas Aktif"),
    SPLIT_ISLAND("Pulau Melayang"),
    ROUNDED_TOP("Lengkung Atas"),
    COMPACT_ICONS("Ringkas Padat")
}

enum class NavIndicatorStylePreset(val labelId: String) {
    CIRCLE("Lingkaran Penuh"),
    PILL_CAPSULE("Kapsul Oval"),
    ROUNDED_SQUARE("Kotak Lengkung"),
    RING_OUTLINE("Cincin Garis"),
    GLOW_AURA("Aura Cahaya")
}

enum class NavBarSlideEffectPreset(val labelId: String) {
    LIQUID_GLASS("Kaca Cair"),
    SILK_CAPSULE("Kapsul Sutra"),
    AURORA_TRAIL("Jejak Aurora"),
    NEON_BEAM("Sinar Neon"),
    MAGNETIC_WAVE("Gelombang Magnet"),
    WATER_RIPPLE("Riak Air"),
    MINIMAL_RAIL("Garis Halus")
}

enum class FrameStylePreset(val labelId: String) {
    AUTO("Ikuti Kartu"),
    NONE("Tanpa Bingkai"),
    THIN_SOLID("Garis Tipis"),
    BOLD_SOLID("Garis Tebal"),
    GLASS_FROST("Bingkai Kaca"),
    NEON_GLOW("Bingkai Neon"),
    GRADIENT_LUXE("Gradasi Mewah"),
    DOUBLE_RING("Bingkai Ganda"),
    DASHED_TECH("Putus Modern")
}

enum class FrameColorPreset(val labelId: String, val hex: Long) {
    AUTO_THEME("Ikuti Tema", 0L),
    PRIMARY_ACCENT("Aksen Utama", 0L),
    NEON_CYAN("Cyan Neon", 0xFF00E5FF),
    NEON_MAGENTA("Magenta Neon", 0xFFFF2E93),
    GOLD_LUXURY("Emas Mewah", 0xFFFFC107),
    EMERALD_GLOW("Zamrud Cerah", 0xFF00E676),
    FROST_WHITE("Putih Kaca", 0xFFFFFFFF),
    CORAL_SUNSET("Koral Senja", 0xFFFF6E40),
    ROYAL_VIOLET("Ungu Royal", 0xFFB388FF),
    RAINBOW_GRADIENT("Gradasi Pelangi", 0xFF00E5FF)
}

enum class FramePressEffectPreset(val labelId: String) {
    CIRCLE_PULSE("Lingkaran Cahaya"),
    BORDER_GLOW("Bingkai Menyala"),
    RIPPLE_WAVE("Gelombang Riak"),
    NEON_FLASH("Kilat Neon"),
    GLASS_SHIMMER("Kilau Kaca"),
    DEEP_SQUEEZE("Tekan Dalam Membal"),
    SOFT_FADE("Sentuhan Halus")
}

enum class AnimationPreset(val labelId: String, val durationMs: Int, val bouncy: Boolean) {
    SMOOTH("Halus Geser", 260, false),
    FAST("Cepat Kilat", 130, false),
    BOUNCY("Membal Spring", 340, true),
    ZOOM_FADE("Zoom Halus", 280, false),
    VERTICAL_LIFT("Naik Vertikal", 280, false),
    FLIP_DEPTH("Kedalaman 3D", 320, false),
    CINEMATIC("Sinematik", 460, false),
    FLOAT_GLIDE("Luncur Mengambang", 240, false),
    GLASS_MORPH("Transisi Kaca", 270, false),
    SILK_PARALLAX("Paralaks Sutra", 300, false),
    SPRING_FLOAT("Pegas Mengambang", 320, true),
    NONE("Matikan Animasi", 0, false)
}

enum class AmbientMotionStyle(val labelId: String) {
    OFF("Diam / Hemat Baterai"),
    AURORA_DRIFT("Aurora Mengalir"),
    FLOATING_BUBBLES("Gelembung Melayang"),
    WAVE_PULSE("Gelombang Denyut"),
    STARFIELD_GLOW("Bintang Berkelip")
}

enum class AppIconPack(val labelId: String, val subtitle: String) {
    MODERN_ROUNDED("Bulat Modern", "Ikon bulat halus bawaan"),
    MINIMAL_OUTLINE("Garis Minimalis", "Garis tipis bersih & ringan"),
    BOLD_FILLED("Tegas Penuh", "Siluet solid kontras tinggi"),
    SHARP_GEOMETRIC("Geometris Tajam", "Sudut tajam modern & presisi"),
    DUOTONE_SOFT("Duotone Lembut", "Dua lapis warna elegan"),
    FINTECH_PRO("Fintech & Bank", "Gaya perbankan & dompet digital"),
    RETAIL_KASIR("Toko & Kasir", "Gaya toko ritel & kasir POS"),
    LUXURY_EXECUTIVE("Eksekutif Mewah", "Gaya premium & profesional"),
    PLAYFUL_DYNAMIC("Dinamis & Ceria", "Ikon energik & ekspresif"),
    CLASSIC_LEDGER("Buku Kas Klasik", "Gaya pembukuan & arsip"),
    CYBER_TECH("Tekno & Modern", "Gaya grid & futuristik"),
    NATURE_ORGANIC("Alami & Hangat", "Gaya ramah & bersahaja")
}

enum class ButtonIconPack(val labelId: String, val subtitle: String) {
    FOLLOW_APP("Ikuti Icon Pack", "Selaras otomatis dengan paket utama"),
    CLASSIC_ROUNDED("Tombol Bulat", "Ikon tombol bulat standar"),
    OUTLINED_CLEAN("Tombol Garis", "Ikon tombol garis minimalis"),
    SHARP_TACTICAL("Tombol Tajam", "Ikon tombol tegas bersudut"),
    CASHIER_POS("Kasir & Struk", "Khusus transaksi, POS & struk"),
    FINANCE_WALLET("Keuangan & Dompet", "Fokus koin, dompet & pembayaran"),
    NEON_ACTION("Aksi Cepat", "Petir, roket & aksi ekspres"),
    EXECUTIVE_PRO("Eksekutif Pro", "Simbol bisnis & verifikasi"),
    DUOTONE_BUTTON("Duotone Tombol", "Ikon tombol dua nada lembut"),
    COMPACT_SYMBOL("Simbol Ringkas", "Ikon penuh padat & jelas")
}

enum class ButtonIconBadgeStyle(val labelId: String) {
    PLAIN("Tanpa Bingkai"),
    SOFT_CIRCLE("Lingkaran Lembut"),
    ROUNDED_CHIP("Kotak Bulat"),
    OUTLINED_RING("Cincin Garis"),
    GLOW_FILLED("Sorot Cerah")
}

data class AppAppearancePreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.EMERALD,
    val customHue: Float = 160f,
    val customSaturation: Float = 0.72f,
    val customLightness: Float = 0.52f,
    val customSecondaryHue: Float = 200f,
    val colorHarmony: ColorHarmonyMode = ColorHarmonyMode.AUTO,
    val colorVibrancy: Float = 1.0f,
    val surfaceTintStrength: Float = 0.14f,
    val contrastBoost: Float = 0.28f,
    val modeAccentTintEnabled: Boolean = true,
    val fontChoice: AppFontChoice = AppFontChoice.INTER,
    val fontScale: Float = 1.0f,
    val iconPack: AppIconPack = AppIconPack.MODERN_ROUNDED,
    val buttonIconPack: ButtonIconPack = ButtonIconPack.FOLLOW_APP,
    val buttonIconBadgeStyle: ButtonIconBadgeStyle = ButtonIconBadgeStyle.PLAIN,
    val buttonSize: ButtonSizePreset = ButtonSizePreset.NORMAL,
    val cornerStyle: CornerStylePreset = CornerStylePreset.ROUNDED,
    val cardStyle: CardStylePreset = CardStylePreset.OUTLINED,
    val layoutDensity: LayoutDensityPreset = LayoutDensityPreset.COMFORTABLE,
    val navBarStyle: NavBarStylePreset = NavBarStylePreset.FLOATING_PILL,
    val navDockSymmetrical: Boolean = true,
    val navDockCurved: Boolean = true,
    val navIndicatorStyle: NavIndicatorStylePreset = NavIndicatorStylePreset.PILL_CAPSULE,
    val navSlideEffect: NavBarSlideEffectPreset = NavBarSlideEffectPreset.SILK_CAPSULE,
    val navBarElevationDp: Float = 5f,
    val backdropStyle: BackdropStylePreset = BackdropStylePreset.SYSTEM_CLEAN,
    val floatingLayerStyle: FloatingLayerStylePreset = FloatingLayerStylePreset.CLEAN_FLOAT,
    val floatingSurfaceShape: FloatingSurfaceShapePreset = FloatingSurfaceShapePreset.STANDARD_ROUNDED,
    val floatingElevationDp: Float = 3f,
    val floatingLayerOpacity: Float = 0.86f,
    val followSystemAutoTheme: Boolean = true,
    val frameStyle: FrameStylePreset = FrameStylePreset.THIN_SOLID,
    val frameColorPreset: FrameColorPreset = FrameColorPreset.AUTO_THEME,
    val frameWidthDp: Float = 1.05f,
    val frameGlowStrength: Float = 0f,
    val framePressEffect: FramePressEffectPreset = FramePressEffectPreset.CIRCLE_PULSE,
    val animationPreset: AnimationPreset = AnimationPreset.FAST,
    val animationSpeed: Float = 1.58f,
    val smoothnessPreset: AnimationSmoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK,
    val highFrameRateEnabled: Boolean = true,
    val ambientMotion: AmbientMotionStyle = AmbientMotionStyle.OFF,
    val staggeredListAnimation: Boolean = false,
    val animatedNumberCounter: Boolean = true,
    val heroShimmerEnabled: Boolean = false,
    val pressBounceEnabled: Boolean = true,
    val navIconBounceEnabled: Boolean = true,
    val blurPreset: BlurStylePreset = BlurStylePreset.OFF,
    val glassMaterialStyle: GlassMaterialStyle = GlassMaterialStyle.STANDARD,
    val glassReflectionStrength: Float = 0.35f,
    val blurRadiusDp: Float = 0f,
    val glassSurfaceAlpha: Float = 0.92f,
    val glassBorderAlpha: Float = 0.18f,
    val backdropIntensity: Float = 1.0f,
    val blurTintStrength: Float = 0.12f,
    val blurCardsEnabled: Boolean = false,
    val blurNavBarEnabled: Boolean = true,
    val blurBackdropEnabled: Boolean = true,
    val popupGlassTheme: PopupGlassThemePreset = PopupGlassThemePreset.AUTO_MONET,
    val popupBlurIntensity: Float = 0.65f,
    val popupGlassOpacity: Float = 0.94f,
    val popupMonetTintStrength: Float = 0.55f,
    val topBoundaryShape: TopBoundaryShapePreset = TopBoundaryShapePreset.MINIMAL_FLAT,
    val topBoundaryEdgeStyle: TopBoundaryEdgeStylePreset = TopBoundaryEdgeStylePreset.FROSTED_GLASS_RIM,
    val topBoundaryHandleStyle: TopBoundaryHandleStylePreset = TopBoundaryHandleStylePreset.HIDDEN,
    val topBoundaryEffect: TopBoundaryEffectPreset = TopBoundaryEffectPreset.TAB_REACTIVE,
    val topBoundaryCurveDepthDp: Float = 12f,
    val topBoundaryThicknessDp: Float = 1.6f,
    val topBoundaryGlowStrength: Float = 0.30f,
    val hapticFeedbackEnabled: Boolean = false,
    val hideBalancesOnDashboard: Boolean = false,
    val keepScreenOn: Boolean = false,
    val showDashboardChart: Boolean = true,
    val showQuickActions: Boolean = true
) {
    /**
     * Tahap 3: Bottom nav dock automatically floats ONLY when it is both symmetrical AND curved.
     * When non-symmetrical or non-curved, it automatically anchors as a non-floating docked bar.
     */
    val isAutoFloatingNavDock: Boolean
        get() = navDockSymmetrical && navDockCurved

    fun scaledDurationMs(baseMs: Int): Int {
        if (animationPreset == AnimationPreset.NONE || baseMs <= 0) return 0
        val speed = animationSpeed.coerceIn(0.5f, 2.0f)
        val factor = smoothnessPreset.durationFactor
        return ((baseMs * factor) / speed).toInt().coerceIn(36, 1200)
    }

    fun applyBlurPreset(preset: BlurStylePreset): AppAppearancePreferences {
        val preferDarkGlass = themeMode == AppThemeMode.DARK ||
            themeMode == AppThemeMode.MIDNIGHT ||
            themeMode == AppThemeMode.FOREST ||
            themeMode == AppThemeMode.AMOLED ||
            themeMode == AppThemeMode.NEON_CYBER ||
            themeMode == AppThemeMode.GLASS_DARK ||
            themeMode == AppThemeMode.AURORA_GLASS
        return when (preset) {
            BlurStylePreset.OFF -> copy(
                blurPreset = preset,
                glassMaterialStyle = GlassMaterialStyle.STANDARD,
                glassReflectionStrength = 0.0f,
                blurRadiusDp = 0f,
                glassSurfaceAlpha = 0.96f,
                glassBorderAlpha = 0.08f,
                backdropIntensity = 0.85f,
                blurTintStrength = 0.0f
            )
            BlurStylePreset.WINDOWS_11_MICA -> copy(
                blurPreset = preset,
                themeMode = if (preferDarkGlass) AppThemeMode.GLASS_DARK else AppThemeMode.GLASS_LIGHT,
                colorPalette = AppColorPalette.OCEAN,
                cardStyle = CardStylePreset.OUTLINED,
                cornerStyle = CornerStylePreset.ROUNDED,
                glassMaterialStyle = GlassMaterialStyle.WINDOWS_11_ACRYLIC,
                glassReflectionStrength = 0.64f,
                blurRadiusDp = 30f,
                glassSurfaceAlpha = 0.72f,
                glassBorderAlpha = 0.36f,
                backdropIntensity = 1.22f,
                blurTintStrength = 0.14f,
                navBarStyle = NavBarStylePreset.GLASS_DOCK,
                navIndicatorStyle = NavIndicatorStylePreset.ROUNDED_SQUARE,
                navSlideEffect = NavBarSlideEffectPreset.SILK_CAPSULE,
                frameStyle = FrameStylePreset.GLASS_FROST,
                frameColorPreset = FrameColorPreset.AUTO_THEME,
                frameWidthDp = 1.15f,
                frameGlowStrength = 0.24f,
                popupGlassTheme = PopupGlassThemePreset.WINDOWS_11_MICA,
                blurCardsEnabled = false,
                blurNavBarEnabled = true,
                blurBackdropEnabled = true
            )
            BlurStylePreset.IPHONE_IOS_BLUR -> copy(
                blurPreset = preset,
                themeMode = if (preferDarkGlass) AppThemeMode.GLASS_DARK else AppThemeMode.GLASS_LIGHT,
                colorPalette = AppColorPalette.INDIGO,
                cardStyle = CardStylePreset.OUTLINED,
                cornerStyle = CornerStylePreset.PILL,
                glassMaterialStyle = GlassMaterialStyle.IPHONE_VIBRANCY,
                glassReflectionStrength = 0.82f,
                blurRadiusDp = 36f,
                glassSurfaceAlpha = 0.64f,
                glassBorderAlpha = 0.46f,
                backdropIntensity = 1.36f,
                blurTintStrength = 0.16f,
                navBarStyle = NavBarStylePreset.FLOATING_PILL,
                navIndicatorStyle = NavIndicatorStylePreset.PILL_CAPSULE,
                navSlideEffect = NavBarSlideEffectPreset.LIQUID_GLASS,
                frameStyle = FrameStylePreset.GLASS_FROST,
                frameColorPreset = FrameColorPreset.FROST_WHITE,
                frameWidthDp = 1.15f,
                frameGlowStrength = 0.28f,
                popupGlassTheme = PopupGlassThemePreset.IPHONE_IOS_GLASS,
                blurCardsEnabled = false,
                blurNavBarEnabled = true,
                blurBackdropEnabled = true
            )
            BlurStylePreset.HARMONY_OS_BLUR -> copy(
                blurPreset = preset,
                themeMode = if (preferDarkGlass) AppThemeMode.GLASS_DARK else AppThemeMode.GLASS_LIGHT,
                colorPalette = AppColorPalette.OCEAN,
                cardStyle = CardStylePreset.OUTLINED,
                cornerStyle = CornerStylePreset.PILL,
                glassMaterialStyle = GlassMaterialStyle.HARMONY_OS_FROST,
                glassReflectionStrength = 0.72f,
                blurRadiusDp = 32f,
                glassSurfaceAlpha = 0.68f,
                glassBorderAlpha = 0.40f,
                backdropIntensity = 1.28f,
                blurTintStrength = 0.18f,
                navBarStyle = NavBarStylePreset.SPLIT_ISLAND,
                navIndicatorStyle = NavIndicatorStylePreset.GLOW_AURA,
                navSlideEffect = NavBarSlideEffectPreset.AURORA_TRAIL,
                frameStyle = FrameStylePreset.GLASS_FROST,
                frameColorPreset = FrameColorPreset.PRIMARY_ACCENT,
                frameWidthDp = 1.20f,
                frameGlowStrength = 0.30f,
                popupGlassTheme = PopupGlassThemePreset.HARMONY_OS_FROST,
                blurCardsEnabled = false,
                blurNavBarEnabled = true,
                blurBackdropEnabled = true
            )
            BlurStylePreset.SOFT_FROST -> copy(
            blurPreset = preset,
            glassMaterialStyle = GlassMaterialStyle.SATIN_MATTE,
            glassReflectionStrength = 0.28f,
            blurRadiusDp = 10f,
            glassSurfaceAlpha = 0.86f,
            glassBorderAlpha = 0.18f,
            backdropIntensity = 1.0f,
            blurTintStrength = 0.10f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.CRYSTAL_GLASS -> copy(
            blurPreset = preset,
            cardStyle = CardStylePreset.GLASS,
            glassMaterialStyle = GlassMaterialStyle.GLOSSY_SHEEN,
            glassReflectionStrength = 0.55f,
            blurRadiusDp = 18f,
            glassSurfaceAlpha = 0.72f,
            glassBorderAlpha = 0.30f,
            backdropIntensity = 1.2f,
            blurTintStrength = 0.18f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.DEEP_FROST -> copy(
            blurPreset = preset,
            cardStyle = CardStylePreset.FROSTED_GLASS,
            glassMaterialStyle = GlassMaterialStyle.SATIN_MATTE,
            glassReflectionStrength = 0.42f,
            blurRadiusDp = 28f,
            glassSurfaceAlpha = 0.62f,
            glassBorderAlpha = 0.36f,
            backdropIntensity = 1.35f,
            blurTintStrength = 0.24f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.LIQUID_AURORA -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.AURORA_GLASS,
            cardStyle = CardStylePreset.GRADIENT_GLASS,
            glassMaterialStyle = GlassMaterialStyle.GLOSSY_SHEEN,
            glassReflectionStrength = 0.65f,
            ambientMotion = AmbientMotionStyle.AURORA_DRIFT,
            blurRadiusDp = 34f,
            glassSurfaceAlpha = 0.54f,
            glassBorderAlpha = 0.40f,
            backdropIntensity = 1.5f,
            blurTintStrength = 0.30f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.AURORA_VELVET -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.GLASS_DARK,
            cardStyle = CardStylePreset.GRADIENT_GLASS,
            glassMaterialStyle = GlassMaterialStyle.SATIN_MATTE,
            glassReflectionStrength = 0.54f,
            popupGlassTheme = PopupGlassThemePreset.VELVET_GLASS,
            blurRadiusDp = 30f,
            glassSurfaceAlpha = 0.62f,
            glassBorderAlpha = 0.34f,
            backdropIntensity = 1.38f,
            blurTintStrength = 0.26f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.SAPPHIRE_FROST -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.GLASS_DARK,
            colorPalette = AppColorPalette.OCEAN,
            cardStyle = CardStylePreset.FROSTED_GLASS,
            glassMaterialStyle = GlassMaterialStyle.ICE_CRYSTAL,
            glassReflectionStrength = 0.60f,
            popupGlassTheme = PopupGlassThemePreset.SAPPHIRE_ICE,
            blurRadiusDp = 28f,
            glassSurfaceAlpha = 0.64f,
            glassBorderAlpha = 0.38f,
            backdropIntensity = 1.35f,
            blurTintStrength = 0.22f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.GOLDEN_MIST -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.GLASS_LIGHT,
            colorPalette = AppColorPalette.GOLD,
            cardStyle = CardStylePreset.GRADIENT_GLASS,
            glassMaterialStyle = GlassMaterialStyle.GLOSSY_SHEEN,
            glassReflectionStrength = 0.56f,
            popupGlassTheme = PopupGlassThemePreset.SUNSET_AMBER,
            blurRadiusDp = 24f,
            glassSurfaceAlpha = 0.72f,
            glassBorderAlpha = 0.32f,
            backdropIntensity = 1.25f,
            blurTintStrength = 0.20f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.ROSE_CRYSTAL -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.GLASS_LIGHT,
            colorPalette = AppColorPalette.ROSE,
            cardStyle = CardStylePreset.FROSTED_GLASS,
            glassMaterialStyle = GlassMaterialStyle.ICE_CRYSTAL,
            glassReflectionStrength = 0.62f,
            popupGlassTheme = PopupGlassThemePreset.ROSE_QUARTZ,
            blurRadiusDp = 26f,
            glassSurfaceAlpha = 0.68f,
            glassBorderAlpha = 0.36f,
            backdropIntensity = 1.30f,
            blurTintStrength = 0.22f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.SMOKED_GLASS -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.DARK,
            cardStyle = CardStylePreset.GLASS,
            glassMaterialStyle = GlassMaterialStyle.SATIN_MATTE,
            glassReflectionStrength = 0.30f,
            blurRadiusDp = 22f,
            glassSurfaceAlpha = 0.58f,
            glassBorderAlpha = 0.24f,
            backdropIntensity = 1.15f,
            blurTintStrength = 0.14f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.FROSTED_MILK -> copy(
            blurPreset = preset,
            cardStyle = CardStylePreset.FROSTED_GLASS,
            glassMaterialStyle = GlassMaterialStyle.ICE_CRYSTAL,
            glassReflectionStrength = 0.48f,
            frameColorPreset = FrameColorPreset.FROST_WHITE,
            blurRadiusDp = 24f,
            glassSurfaceAlpha = 0.78f,
            glassBorderAlpha = 0.38f,
            backdropIntensity = 1.10f,
            blurTintStrength = 0.08f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.PRISM_GLASS -> copy(
            blurPreset = preset,
            cardStyle = CardStylePreset.GRADIENT_GLASS,
            glassMaterialStyle = GlassMaterialStyle.PRISMATIC,
            glassReflectionStrength = 0.75f,
            frameStyle = FrameStylePreset.GRADIENT_LUXE,
            frameColorPreset = FrameColorPreset.RAINBOW_GRADIENT,
            blurRadiusDp = 26f,
            glassSurfaceAlpha = 0.60f,
            glassBorderAlpha = 0.42f,
            backdropIntensity = 1.45f,
            blurTintStrength = 0.26f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.NEON_GLASS -> copy(
            blurPreset = preset,
            themeMode = AppThemeMode.NEON_CYBER,
            cardStyle = CardStylePreset.NEON_CARD,
            glassMaterialStyle = GlassMaterialStyle.GLOSSY_SHEEN,
            glassReflectionStrength = 0.62f,
            frameStyle = FrameStylePreset.NEON_GLOW,
            frameColorPreset = FrameColorPreset.NEON_CYAN,
            framePressEffect = FramePressEffectPreset.NEON_FLASH,
            blurRadiusDp = 20f,
            glassSurfaceAlpha = 0.64f,
            glassBorderAlpha = 0.45f,
            backdropIntensity = 1.45f,
            blurTintStrength = 0.28f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.ULTRA_CLEAR -> copy(
            blurPreset = preset,
            cardStyle = CardStylePreset.GLASS,
            glassMaterialStyle = GlassMaterialStyle.ICE_CRYSTAL,
            glassReflectionStrength = 0.70f,
            blurRadiusDp = 40f,
            glassSurfaceAlpha = 0.42f,
            glassBorderAlpha = 0.34f,
            backdropIntensity = 1.55f,
            blurTintStrength = 0.16f,
            blurCardsEnabled = true,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true
        )
        BlurStylePreset.CUSTOM -> copy(blurPreset = preset)
        }
    }
}

data class StaffSessionPreferences(
    val isLoggedIn: Boolean = false,
    val firebaseUid: String = "",
    val role: WorkspaceRole = WorkspaceRole.SUPER_USER,
    val staffAccountId: String = "SUPER_USER",
    val username: String = "",
    val displayName: String = "",
    val parentAccountId: String = ""
)

enum class CreditMarginBasis(val labelId: String, val subtitle: String) {
    FROM_CASH_PRICE("Dari Harga / Pokok", "Bunga dihitung dari harga tunai / pokok penuh"),
    FROM_FINANCED_PRINCIPAL("Dari Sisa Setelah DP", "Bunga dihitung dari sisa pokok setelah dikurangi DP")
}

data class CalculatorRatePreferences(
    val dailyPercentPerDay: Double = 0.5,
    val weeklyPercentPer7Days: Double = 6.5,
    val monthlyPercentPer30Days: Double = 16.0,
    val selectedFrequency: InstallmentFrequency = InstallmentFrequency.MONTHLY,
    val marginBasis: CreditMarginBasis = CreditMarginBasis.FROM_CASH_PRICE,
    val roundToThousand: Boolean = false
) {
    fun rateFor(frequency: InstallmentFrequency): Double = when (frequency) {
        InstallmentFrequency.DAILY -> dailyPercentPerDay
        InstallmentFrequency.WEEKLY -> weeklyPercentPer7Days
        InstallmentFrequency.MONTHLY -> monthlyPercentPer30Days
    }

    fun periodUnitLabel(frequency: InstallmentFrequency): String = when (frequency) {
        InstallmentFrequency.DAILY -> "per 1 hari"
        InstallmentFrequency.WEEKLY -> "per 7 hari"
        InstallmentFrequency.MONTHLY -> "per 30 hari"
    }

    fun withRate(frequency: InstallmentFrequency, rate: Double): CalculatorRatePreferences {
        val safe = rate.coerceIn(0.0, 500.0)
        return when (frequency) {
            InstallmentFrequency.DAILY -> copy(dailyPercentPerDay = safe)
            InstallmentFrequency.WEEKLY -> copy(weeklyPercentPer7Days = safe)
            InstallmentFrequency.MONTHLY -> copy(monthlyPercentPer30Days = safe)
        }
    }

    companion object {
        fun formatRateNumber(rate: Double): String {
            val formatted = String.format(java.util.Locale.US, "%.2f", rate)
                .trimEnd('0')
                .trimEnd('.')
            return if (formatted.isEmpty()) "0" else formatted
        }
    }
}

/**
 * High-speed reactive preferences store powered by Tencent MMKV (native mmap) + singleton [StateFlow].
 *
 * All reads hit in-memory StateFlow / native mmap in microseconds with zero cold-start flicker,
 * and every write atomically updates both MMKV and the shared process-wide StateFlows so every
 * screen and ViewModel reacts instantaneously.
 */
class AppCustomizationStore(context: Context) {
    private val appContext = context.applicationContext
    private val stateHolder: SharedStateHolder = getOrCreateStateHolder(appContext)
    private val kv: MmkvKvBucket get() = stateHolder.kv

    private object Keys {
        const val MMKV_SEEDED_V1 = "_mmkv_seeded_v1"

        // Appearance + Deep Color + Deep Blur + Smoothness
        const val THEME_MODE = "app_theme_mode"
        const val COLOR_PALETTE = "app_color_palette"
        const val CUSTOM_HUE = "app_custom_hue"
        const val CUSTOM_SATURATION = "app_custom_saturation"
        const val CUSTOM_LIGHTNESS = "app_custom_lightness"
        const val CUSTOM_SECONDARY_HUE = "app_custom_secondary_hue"
        const val COLOR_HARMONY = "app_color_harmony"
        const val COLOR_VIBRANCY = "app_color_vibrancy"
        const val SURFACE_TINT_STRENGTH = "app_surface_tint_strength"
        const val CONTRAST_BOOST = "app_contrast_boost"
        const val MODE_ACCENT_TINT = "app_mode_accent_tint"
        const val FONT_CHOICE = "app_font_choice"
        const val FONT_SCALE = "app_font_scale"
        const val ICON_PACK = "app_icon_pack"
        const val BUTTON_ICON_PACK = "app_button_icon_pack"
        const val BUTTON_ICON_BADGE = "app_button_icon_badge"
        const val BUTTON_SIZE = "app_button_size"
        const val CORNER_STYLE = "app_corner_style"
        const val CARD_STYLE = "app_card_style"
        const val LAYOUT_DENSITY = "app_layout_density"
        const val NAV_BAR_STYLE = "app_nav_bar_style"
        const val NAV_DOCK_SYMMETRICAL = "app_nav_dock_symmetrical"
        const val NAV_DOCK_CURVED = "app_nav_dock_curved"
        const val NAV_INDICATOR_STYLE = "app_nav_indicator_style"
        const val NAV_SLIDE_EFFECT = "app_nav_slide_effect"
        const val NAV_BAR_ELEVATION = "app_nav_bar_elevation"
        const val BACKDROP_STYLE = "app_backdrop_style"
        const val FLOATING_LAYER_STYLE = "app_floating_layer_style"
        const val FLOATING_SURFACE_SHAPE = "app_floating_surface_shape"
        const val FLOATING_ELEVATION_DP = "app_floating_elevation_dp"
        const val FLOATING_LAYER_OPACITY = "app_floating_layer_opacity"
        const val FOLLOW_SYSTEM_AUTO_THEME = "app_follow_system_auto_theme"
        const val FRAME_STYLE = "app_frame_style"
        const val FRAME_COLOR = "app_frame_color"
        const val FRAME_WIDTH = "app_frame_width"
        const val FRAME_GLOW = "app_frame_glow"
        const val FRAME_PRESS_EFFECT = "app_frame_press_effect"
        const val ANIMATION_PRESET = "app_animation_preset"
        const val ANIMATION_SPEED = "app_animation_speed"
        const val SMOOTHNESS_PRESET = "app_smoothness_preset"
        const val HIGH_FRAME_RATE = "app_high_frame_rate"
        const val AMBIENT_MOTION = "app_ambient_motion"
        const val STAGGERED_LIST = "app_staggered_list"
        const val ANIMATED_COUNTER = "app_animated_counter"
        const val HERO_SHIMMER = "app_hero_shimmer"
        const val PRESS_BOUNCE = "app_press_bounce"
        const val NAV_ICON_BOUNCE = "app_nav_icon_bounce"
        const val BLUR_PRESET = "app_blur_preset"
        const val GLASS_MATERIAL = "app_glass_material"
        const val GLASS_REFLECTION = "app_glass_reflection"
        const val BLUR_RADIUS = "app_blur_radius"
        const val GLASS_ALPHA = "app_glass_alpha"
        const val GLASS_BORDER_ALPHA = "app_glass_border_alpha"
        const val BACKDROP_INTENSITY = "app_backdrop_intensity"
        const val BLUR_TINT_STRENGTH = "app_blur_tint_strength"
        const val BLUR_CARDS = "app_blur_cards"
        const val BLUR_NAV_BAR = "app_blur_nav_bar"
        const val BLUR_BACKDROP = "app_blur_backdrop"
        const val POPUP_GLASS_THEME = "app_popup_glass_theme"
        const val POPUP_BLUR_INTENSITY = "app_popup_blur_intensity"
        const val POPUP_GLASS_OPACITY = "app_popup_glass_opacity"
        const val POPUP_MONET_TINT = "app_popup_monet_tint"
        const val TOP_BOUNDARY_SHAPE = "app_top_boundary_shape"
        const val TOP_BOUNDARY_EDGE = "app_top_boundary_edge"
        const val TOP_BOUNDARY_HANDLE = "app_top_boundary_handle"
        const val TOP_BOUNDARY_EFFECT = "app_top_boundary_effect"
        const val TOP_BOUNDARY_DEPTH = "app_top_boundary_depth"
        const val TOP_BOUNDARY_THICKNESS = "app_top_boundary_thickness"
        const val TOP_BOUNDARY_GLOW = "app_top_boundary_glow"
        const val HAPTIC_FEEDBACK = "app_haptic_feedback"
        const val HIDE_BALANCES = "app_hide_balances"
        const val KEEP_SCREEN_ON = "app_keep_screen_on"
        const val SHOW_DASHBOARD_CHART = "app_show_dashboard_chart"
        const val SHOW_QUICK_ACTIONS = "app_show_quick_actions"

        // Sound effects
        const val SND_ENABLED = "snd_enabled"
        const val SND_VOLUME = "snd_volume"
        const val SND_PACK = "snd_pack"
        const val SND_SEPARATE_MODE = "snd_separate_mode"
        const val SND_NAV_ON = "snd_nav_on"
        const val SND_NAV_CLIP = "snd_nav_clip"
        const val SND_MODE_ON = "snd_mode_on"
        const val SND_MODE_CLIP = "snd_mode_clip"
        const val SND_PAY_ON = "snd_pay_on"
        const val SND_PAY_CLIP = "snd_pay_clip"
        const val SND_LUNAS_ON = "snd_lunas_on"
        const val SND_LUNAS_CLIP = "snd_lunas_clip"
        const val SND_SAVE_ON = "snd_save_on"
        const val SND_SAVE_CLIP = "snd_save_clip"
        const val SND_CALC_ON = "snd_calc_on"
        const val SND_CALC_CLIP = "snd_calc_clip"
        const val SND_NOTIF_ON = "snd_notif_on"
        const val SND_NOTIF_CLIP = "snd_notif_clip"
        const val SND_WARN_ON = "snd_warn_on"
        const val SND_WARN_CLIP = "snd_warn_clip"

        // Master Super User Security
        const val MSEC_PASS_HASH = "msec_master_pass_hash"
        const val MSEC_PIN_ENABLED = "msec_pin_enabled"
        const val MSEC_PIN_HASH = "msec_pin_hash"
        const val MSEC_REQUIRE_PIN_SENSITIVE = "msec_require_pin_sensitive"
        const val MSEC_AUTO_LOCK_MIN = "msec_auto_lock_min"
        const val MSEC_SCREEN_SECURE = "msec_screen_secure"
        const val MSEC_FAILED_ATTEMPTS = "msec_failed_attempts"
        const val MSEC_LOCKOUT_UNTIL = "msec_lockout_until"
        const val MSEC_AUDIT_JSON = "msec_audit_json"

        // Receipt display
        const val REC_LOGO = "rec_show_logo"
        const val REC_CONTACT = "rec_show_contact"
        const val REC_NUMBER = "rec_show_number"
        const val REC_CUSTOMER = "rec_show_customer"
        const val REC_BILLING = "rec_show_billing"
        const val REC_REMAINING = "rec_show_remaining"
        const val REC_DUE_DATE = "rec_show_due_date"
        const val REC_OFFICER = "rec_show_officer"
        const val REC_NOTES = "rec_show_notes"
        const val REC_FOOTER = "rec_show_footer"
        const val REC_FONT_SIZE = "rec_font_size"
        const val REC_FONT_STYLE = "rec_font_style"
        const val REC_PAPER_THEME = "rec_paper_theme"
        const val REC_DIVIDER_STYLE = "rec_divider_style"
        const val REC_ELEMENT_STYLES_JSON = "rec_element_styles_json"

        // Staff session
        const val SESSION_LOGGED_IN = "staff_session_logged_in"
        const val SESSION_FIREBASE_UID = "staff_session_firebase_uid"
        const val SESSION_ROLE = "staff_session_role"
        const val SESSION_ACCOUNT_ID = "staff_session_account_id"
        const val SESSION_USERNAME = "staff_session_username"
        const val SESSION_DISPLAY_NAME = "staff_session_display_name"
        const val SESSION_PARENT_ID = "staff_session_parent_id"
        const val SESSION_VERSION = "staff_session_version"

        // App Operating Mode (Kredit vs Hutang Piutang) + Master Super Admin Mode
        const val APP_OPERATING_MODE = "app_operating_mode"
        const val SUPER_ADMIN_MODE_ACTIVE = "super_admin_mode_active"

        // Calculator Single Source of Truth (Harian / 1 hari, Mingguan / 7 hari, Bulanan / 30 hari)
        const val CALC_DAILY_RATE = "calc_daily_rate_per_1_day"
        const val CALC_WEEKLY_RATE = "calc_weekly_rate_per_7_days"
        const val CALC_MONTHLY_RATE = "calc_monthly_rate_per_30_days"
        const val CALC_FREQUENCY = "calc_selected_frequency"
        const val CALC_MARGIN_BASIS = "calc_margin_basis"
        const val CALC_ROUND_THOUSAND = "calc_round_thousand"

        // Unified Theme Packages (Paket Tema)
        const val THEME_PKG_ACTIVE_ID = "theme_pkg_active_id"
        const val THEME_PKG_CUSTOM_JSON = "theme_pkg_custom_json"
        const val THEME_PKG_REMOVED_BUILTINS = "theme_pkg_removed_builtins"
        const val THEME_PKG_PERMANENTLY_DELETED = "theme_pkg_permanently_deleted"

        // Unified Gesture & Scroll Presets (50 Presets + Deep Tuning)
        const val GESTURE_PRESET_ACTIVE_ID = "gesture_preset_active_id"
        const val GESTURE_ACTIVE_CONFIG_JSON = "gesture_active_config_json"
        const val GESTURE_PRESET_CUSTOM_JSON = "gesture_preset_custom_json"
        const val GESTURE_PRESET_DELETED_IDS = "gesture_preset_deleted_ids"

        // One-time migration to make Gestur AI + Tema AI the active defaults
        const val AI_DEFAULT_SUITE_MIGRATED_V1 = "ai_default_suite_migrated_v1"
    }

    val appearanceFlow: StateFlow<AppAppearancePreferences>
        get() = stateHolder.appearanceState.asStateFlow()

    val soundPreferencesFlow: StateFlow<AppSoundPreferences>
        get() = stateHolder.soundState.asStateFlow()

    val masterSecurityFlow: StateFlow<MasterSecurityPreferences>
        get() = stateHolder.masterSecurityState.asStateFlow()

    val receiptDisplayFlow: StateFlow<ReceiptDisplayPreferences>
        get() = stateHolder.receiptDisplayState.asStateFlow()

    val staffSessionFlow: StateFlow<StaffSessionPreferences>
        get() = stateHolder.staffSessionState.asStateFlow()

    val selectedAppModeFlow: StateFlow<AppOperatingMode>
        get() = stateHolder.selectedAppModeState.asStateFlow()

    val superAdminModeActiveFlow: StateFlow<Boolean>
        get() = stateHolder.superAdminModeActiveState.asStateFlow()

    val calculatorRatesFlow: StateFlow<CalculatorRatePreferences>
        get() = stateHolder.calculatorRatesState.asStateFlow()

    val themePackageLibraryFlow: StateFlow<ThemePackageLibraryState>
        get() = stateHolder.themePackageLibraryState.asStateFlow()

    val gestureScrollLibraryFlow: StateFlow<GestureScrollLibraryState>
        get() = stateHolder.gestureScrollLibraryState.asStateFlow()

    suspend fun saveAppearance(prefs: AppAppearancePreferences) {
        val sanitized = writeAppearanceToBucket(kv, prefs)
        stateHolder.appearanceState.value = sanitized
    }

    suspend fun saveSoundPreferences(prefs: AppSoundPreferences) {
        val sanitized = writeSoundToBucket(kv, prefs)
        stateHolder.soundState.value = sanitized
    }

    suspend fun resetSoundPreferences() {
        saveSoundPreferences(AppSoundPreferences())
    }

    suspend fun saveMasterSecurity(prefs: MasterSecurityPreferences) {
        setFullScreenSecureSync(appContext, prefs.screenSecurityFlagEnabled)
        val sanitized = writeMasterSecurityToBucket(kv, prefs)
        stateHolder.masterSecurityState.value = sanitized
    }

    /**
     * Atomically reads and updates [MasterSecurityPreferences] inside a single synchronized MMKV lock
     * so concurrent callers can never clobber PIN, password, or FLAG_SECURE state.
     */
    suspend fun updateMasterSecurity(
        transform: (MasterSecurityPreferences) -> MasterSecurityPreferences
    ): MasterSecurityPreferences {
        val updated = kv.withLock {
            val current = readMasterSecurityFromBucket(kv)
            val next = transform(current)
            writeMasterSecurityToBucket(kv, next)
        }
        stateHolder.masterSecurityState.value = updated
        setFullScreenSecureSync(appContext, updated.screenSecurityFlagEnabled)
        return updated
    }

    suspend fun recordMasterLoginFailure(
        actionDetail: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Int, Long> {
        var newAttempts = 1
        var newLockout = 0L
        val updated = kv.withLock {
            val current = readMasterSecurityFromBucket(kv)
            newAttempts = current.failedLoginAttempts + 1
            val lockDuration = MasterSecurityManager.computeLockoutDurationMillis(newAttempts)
            newLockout = if (lockDuration > 0L) nowMillis + lockDuration else current.lockoutUntilMillis
            val nextAudit = MasterSecurityManager.appendAuditLog(
                existingJson = current.auditLogJson,
                action = "Login Gagal (#$newAttempts)",
                detail = actionDetail,
                success = false,
                timestampMillis = nowMillis
            )
            kv.write {
                putInt(Keys.MSEC_FAILED_ATTEMPTS, newAttempts)
                putLong(Keys.MSEC_LOCKOUT_UNTIL, newLockout)
                putString(Keys.MSEC_AUDIT_JSON, nextAudit)
            }
            current.copy(
                failedLoginAttempts = newAttempts,
                lockoutUntilMillis = newLockout,
                auditLogJson = nextAudit
            )
        }
        stateHolder.masterSecurityState.value = updated
        return newAttempts to newLockout
    }

    suspend fun resetMasterLoginFailures(
        actionDetail: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val updated = kv.withLock {
            val current = readMasterSecurityFromBucket(kv)
            val nextAudit = MasterSecurityManager.appendAuditLog(
                existingJson = current.auditLogJson,
                action = "Login Super User Utama",
                detail = actionDetail,
                success = true,
                timestampMillis = nowMillis
            )
            kv.write {
                putInt(Keys.MSEC_FAILED_ATTEMPTS, 0)
                putLong(Keys.MSEC_LOCKOUT_UNTIL, 0L)
                putString(Keys.MSEC_AUDIT_JSON, nextAudit)
            }
            current.copy(
                failedLoginAttempts = 0,
                lockoutUntilMillis = 0L,
                auditLogJson = nextAudit
            )
        }
        stateHolder.masterSecurityState.value = updated
    }

    suspend fun appendMasterAuditEvent(action: String, detail: String, success: Boolean = true) {
        val updated = kv.withLock {
            val current = readMasterSecurityFromBucket(kv)
            val nextAudit = MasterSecurityManager.appendAuditLog(
                existingJson = current.auditLogJson,
                action = action,
                detail = detail,
                success = success
            )
            kv.write { putString(Keys.MSEC_AUDIT_JSON, nextAudit) }
            current.copy(auditLogJson = nextAudit)
        }
        stateHolder.masterSecurityState.value = updated
    }

    suspend fun clearMasterAuditLog() {
        val updated = kv.withLock {
            kv.write { putString(Keys.MSEC_AUDIT_JSON, "[]") }
            readMasterSecurityFromBucket(kv)
        }
        stateHolder.masterSecurityState.value = updated
    }

    suspend fun toggleHideBalances(hide: Boolean) {
        val updated = kv.withLock {
            kv.write { putBoolean(Keys.HIDE_BALANCES, hide) }
            stateHolder.appearanceState.value.copy(hideBalancesOnDashboard = hide)
        }
        stateHolder.appearanceState.value = updated
    }

    suspend fun resetAppearance() {
        saveAppearance(AppAppearancePreferences())
    }

    suspend fun installAndApplyThemePackage(pkg: ThemePackage) {
        val isGesturAiActive = stateHolder.gestureScrollLibraryState.value.activePresetId == GestureScrollPresetManager.ID_GESTUR_AI
        val effectivePkg = if (pkg.id == ThemePackageManager.ID_TEMA_AI) {
            ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                context = appContext,
                isGestureAiActive = isGesturAiActive,
                basePreferences = stateHolder.appearanceState.value
            )
        } else {
            pkg
        }
        saveAppearance(effectivePkg.appearance)
        saveSoundPreferences(effectivePkg.sound)
        val library = kv.withLock {
            kv.write {
                if (effectivePkg.id !in ThemePackageManager.BUILT_IN_IDS && effectivePkg.id !in CuratedThemePackages.EXTRA_PACKAGE_IDS) {
                    val existing = ThemePackageManager.decodeCustomPackagesJson(kv.getStringOrNull(Keys.THEME_PKG_CUSTOM_JSON))
                        .filterNot { it.id == effectivePkg.id }
                    putString(Keys.THEME_PKG_CUSTOM_JSON, ThemePackageManager.encodeCustomPackagesJson(existing + effectivePkg))
                }
                putString(Keys.THEME_PKG_ACTIVE_ID, effectivePkg.id)
            }
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = library
        if (isGesturAiActive) {
            syncGesturAiHardwareAdaptation()
        }
    }

    suspend fun uninstallThemePackage(packageId: String) {
        // Built-in Tema AI, Terang & Gelap CANNOT be deleted
        if (packageId in ThemePackageManager.BUILT_IN_IDS) return

        var wasActive = false
        val library = kv.withLock {
            val currentActive = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
            if (currentActive == packageId) {
                wasActive = true
            }
            kv.write {
                if (packageId in CuratedThemePackages.EXTRA_PACKAGE_IDS) {
                    val deleted = kv.getString(Keys.THEME_PKG_PERMANENTLY_DELETED, "")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toMutableSet()
                    deleted.add(packageId)
                    putString(Keys.THEME_PKG_PERMANENTLY_DELETED, deleted.joinToString(","))
                }
                val remaining = ThemePackageManager.decodeCustomPackagesJson(kv.getStringOrNull(Keys.THEME_PKG_CUSTOM_JSON))
                    .filterNot { it.id == packageId }
                putString(Keys.THEME_PKG_CUSTOM_JSON, ThemePackageManager.encodeCustomPackagesJson(remaining))

                if (wasActive) {
                    putString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
                }
            }
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = library
        if (wasActive) {
            val isGesturAiActive = stateHolder.gestureScrollLibraryState.value.activePresetId == GestureScrollPresetManager.ID_GESTUR_AI
            val aiTema = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                context = appContext,
                isGestureAiActive = isGesturAiActive,
                basePreferences = stateHolder.appearanceState.value
            )
            saveAppearance(aiTema.appearance)
            saveSoundPreferences(aiTema.sound)
            if (isGesturAiActive) {
                syncGesturAiHardwareAdaptation()
            }
        }
    }

    suspend fun deleteAllNonBuiltInThemePackages() {
        var resetNeeded = false
        val library = kv.withLock {
            val currentActive = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
            kv.write {
                putString(Keys.THEME_PKG_CUSTOM_JSON, "[]")
                putString(Keys.THEME_PKG_PERMANENTLY_DELETED, CuratedThemePackages.EXTRA_PACKAGE_IDS.joinToString(","))
                if (currentActive !in ThemePackageManager.BUILT_IN_IDS) {
                    resetNeeded = true
                    putString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
                }
            }
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = library
        if (resetNeeded) {
            val isGesturAiActive = stateHolder.gestureScrollLibraryState.value.activePresetId == GestureScrollPresetManager.ID_GESTUR_AI
            val aiTema = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                context = appContext,
                isGestureAiActive = isGesturAiActive,
                basePreferences = stateHolder.appearanceState.value
            )
            saveAppearance(aiTema.appearance)
            saveSoundPreferences(aiTema.sound)
            if (isGesturAiActive) {
                syncGesturAiHardwareAdaptation()
            }
        }
    }

    suspend fun importThemePackage(pkg: ThemePackage, applyImmediately: Boolean = true) {
        val library = kv.withLock {
            kv.write {
                val existing = ThemePackageManager.decodeCustomPackagesJson(kv.getStringOrNull(Keys.THEME_PKG_CUSTOM_JSON))
                    .filterNot { it.id == pkg.id }
                putString(Keys.THEME_PKG_CUSTOM_JSON, ThemePackageManager.encodeCustomPackagesJson(existing + pkg))
                if (applyImmediately) {
                    putString(Keys.THEME_PKG_ACTIVE_ID, pkg.id)
                }
            }
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = library
        if (applyImmediately) {
            saveAppearance(pkg.appearance)
            saveSoundPreferences(pkg.sound)
        }
    }

    suspend fun restoreBuiltInThemePackages() {
        val library = kv.withLock {
            kv.write { putString(Keys.THEME_PKG_REMOVED_BUILTINS, "") }
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = library
    }

    suspend fun applyGestureScrollPreset(preset: GestureScrollPreset) {
        val isTemaAiActive = stateHolder.themePackageLibraryState.value.activePackageId == ThemePackageManager.ID_TEMA_AI
        val adaptedIfAi = if (preset.id == GestureScrollPresetManager.ID_GESTUR_AI) {
            GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                context = appContext,
                temaAiSynergyActive = isTemaAiActive
            ).config
        } else {
            preset.config
        }
        val sanitizedConfig = GestureScrollPresetManager.sanitizeConfig(adaptedIfAi)
        val library = kv.withLock {
            kv.write {
                if (!preset.isBuiltIn &&
                    !GestureScrollPresetManager.isPermanentBuiltIn(preset.id) &&
                    preset.id !in GestureScrollPresetManager.CURATED_49_IDS
                ) {
                    val existing = GestureScrollPresetManager.decodeCustomPresetsJson(
                        kv.getStringOrNull(Keys.GESTURE_PRESET_CUSTOM_JSON)
                    ).filterNot { it.id == preset.id }
                    putString(
                        Keys.GESTURE_PRESET_CUSTOM_JSON,
                        GestureScrollPresetManager.encodeCustomPresetsJson(existing + preset.copy(config = sanitizedConfig))
                    )
                }
                putString(Keys.GESTURE_PRESET_ACTIVE_ID, preset.id)
                putString(
                    Keys.GESTURE_ACTIVE_CONFIG_JSON,
                    GestureScrollPresetManager.encodeConfig(sanitizedConfig).toString()
                )
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
        if (isTemaAiActive) {
            syncTemaAiHardwareAdaptation()
        }
    }

    /**
     * Saat preset spesial "Gestur AI" aktif, kalibrasi ulang seluruh parameter 5-domain
     * secara otomatis mengikuti kemampuan maksimal hardware HP saat ini (Hz layar, Core CPU, RAM, DPI)
     * dan membuka profil Sinergi Maksimal saat "Tema AI" juga aktif.
     */
    suspend fun syncGesturAiHardwareAdaptation(): GestureScrollPreferences {
        val isTemaAiActive = stateHolder.themePackageLibraryState.value.activePackageId == ThemePackageManager.ID_TEMA_AI
        val adaptedPreset = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
            context = appContext,
            temaAiSynergyActive = isTemaAiActive
        )
        val sanitized = GestureScrollPresetManager.sanitizeConfig(adaptedPreset.config)
        val library = kv.withLock {
            val currentActive = kv.getString(
                Keys.GESTURE_PRESET_ACTIVE_ID,
                GestureScrollPresetManager.ID_GESTUR_AI
            )
            if (currentActive == GestureScrollPresetManager.ID_GESTUR_AI) {
                kv.write {
                    putString(
                        Keys.GESTURE_ACTIVE_CONFIG_JSON,
                        GestureScrollPresetManager.encodeConfig(sanitized).toString()
                    )
                }
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
        return library.activeConfig
    }

    /**
     * Saat preset spesial "Tema AI" aktif, kalibrasi ulang seluruh parameter tampilan & GPU
     * secara otomatis mengikuti kemampuan maksimal hardware HP dan status sinergi dengan "Gestur AI".
     */
    suspend fun syncTemaAiHardwareAdaptation(): AppAppearancePreferences {
        val isGesturAiActive = stateHolder.gestureScrollLibraryState.value.activePresetId == GestureScrollPresetManager.ID_GESTUR_AI
        val currentActiveTheme = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
        if (currentActiveTheme == ThemePackageManager.ID_TEMA_AI) {
            val adaptedPkg = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                context = appContext,
                isGestureAiActive = isGesturAiActive,
                basePreferences = stateHolder.appearanceState.value
            )
            if (adaptedPkg.appearance != stateHolder.appearanceState.value) {
                saveAppearance(adaptedPkg.appearance)
            }
        }
        val refreshedLibrary = kv.withLock {
            readThemePackageLibraryFromBucket(kv, appContext)
        }
        stateHolder.themePackageLibraryState.value = refreshedLibrary
        return stateHolder.appearanceState.value
    }

    /**
     * Sinkronisasi terpadu Tahap 3: mengoptimalkan "Tema AI" dan "Gestur AI" secara bersamaan
     * berdasarkan telemetri hardware nyata agar keduanya bekerja pada performa maksimal, halus & mulus.
     */
    suspend fun syncAiPerformanceSynergy() {
        val activeThemeId = stateHolder.themePackageLibraryState.value.activePackageId
        val activeGestureId = stateHolder.gestureScrollLibraryState.value.activePresetId
        if (activeThemeId == ThemePackageManager.ID_TEMA_AI) {
            syncTemaAiHardwareAdaptation()
        }
        if (activeGestureId == GestureScrollPresetManager.ID_GESTUR_AI) {
            syncGesturAiHardwareAdaptation()
        }
    }

    suspend fun saveCustomGestureScrollConfig(config: GestureScrollPreferences) {
        val sanitized = GestureScrollPresetManager.sanitizeConfig(config)
        val library = kv.withLock {
            kv.write {
                putString(
                    Keys.GESTURE_ACTIVE_CONFIG_JSON,
                    GestureScrollPresetManager.encodeConfig(sanitized).toString()
                )
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
    }

    suspend fun saveNamedCustomGestureScrollPreset(
        name: String,
        description: String,
        config: GestureScrollPreferences
    ): GestureScrollPreset {
        val cleanName = name.trim().take(44).ifBlank { "Gestur Kustom" }
        val cleanDesc = description.trim().take(180).ifBlank {
            "Preset kustom pengaturan refresh layar, scroll atas-bawah, gestur layar, anti-konflik & navigasi bawah."
        }
        val sanitized = GestureScrollPresetManager.sanitizeConfig(config)
        val newPreset = GestureScrollPreset(
            id = "custom_gesture_${System.currentTimeMillis()}",
            name = cleanName,
            description = cleanDesc,
            category = GesturePresetCategory.KUSTOM,
            author = "Kustom Akun",
            version = "1.0",
            isBuiltIn = false,
            accentHex = 0xFF0E7C5B,
            config = sanitized
        )
        applyGestureScrollPreset(newPreset)
        return newPreset
    }

    suspend fun deleteGestureScrollPreset(presetId: String) {
        // "Gestur AI" dan "Gestur Standart" bersifat permanen dan TIDAK BISA dihapus
        if (GestureScrollPresetManager.isPermanentBuiltIn(presetId)) return

        val library = kv.withLock {
            val currentActive = kv.getString(
                Keys.GESTURE_PRESET_ACTIVE_ID,
                GestureScrollPresetManager.ID_GESTUR_AI
            )
            val wasActive = (currentActive == presetId)
            val isTemaAiActive = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI) == ThemePackageManager.ID_TEMA_AI
            kv.write {
                if (presetId in GestureScrollPresetManager.CURATED_49_IDS) {
                    val deleted = kv.getString(Keys.GESTURE_PRESET_DELETED_IDS, "")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toMutableSet()
                    deleted.add(presetId)
                    putString(Keys.GESTURE_PRESET_DELETED_IDS, deleted.joinToString(","))
                }
                val remainingCustom = GestureScrollPresetManager.decodeCustomPresetsJson(
                    kv.getStringOrNull(Keys.GESTURE_PRESET_CUSTOM_JSON)
                ).filterNot { it.id == presetId }
                putString(
                    Keys.GESTURE_PRESET_CUSTOM_JSON,
                    GestureScrollPresetManager.encodeCustomPresetsJson(remainingCustom)
                )
                if (wasActive) {
                    val aiCfg = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                        context = appContext,
                        temaAiSynergyActive = isTemaAiActive
                    ).config
                    putString(Keys.GESTURE_PRESET_ACTIVE_ID, GestureScrollPresetManager.ID_GESTUR_AI)
                    putString(
                        Keys.GESTURE_ACTIVE_CONFIG_JSON,
                        GestureScrollPresetManager.encodeConfig(aiCfg).toString()
                    )
                }
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
    }

    suspend fun deleteAllNonBuiltInGestureScrollPresets() {
        val library = kv.withLock {
            val currentActive = kv.getString(
                Keys.GESTURE_PRESET_ACTIVE_ID,
                GestureScrollPresetManager.ID_GESTUR_AI
            )
            val keepStandartActive = currentActive == GestureScrollPresetManager.ID_GESTUR_STANDART
            val isTemaAiActive = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI) == ThemePackageManager.ID_TEMA_AI
            kv.write {
                putString(Keys.GESTURE_PRESET_CUSTOM_JSON, "[]")
                putString(
                    Keys.GESTURE_PRESET_DELETED_IDS,
                    GestureScrollPresetManager.CURATED_49_IDS.joinToString(",")
                )
                if (keepStandartActive) {
                    putString(Keys.GESTURE_PRESET_ACTIVE_ID, GestureScrollPresetManager.ID_GESTUR_STANDART)
                    putString(
                        Keys.GESTURE_ACTIVE_CONFIG_JSON,
                        GestureScrollPresetManager.encodeConfig(GestureScrollPresetManager.GESTUR_STANDART.config).toString()
                    )
                } else {
                    val aiCfg = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                        context = appContext,
                        temaAiSynergyActive = isTemaAiActive
                    ).config
                    putString(Keys.GESTURE_PRESET_ACTIVE_ID, GestureScrollPresetManager.ID_GESTUR_AI)
                    putString(
                        Keys.GESTURE_ACTIVE_CONFIG_JSON,
                        GestureScrollPresetManager.encodeConfig(aiCfg).toString()
                    )
                }
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
    }

    suspend fun restoreAllCuratedGestureScrollPresets() {
        val library = kv.withLock {
            kv.write {
                putString(Keys.GESTURE_PRESET_DELETED_IDS, "")
            }
            readGestureScrollLibraryFromBucket(kv, appContext)
        }
        GestureScrollRuntime.current = library.activeConfig
        stateHolder.gestureScrollLibraryState.value = library
    }

    suspend fun saveReceiptDisplay(prefs: ReceiptDisplayPreferences) {
        val safeFontSize = prefs.fontSizeSp.coerceIn(
            ReceiptDisplayPreferences.MIN_GLOBAL_FONT_SP,
            ReceiptDisplayPreferences.MAX_GLOBAL_FONT_SP
        )
        val sanitized = prefs.copy(fontSizeSp = safeFontSize)
        kv.write {
            putBoolean(Keys.REC_LOGO, sanitized.showLogo)
            putBoolean(Keys.REC_CONTACT, sanitized.showStoreContact)
            putBoolean(Keys.REC_NUMBER, sanitized.showReceiptNumber)
            putBoolean(Keys.REC_CUSTOMER, sanitized.showCustomerName)
            putBoolean(Keys.REC_BILLING, sanitized.showBillingDetail)
            putBoolean(Keys.REC_REMAINING, sanitized.showRemainingBalance)
            putBoolean(Keys.REC_DUE_DATE, sanitized.showDueDate)
            putBoolean(Keys.REC_OFFICER, sanitized.showOfficerName)
            putBoolean(Keys.REC_NOTES, sanitized.showNotes)
            putBoolean(Keys.REC_FOOTER, sanitized.showFooterNote)
            putFloat(Keys.REC_FONT_SIZE, sanitized.fontSizeSp)
            putString(Keys.REC_FONT_STYLE, sanitized.fontStyle.name)
            putString(Keys.REC_PAPER_THEME, sanitized.paperTheme.name)
            putString(Keys.REC_DIVIDER_STYLE, sanitized.dividerStyle.name)
            putString(Keys.REC_ELEMENT_STYLES_JSON, ReceiptDisplayPreferences.encodeElementStylesJson(sanitized.elementStyles))
        }
        stateHolder.receiptDisplayState.value = sanitized
    }

    suspend fun saveStaffSession(session: StaffSessionPreferences) {
        kv.write {
            putBoolean(Keys.SESSION_LOGGED_IN, session.isLoggedIn)
            putString(Keys.SESSION_FIREBASE_UID, session.firebaseUid)
            putString(Keys.SESSION_ROLE, session.role.name)
            putString(Keys.SESSION_ACCOUNT_ID, session.staffAccountId)
            putString(Keys.SESSION_USERNAME, session.username)
            putString(Keys.SESSION_DISPLAY_NAME, session.displayName)
            putString(Keys.SESSION_PARENT_ID, session.parentAccountId)
            putInt(Keys.SESSION_VERSION, 2)
        }
        stateHolder.staffSessionState.value = session
    }

    suspend fun clearStaffSession() {
        val cleared = kv.withLock {
            kv.write {
                putBoolean(Keys.SESSION_LOGGED_IN, false)
                putString(Keys.SESSION_FIREBASE_UID, "")
                putString(Keys.SESSION_ACCOUNT_ID, "")
                putString(Keys.SESSION_USERNAME, "")
                putString(Keys.SESSION_DISPLAY_NAME, "")
                putString(Keys.SESSION_PARENT_ID, "")
            }
            readStaffSessionFromBucket(kv)
        }
        stateHolder.staffSessionState.value = cleared
    }

    suspend fun saveAppOperatingMode(mode: AppOperatingMode) {
        kv.write {
            putString(Keys.APP_OPERATING_MODE, mode.name)
            putBoolean(Keys.SUPER_ADMIN_MODE_ACTIVE, false)
        }
        stateHolder.selectedAppModeState.value = mode
        stateHolder.superAdminModeActiveState.value = false
    }

    suspend fun saveSuperAdminModeActive(active: Boolean) {
        kv.write { putBoolean(Keys.SUPER_ADMIN_MODE_ACTIVE, active) }
        stateHolder.superAdminModeActiveState.value = active
    }

    suspend fun saveCalculatorRates(prefs: CalculatorRatePreferences) {
        val sanitized = prefs.copy(
            dailyPercentPerDay = prefs.dailyPercentPerDay.coerceIn(0.0, 500.0),
            weeklyPercentPer7Days = prefs.weeklyPercentPer7Days.coerceIn(0.0, 500.0),
            monthlyPercentPer30Days = prefs.monthlyPercentPer30Days.coerceIn(0.0, 500.0)
        )
        kv.write {
            putDouble(Keys.CALC_DAILY_RATE, sanitized.dailyPercentPerDay)
            putDouble(Keys.CALC_WEEKLY_RATE, sanitized.weeklyPercentPer7Days)
            putDouble(Keys.CALC_MONTHLY_RATE, sanitized.monthlyPercentPer30Days)
            putString(Keys.CALC_FREQUENCY, sanitized.selectedFrequency.name)
            putString(Keys.CALC_MARGIN_BASIS, sanitized.marginBasis.name)
            putBoolean(Keys.CALC_ROUND_THOUSAND, sanitized.roundToThousand)
        }
        stateHolder.calculatorRatesState.value = sanitized
    }

    suspend fun saveCalculatorDisplayOptions(
        selectedFrequency: InstallmentFrequency,
        marginBasis: CreditMarginBasis,
        roundToThousand: Boolean
    ) {
        val updated = kv.withLock {
            kv.write {
                putString(Keys.CALC_FREQUENCY, selectedFrequency.name)
                putString(Keys.CALC_MARGIN_BASIS, marginBasis.name)
                putBoolean(Keys.CALC_ROUND_THOUSAND, roundToThousand)
            }
            stateHolder.calculatorRatesState.value.copy(
                selectedFrequency = selectedFrequency,
                marginBasis = marginBasis,
                roundToThousand = roundToThousand
            )
        }
        stateHolder.calculatorRatesState.value = updated
    }

    private class SharedStateHolder(appContext: Context, val kv: MmkvKvBucket) {
        val appearanceState = MutableStateFlow(readAppearanceFromBucket(kv))
        val soundState = MutableStateFlow(readSoundFromBucket(kv))
        val masterSecurityState = MutableStateFlow(readMasterSecurityFromBucket(kv))
        val receiptDisplayState = MutableStateFlow(readReceiptDisplayFromBucket(kv))
        val staffSessionState = MutableStateFlow(readStaffSessionFromBucket(kv))
        val selectedAppModeState = MutableStateFlow(readAppModeFromBucket(kv))
        val superAdminModeActiveState = MutableStateFlow(kv.getBoolean(Keys.SUPER_ADMIN_MODE_ACTIVE, false))
        val calculatorRatesState = MutableStateFlow(readCalculatorRatesFromBucket(kv))
        val themePackageLibraryState = MutableStateFlow(readThemePackageLibraryFromBucket(kv, appContext))
        val gestureScrollLibraryState = MutableStateFlow(
            readGestureScrollLibraryFromBucket(kv, appContext).also {
                GestureScrollRuntime.current = it.activeConfig
            }
        )
    }

    companion object {
        private const val MMKV_CUSTOMIZATION_ID = "bukukredit_customization_mmkv"
        private const val SYNC_SECURITY_PREFS = "bukukredit_screen_security_sync"
        private const val KEY_SYNC_FULL_SCREEN_SECURE = "full_screen_flag_secure"

        @Volatile
        private var sharedHolder: SharedStateHolder? = null

        private fun getOrCreateStateHolder(appContext: Context): SharedStateHolder {
            sharedHolder?.let { return it }
            return synchronized(this) {
                sharedHolder?.let { return it }
                val bucket = MmkvEngine.bucket(appContext, MMKV_CUSTOMIZATION_ID)
                seedFromColdStartMirrorIfFirstMmkvBoot(appContext, bucket)
                migrateDefaultAiSuiteIfNeeded(appContext, bucket)
                SharedStateHolder(appContext, bucket).also { sharedHolder = it }
            }
        }

        private fun migrateDefaultAiSuiteIfNeeded(appContext: Context, kv: MmkvKvBucket) {
            if (kv.getBoolean(Keys.AI_DEFAULT_SUITE_MIGRATED_V1, false)) return
            kv.withLock {
                if (kv.getBoolean(Keys.AI_DEFAULT_SUITE_MIGRATED_V1, false)) return@withLock
                val storedGestureId = kv.getStringOrNull(Keys.GESTURE_PRESET_ACTIVE_ID)
                val storedThemeId = kv.getStringOrNull(Keys.THEME_PKG_ACTIVE_ID)
                val shouldUpgradeGesture = storedGestureId == null ||
                    storedGestureId == GestureScrollPresetManager.ID_GESTUR_STANDART
                val shouldUpgradeTheme = storedThemeId == null ||
                    storedThemeId == ThemePackageManager.ID_TEMA_TERANG

                val finalThemeIsAi = shouldUpgradeTheme || storedThemeId == ThemePackageManager.ID_TEMA_AI
                val finalGestureIsAi = shouldUpgradeGesture || storedGestureId == GestureScrollPresetManager.ID_GESTUR_AI

                kv.write {
                    if (shouldUpgradeTheme) {
                        putString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
                    }
                    if (shouldUpgradeGesture) {
                        putString(Keys.GESTURE_PRESET_ACTIVE_ID, GestureScrollPresetManager.ID_GESTUR_AI)
                    }
                    if (finalGestureIsAi) {
                        val aiGesture = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                            context = appContext,
                            temaAiSynergyActive = finalThemeIsAi
                        )
                        putString(
                            Keys.GESTURE_ACTIVE_CONFIG_JSON,
                            GestureScrollPresetManager.encodeConfig(aiGesture.config).toString()
                        )
                    }
                    putBoolean(Keys.AI_DEFAULT_SUITE_MIGRATED_V1, true)
                }

                if (finalThemeIsAi) {
                    val existingAppearance = readAppearanceFromBucket(kv)
                    val aiTema = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                        context = appContext,
                        isGestureAiActive = finalGestureIsAi,
                        basePreferences = existingAppearance
                    )
                    writeAppearanceToBucket(kv, aiTema.appearance)
                }
            }
        }

        private fun seedFromColdStartMirrorIfFirstMmkvBoot(appContext: Context, kv: MmkvKvBucket) {
            if (kv.getBoolean(Keys.MMKV_SEEDED_V1, false)) return
            kv.withLock {
                if (kv.getBoolean(Keys.MMKV_SEEDED_V1, false)) return@withLock
                if (kv.allKeysCount() == 0) {
                    runCatching {
                        val syncedAppearance = InternalMemoryCacheEngine.readSyncAppearance(appContext)
                        if (syncedAppearance != AppAppearancePreferences()) {
                            writeAppearanceToBucket(kv, syncedAppearance)
                        }
                        val syncedSound = InternalMemoryCacheEngine.readSyncSoundPrefs(appContext)
                        if (syncedSound != AppSoundPreferences()) {
                            writeSoundToBucket(kv, syncedSound)
                        }
                        val syncedMode = InternalMemoryCacheEngine.readSyncAppMode(appContext)
                        if (syncedMode != AppOperatingMode.KREDIT) {
                            kv.write { putString(Keys.APP_OPERATING_MODE, syncedMode.name) }
                        }
                        val legacySecure = appContext
                            .getSharedPreferences(SYNC_SECURITY_PREFS, Context.MODE_PRIVATE)
                            .getBoolean(KEY_SYNC_FULL_SCREEN_SECURE, false)
                        if (legacySecure) {
                            kv.write { putBoolean(Keys.MSEC_SCREEN_SECURE, true) }
                        }
                    }
                }
                kv.write { putBoolean(Keys.MMKV_SEEDED_V1, true) }
            }
        }

        private fun readAppearanceFromBucket(kv: MmkvKvBucket): AppAppearancePreferences {
            return AppAppearancePreferences(
                themeMode = runCatching { AppThemeMode.valueOf(kv.getString(Keys.THEME_MODE)) }.getOrDefault(AppThemeMode.SYSTEM),
                colorPalette = runCatching { AppColorPalette.valueOf(kv.getString(Keys.COLOR_PALETTE)) }.getOrDefault(AppColorPalette.EMERALD),
                customHue = kv.getFloat(Keys.CUSTOM_HUE, 160f).coerceIn(0f, 360f),
                customSaturation = kv.getFloat(Keys.CUSTOM_SATURATION, 0.72f).coerceIn(0.25f, 1.0f),
                customLightness = kv.getFloat(Keys.CUSTOM_LIGHTNESS, 0.52f).coerceIn(0.32f, 0.82f),
                customSecondaryHue = kv.getFloat(Keys.CUSTOM_SECONDARY_HUE, 200f).coerceIn(0f, 360f),
                colorHarmony = runCatching { ColorHarmonyMode.valueOf(kv.getString(Keys.COLOR_HARMONY)) }.getOrDefault(ColorHarmonyMode.AUTO),
                colorVibrancy = kv.getFloat(Keys.COLOR_VIBRANCY, 1.0f).coerceIn(0.55f, 1.35f),
                surfaceTintStrength = kv.getFloat(Keys.SURFACE_TINT_STRENGTH, 0.16f).coerceIn(0f, 1f),
                contrastBoost = kv.getFloat(Keys.CONTRAST_BOOST, 0.25f).coerceIn(0f, 1f),
                modeAccentTintEnabled = kv.getBoolean(Keys.MODE_ACCENT_TINT, true),
                fontChoice = runCatching { AppFontChoice.valueOf(kv.getString(Keys.FONT_CHOICE)) }.getOrDefault(AppFontChoice.INTER),
                fontScale = kv.getFloat(Keys.FONT_SCALE, 1.0f).coerceIn(0.85f, 1.25f),
                iconPack = runCatching { AppIconPack.valueOf(kv.getString(Keys.ICON_PACK)) }.getOrDefault(AppIconPack.MODERN_ROUNDED),
                buttonIconPack = runCatching { ButtonIconPack.valueOf(kv.getString(Keys.BUTTON_ICON_PACK)) }.getOrDefault(ButtonIconPack.FOLLOW_APP),
                buttonIconBadgeStyle = runCatching { ButtonIconBadgeStyle.valueOf(kv.getString(Keys.BUTTON_ICON_BADGE)) }.getOrDefault(ButtonIconBadgeStyle.PLAIN),
                buttonSize = runCatching { ButtonSizePreset.valueOf(kv.getString(Keys.BUTTON_SIZE)) }.getOrDefault(ButtonSizePreset.NORMAL),
                cornerStyle = runCatching { CornerStylePreset.valueOf(kv.getString(Keys.CORNER_STYLE)) }.getOrDefault(CornerStylePreset.ROUNDED),
                cardStyle = runCatching { CardStylePreset.valueOf(kv.getString(Keys.CARD_STYLE)) }.getOrDefault(CardStylePreset.OUTLINED),
                layoutDensity = runCatching { LayoutDensityPreset.valueOf(kv.getString(Keys.LAYOUT_DENSITY)) }.getOrDefault(LayoutDensityPreset.COMFORTABLE),
                navBarStyle = runCatching { NavBarStylePreset.valueOf(kv.getString(Keys.NAV_BAR_STYLE)) }.getOrDefault(NavBarStylePreset.FLOATING_PILL),
                navDockSymmetrical = kv.getBoolean(Keys.NAV_DOCK_SYMMETRICAL, true),
                navDockCurved = kv.getBoolean(Keys.NAV_DOCK_CURVED, true),
                navIndicatorStyle = runCatching { NavIndicatorStylePreset.valueOf(kv.getString(Keys.NAV_INDICATOR_STYLE)) }.getOrDefault(NavIndicatorStylePreset.PILL_CAPSULE),
                navSlideEffect = runCatching { NavBarSlideEffectPreset.valueOf(kv.getString(Keys.NAV_SLIDE_EFFECT)) }.getOrDefault(NavBarSlideEffectPreset.LIQUID_GLASS),
                navBarElevationDp = kv.getFloat(Keys.NAV_BAR_ELEVATION, 6f).coerceIn(0f, 16f),
                backdropStyle = runCatching { BackdropStylePreset.valueOf(kv.getString(Keys.BACKDROP_STYLE)) }.getOrDefault(BackdropStylePreset.SYSTEM_CLEAN),
                floatingLayerStyle = runCatching { FloatingLayerStylePreset.valueOf(kv.getString(Keys.FLOATING_LAYER_STYLE)) }.getOrDefault(FloatingLayerStylePreset.CLEAN_FLOAT),
                floatingSurfaceShape = runCatching { FloatingSurfaceShapePreset.valueOf(kv.getString(Keys.FLOATING_SURFACE_SHAPE)) }.getOrDefault(FloatingSurfaceShapePreset.STANDARD_ROUNDED),
                floatingElevationDp = kv.getFloat(Keys.FLOATING_ELEVATION_DP, 4f).coerceIn(0f, 14f),
                floatingLayerOpacity = kv.getFloat(Keys.FLOATING_LAYER_OPACITY, 0.86f).coerceIn(0.20f, 0.98f),
                followSystemAutoTheme = kv.getBoolean(Keys.FOLLOW_SYSTEM_AUTO_THEME, false),
                frameStyle = runCatching { FrameStylePreset.valueOf(kv.getString(Keys.FRAME_STYLE)) }.getOrDefault(FrameStylePreset.THIN_SOLID),
                frameColorPreset = runCatching { FrameColorPreset.valueOf(kv.getString(Keys.FRAME_COLOR)) }.getOrDefault(FrameColorPreset.AUTO_THEME),
                frameWidthDp = kv.getFloat(Keys.FRAME_WIDTH, 1.1f).coerceIn(0.5f, 3.5f),
                frameGlowStrength = kv.getFloat(Keys.FRAME_GLOW, 0f).coerceIn(0f, 1f),
                framePressEffect = runCatching { FramePressEffectPreset.valueOf(kv.getString(Keys.FRAME_PRESS_EFFECT)) }.getOrDefault(FramePressEffectPreset.CIRCLE_PULSE),
                animationPreset = runCatching { AnimationPreset.valueOf(kv.getString(Keys.ANIMATION_PRESET)) }.getOrDefault(AnimationPreset.FAST),
                animationSpeed = kv.getFloat(Keys.ANIMATION_SPEED, 1.45f).coerceIn(0.5f, 2.0f),
                smoothnessPreset = runCatching { AnimationSmoothnessPreset.valueOf(kv.getString(Keys.SMOOTHNESS_PRESET)) }
                    .getOrDefault(AnimationSmoothnessPreset.ULTRA_SILK),
                highFrameRateEnabled = kv.getBoolean(Keys.HIGH_FRAME_RATE, true),
                ambientMotion = runCatching { AmbientMotionStyle.valueOf(kv.getString(Keys.AMBIENT_MOTION)) }.getOrDefault(AmbientMotionStyle.OFF),
                staggeredListAnimation = kv.getBoolean(Keys.STAGGERED_LIST, true),
                animatedNumberCounter = kv.getBoolean(Keys.ANIMATED_COUNTER, true),
                heroShimmerEnabled = kv.getBoolean(Keys.HERO_SHIMMER, false),
                pressBounceEnabled = kv.getBoolean(Keys.PRESS_BOUNCE, true),
                navIconBounceEnabled = kv.getBoolean(Keys.NAV_ICON_BOUNCE, true),
                blurPreset = runCatching { BlurStylePreset.valueOf(kv.getString(Keys.BLUR_PRESET)) }.getOrDefault(BlurStylePreset.OFF),
                glassMaterialStyle = runCatching { GlassMaterialStyle.valueOf(kv.getString(Keys.GLASS_MATERIAL)) }.getOrDefault(GlassMaterialStyle.STANDARD),
                glassReflectionStrength = kv.getFloat(Keys.GLASS_REFLECTION, 0.35f).coerceIn(0f, 1f),
                blurRadiusDp = kv.getFloat(Keys.BLUR_RADIUS, 0f).coerceIn(0f, 42f),
                glassSurfaceAlpha = kv.getFloat(Keys.GLASS_ALPHA, 0.92f).coerceIn(0.32f, 1.0f),
                glassBorderAlpha = kv.getFloat(Keys.GLASS_BORDER_ALPHA, 0.18f).coerceIn(0f, 0.55f),
                backdropIntensity = kv.getFloat(Keys.BACKDROP_INTENSITY, 1.0f).coerceIn(0.2f, 1.6f),
                blurTintStrength = kv.getFloat(Keys.BLUR_TINT_STRENGTH, 0.12f).coerceIn(0f, 0.45f),
                blurCardsEnabled = kv.getBoolean(Keys.BLUR_CARDS, false),
                blurNavBarEnabled = kv.getBoolean(Keys.BLUR_NAV_BAR, true),
                blurBackdropEnabled = kv.getBoolean(Keys.BLUR_BACKDROP, true),
                popupGlassTheme = runCatching { PopupGlassThemePreset.valueOf(kv.getString(Keys.POPUP_GLASS_THEME)) }
                    .getOrDefault(PopupGlassThemePreset.AUTO_MONET),
                popupBlurIntensity = kv.getFloat(Keys.POPUP_BLUR_INTENSITY, 0.65f).coerceIn(0f, 1f),
                popupGlassOpacity = kv.getFloat(Keys.POPUP_GLASS_OPACITY, 0.94f).coerceIn(0.84f, 0.99f),
                popupMonetTintStrength = kv.getFloat(Keys.POPUP_MONET_TINT, 0.55f).coerceIn(0.15f, 1f),
                topBoundaryShape = runCatching { TopBoundaryShapePreset.valueOf(kv.getString(Keys.TOP_BOUNDARY_SHAPE)) }
                    .getOrDefault(TopBoundaryShapePreset.MINIMAL_FLAT),
                topBoundaryEdgeStyle = runCatching { TopBoundaryEdgeStylePreset.valueOf(kv.getString(Keys.TOP_BOUNDARY_EDGE)) }
                    .getOrDefault(TopBoundaryEdgeStylePreset.FROSTED_GLASS_RIM),
                topBoundaryHandleStyle = runCatching { TopBoundaryHandleStylePreset.valueOf(kv.getString(Keys.TOP_BOUNDARY_HANDLE)) }
                    .getOrDefault(TopBoundaryHandleStylePreset.HIDDEN),
                topBoundaryEffect = runCatching { TopBoundaryEffectPreset.valueOf(kv.getString(Keys.TOP_BOUNDARY_EFFECT)) }
                    .getOrDefault(TopBoundaryEffectPreset.TAB_REACTIVE),
                topBoundaryCurveDepthDp = kv.getFloat(Keys.TOP_BOUNDARY_DEPTH, 12f).coerceIn(8f, 34f),
                topBoundaryThicknessDp = kv.getFloat(Keys.TOP_BOUNDARY_THICKNESS, 1.6f).coerceIn(0.8f, 4.2f),
                topBoundaryGlowStrength = kv.getFloat(Keys.TOP_BOUNDARY_GLOW, 0.30f).coerceIn(0f, 1f),
                hapticFeedbackEnabled = kv.getBoolean(Keys.HAPTIC_FEEDBACK, false),
                hideBalancesOnDashboard = kv.getBoolean(Keys.HIDE_BALANCES, false),
                keepScreenOn = kv.getBoolean(Keys.KEEP_SCREEN_ON, false),
                showDashboardChart = kv.getBoolean(Keys.SHOW_DASHBOARD_CHART, true),
                showQuickActions = kv.getBoolean(Keys.SHOW_QUICK_ACTIONS, true)
            )
        }

        private fun writeAppearanceToBucket(kv: MmkvKvBucket, prefs: AppAppearancePreferences): AppAppearancePreferences {
            val sanitized = prefs.copy(
                customHue = prefs.customHue.coerceIn(0f, 360f),
                customSaturation = prefs.customSaturation.coerceIn(0.25f, 1.0f),
                customLightness = prefs.customLightness.coerceIn(0.32f, 0.82f),
                customSecondaryHue = prefs.customSecondaryHue.coerceIn(0f, 360f),
                colorVibrancy = prefs.colorVibrancy.coerceIn(0.55f, 1.35f),
                surfaceTintStrength = prefs.surfaceTintStrength.coerceIn(0f, 1f),
                contrastBoost = prefs.contrastBoost.coerceIn(0f, 1f),
                fontScale = prefs.fontScale.coerceIn(0.85f, 1.25f),
                navBarElevationDp = prefs.navBarElevationDp.coerceIn(0f, 16f),
                floatingElevationDp = prefs.floatingElevationDp.coerceIn(0f, 14f),
                floatingLayerOpacity = prefs.floatingLayerOpacity.coerceIn(0.20f, 0.98f),
                frameWidthDp = prefs.frameWidthDp.coerceIn(0.5f, 3.5f),
                frameGlowStrength = prefs.frameGlowStrength.coerceIn(0f, 1f),
                animationSpeed = prefs.animationSpeed.coerceIn(0.5f, 2.0f),
                glassReflectionStrength = prefs.glassReflectionStrength.coerceIn(0f, 1f),
                blurRadiusDp = prefs.blurRadiusDp.coerceIn(0f, 42f),
                glassSurfaceAlpha = prefs.glassSurfaceAlpha.coerceIn(0.32f, 1.0f),
                glassBorderAlpha = prefs.glassBorderAlpha.coerceIn(0f, 0.55f),
                backdropIntensity = prefs.backdropIntensity.coerceIn(0.2f, 1.6f),
                blurTintStrength = prefs.blurTintStrength.coerceIn(0f, 0.45f),
                popupBlurIntensity = prefs.popupBlurIntensity.coerceIn(0f, 1f),
                popupGlassOpacity = prefs.popupGlassOpacity.coerceIn(0.84f, 0.99f),
                popupMonetTintStrength = prefs.popupMonetTintStrength.coerceIn(0.15f, 1f),
                topBoundaryCurveDepthDp = prefs.topBoundaryCurveDepthDp.coerceIn(8f, 34f),
                topBoundaryThicknessDp = prefs.topBoundaryThicknessDp.coerceIn(0.8f, 4.2f),
                topBoundaryGlowStrength = prefs.topBoundaryGlowStrength.coerceIn(0f, 1f)
            )
            kv.write {
                putString(Keys.THEME_MODE, sanitized.themeMode.name)
                putString(Keys.COLOR_PALETTE, sanitized.colorPalette.name)
                putFloat(Keys.CUSTOM_HUE, sanitized.customHue)
                putFloat(Keys.CUSTOM_SATURATION, sanitized.customSaturation)
                putFloat(Keys.CUSTOM_LIGHTNESS, sanitized.customLightness)
                putFloat(Keys.CUSTOM_SECONDARY_HUE, sanitized.customSecondaryHue)
                putString(Keys.COLOR_HARMONY, sanitized.colorHarmony.name)
                putFloat(Keys.COLOR_VIBRANCY, sanitized.colorVibrancy)
                putFloat(Keys.SURFACE_TINT_STRENGTH, sanitized.surfaceTintStrength)
                putFloat(Keys.CONTRAST_BOOST, sanitized.contrastBoost)
                putBoolean(Keys.MODE_ACCENT_TINT, sanitized.modeAccentTintEnabled)
                putString(Keys.FONT_CHOICE, sanitized.fontChoice.name)
                putFloat(Keys.FONT_SCALE, sanitized.fontScale)
                putString(Keys.ICON_PACK, sanitized.iconPack.name)
                putString(Keys.BUTTON_ICON_PACK, sanitized.buttonIconPack.name)
                putString(Keys.BUTTON_ICON_BADGE, sanitized.buttonIconBadgeStyle.name)
                putString(Keys.BUTTON_SIZE, sanitized.buttonSize.name)
                putString(Keys.CORNER_STYLE, sanitized.cornerStyle.name)
                putString(Keys.CARD_STYLE, sanitized.cardStyle.name)
                putString(Keys.LAYOUT_DENSITY, sanitized.layoutDensity.name)
                putString(Keys.NAV_BAR_STYLE, sanitized.navBarStyle.name)
                putBoolean(Keys.NAV_DOCK_SYMMETRICAL, sanitized.navDockSymmetrical)
                putBoolean(Keys.NAV_DOCK_CURVED, sanitized.navDockCurved)
                putString(Keys.NAV_INDICATOR_STYLE, sanitized.navIndicatorStyle.name)
                putString(Keys.NAV_SLIDE_EFFECT, sanitized.navSlideEffect.name)
                putFloat(Keys.NAV_BAR_ELEVATION, sanitized.navBarElevationDp)
                putString(Keys.BACKDROP_STYLE, sanitized.backdropStyle.name)
                putString(Keys.FLOATING_LAYER_STYLE, sanitized.floatingLayerStyle.name)
                putString(Keys.FLOATING_SURFACE_SHAPE, sanitized.floatingSurfaceShape.name)
                putFloat(Keys.FLOATING_ELEVATION_DP, sanitized.floatingElevationDp)
                putFloat(Keys.FLOATING_LAYER_OPACITY, sanitized.floatingLayerOpacity)
                putBoolean(Keys.FOLLOW_SYSTEM_AUTO_THEME, sanitized.followSystemAutoTheme)
                putString(Keys.FRAME_STYLE, sanitized.frameStyle.name)
                putString(Keys.FRAME_COLOR, sanitized.frameColorPreset.name)
                putFloat(Keys.FRAME_WIDTH, sanitized.frameWidthDp)
                putFloat(Keys.FRAME_GLOW, sanitized.frameGlowStrength)
                putString(Keys.FRAME_PRESS_EFFECT, sanitized.framePressEffect.name)
                putString(Keys.ANIMATION_PRESET, sanitized.animationPreset.name)
                putFloat(Keys.ANIMATION_SPEED, sanitized.animationSpeed)
                putString(Keys.SMOOTHNESS_PRESET, sanitized.smoothnessPreset.name)
                putBoolean(Keys.HIGH_FRAME_RATE, sanitized.highFrameRateEnabled)
                putString(Keys.AMBIENT_MOTION, sanitized.ambientMotion.name)
                putBoolean(Keys.STAGGERED_LIST, sanitized.staggeredListAnimation)
                putBoolean(Keys.ANIMATED_COUNTER, sanitized.animatedNumberCounter)
                putBoolean(Keys.HERO_SHIMMER, sanitized.heroShimmerEnabled)
                putBoolean(Keys.PRESS_BOUNCE, sanitized.pressBounceEnabled)
                putBoolean(Keys.NAV_ICON_BOUNCE, sanitized.navIconBounceEnabled)
                putString(Keys.BLUR_PRESET, sanitized.blurPreset.name)
                putString(Keys.GLASS_MATERIAL, sanitized.glassMaterialStyle.name)
                putFloat(Keys.GLASS_REFLECTION, sanitized.glassReflectionStrength)
                putFloat(Keys.BLUR_RADIUS, sanitized.blurRadiusDp)
                putFloat(Keys.GLASS_ALPHA, sanitized.glassSurfaceAlpha)
                putFloat(Keys.GLASS_BORDER_ALPHA, sanitized.glassBorderAlpha)
                putFloat(Keys.BACKDROP_INTENSITY, sanitized.backdropIntensity)
                putFloat(Keys.BLUR_TINT_STRENGTH, sanitized.blurTintStrength)
                putBoolean(Keys.BLUR_CARDS, sanitized.blurCardsEnabled)
                putBoolean(Keys.BLUR_NAV_BAR, sanitized.blurNavBarEnabled)
                putBoolean(Keys.BLUR_BACKDROP, sanitized.blurBackdropEnabled)
                putString(Keys.POPUP_GLASS_THEME, sanitized.popupGlassTheme.name)
                putFloat(Keys.POPUP_BLUR_INTENSITY, sanitized.popupBlurIntensity)
                putFloat(Keys.POPUP_GLASS_OPACITY, sanitized.popupGlassOpacity)
                putFloat(Keys.POPUP_MONET_TINT, sanitized.popupMonetTintStrength)
                putString(Keys.TOP_BOUNDARY_SHAPE, sanitized.topBoundaryShape.name)
                putString(Keys.TOP_BOUNDARY_EDGE, sanitized.topBoundaryEdgeStyle.name)
                putString(Keys.TOP_BOUNDARY_HANDLE, sanitized.topBoundaryHandleStyle.name)
                putString(Keys.TOP_BOUNDARY_EFFECT, sanitized.topBoundaryEffect.name)
                putFloat(Keys.TOP_BOUNDARY_DEPTH, sanitized.topBoundaryCurveDepthDp)
                putFloat(Keys.TOP_BOUNDARY_THICKNESS, sanitized.topBoundaryThicknessDp)
                putFloat(Keys.TOP_BOUNDARY_GLOW, sanitized.topBoundaryGlowStrength)
                putBoolean(Keys.HAPTIC_FEEDBACK, sanitized.hapticFeedbackEnabled)
                putBoolean(Keys.HIDE_BALANCES, sanitized.hideBalancesOnDashboard)
                putBoolean(Keys.KEEP_SCREEN_ON, sanitized.keepScreenOn)
                putBoolean(Keys.SHOW_DASHBOARD_CHART, sanitized.showDashboardChart)
                putBoolean(Keys.SHOW_QUICK_ACTIONS, sanitized.showQuickActions)
            }
            return sanitized
        }

        private fun readSoundFromBucket(kv: MmkvKvBucket): AppSoundPreferences {
            fun parseClip(key: String, default: SoundClip): SoundClip =
                runCatching { SoundClip.valueOf(kv.getString(key)) }.getOrDefault(default)

            return AppSoundPreferences(
                enabled = kv.getBoolean(Keys.SND_ENABLED, true),
                volume = kv.getFloat(Keys.SND_VOLUME, 0.75f).coerceIn(0f, 1f),
                soundPack = runCatching { SoundPackPreset.valueOf(kv.getString(Keys.SND_PACK)) }.getOrDefault(SoundPackPreset.MODERN_CHIME),
                separateModeTone = kv.getBoolean(Keys.SND_SEPARATE_MODE, true),
                navEnabled = kv.getBoolean(Keys.SND_NAV_ON, true),
                navClip = parseClip(Keys.SND_NAV_CLIP, SoundClip.TAP_SOFT),
                modeSwitchEnabled = kv.getBoolean(Keys.SND_MODE_ON, true),
                modeSwitchClip = parseClip(Keys.SND_MODE_CLIP, SoundClip.SWITCH_SWOOSH),
                paymentEnabled = kv.getBoolean(Keys.SND_PAY_ON, true),
                paymentClip = parseClip(Keys.SND_PAY_CLIP, SoundClip.CASH_CHA_CHING),
                lunasEnabled = kv.getBoolean(Keys.SND_LUNAS_ON, true),
                lunasClip = parseClip(Keys.SND_LUNAS_CLIP, SoundClip.LUNAS_FANFARE),
                saveEnabled = kv.getBoolean(Keys.SND_SAVE_ON, true),
                saveClip = parseClip(Keys.SND_SAVE_CLIP, SoundClip.SUCCESS_CHIME),
                calculatorEnabled = kv.getBoolean(Keys.SND_CALC_ON, true),
                calculatorClip = parseClip(Keys.SND_CALC_CLIP, SoundClip.CALCULATOR_KEY),
                notificationEnabled = kv.getBoolean(Keys.SND_NOTIF_ON, true),
                notificationClip = parseClip(Keys.SND_NOTIF_CLIP, SoundClip.NOTIFICATION_DING),
                warningEnabled = kv.getBoolean(Keys.SND_WARN_ON, true),
                warningClip = parseClip(Keys.SND_WARN_CLIP, SoundClip.WARNING_BEEP)
            )
        }

        private fun writeSoundToBucket(kv: MmkvKvBucket, prefs: AppSoundPreferences): AppSoundPreferences {
            val sanitized = prefs.copy(volume = prefs.volume.coerceIn(0f, 1f))
            kv.write {
                putBoolean(Keys.SND_ENABLED, sanitized.enabled)
                putFloat(Keys.SND_VOLUME, sanitized.volume)
                putString(Keys.SND_PACK, sanitized.soundPack.name)
                putBoolean(Keys.SND_SEPARATE_MODE, sanitized.separateModeTone)
                putBoolean(Keys.SND_NAV_ON, sanitized.navEnabled)
                putString(Keys.SND_NAV_CLIP, sanitized.navClip.name)
                putBoolean(Keys.SND_MODE_ON, sanitized.modeSwitchEnabled)
                putString(Keys.SND_MODE_CLIP, sanitized.modeSwitchClip.name)
                putBoolean(Keys.SND_PAY_ON, sanitized.paymentEnabled)
                putString(Keys.SND_PAY_CLIP, sanitized.paymentClip.name)
                putBoolean(Keys.SND_LUNAS_ON, sanitized.lunasEnabled)
                putString(Keys.SND_LUNAS_CLIP, sanitized.lunasClip.name)
                putBoolean(Keys.SND_SAVE_ON, sanitized.saveEnabled)
                putString(Keys.SND_SAVE_CLIP, sanitized.saveClip.name)
                putBoolean(Keys.SND_CALC_ON, sanitized.calculatorEnabled)
                putString(Keys.SND_CALC_CLIP, sanitized.calculatorClip.name)
                putBoolean(Keys.SND_NOTIF_ON, sanitized.notificationEnabled)
                putString(Keys.SND_NOTIF_CLIP, sanitized.notificationClip.name)
                putBoolean(Keys.SND_WARN_ON, sanitized.warningEnabled)
                putString(Keys.SND_WARN_CLIP, sanitized.warningClip.name)
            }
            return sanitized
        }

        private fun readMasterSecurityFromBucket(kv: MmkvKvBucket): MasterSecurityPreferences {
            return MasterSecurityPreferences(
                customMasterPasswordHash = kv.getString(Keys.MSEC_PASS_HASH, ""),
                pinEnabled = kv.getBoolean(Keys.MSEC_PIN_ENABLED, false),
                pinHash = kv.getString(Keys.MSEC_PIN_HASH, ""),
                requirePinForSensitiveActions = kv.getBoolean(Keys.MSEC_REQUIRE_PIN_SENSITIVE, true),
                autoLockMinutes = kv.getInt(Keys.MSEC_AUTO_LOCK_MIN, 5).coerceIn(0, 60),
                screenSecurityFlagEnabled = kv.getBoolean(Keys.MSEC_SCREEN_SECURE, false),
                failedLoginAttempts = kv.getInt(Keys.MSEC_FAILED_ATTEMPTS, 0).coerceAtLeast(0),
                lockoutUntilMillis = kv.getLong(Keys.MSEC_LOCKOUT_UNTIL, 0L).coerceAtLeast(0L),
                auditLogJson = kv.getString(Keys.MSEC_AUDIT_JSON, "[]")
            )
        }

        private fun writeMasterSecurityToBucket(
            kv: MmkvKvBucket,
            prefs: MasterSecurityPreferences
        ): MasterSecurityPreferences {
            val sanitized = prefs.copy(
                autoLockMinutes = prefs.autoLockMinutes.coerceIn(0, 60),
                failedLoginAttempts = prefs.failedLoginAttempts.coerceAtLeast(0),
                lockoutUntilMillis = prefs.lockoutUntilMillis.coerceAtLeast(0L)
            )
            kv.write {
                putString(Keys.MSEC_PASS_HASH, sanitized.customMasterPasswordHash)
                putBoolean(Keys.MSEC_PIN_ENABLED, sanitized.pinEnabled)
                putString(Keys.MSEC_PIN_HASH, sanitized.pinHash)
                putBoolean(Keys.MSEC_REQUIRE_PIN_SENSITIVE, sanitized.requirePinForSensitiveActions)
                putInt(Keys.MSEC_AUTO_LOCK_MIN, sanitized.autoLockMinutes)
                putBoolean(Keys.MSEC_SCREEN_SECURE, sanitized.screenSecurityFlagEnabled)
                putInt(Keys.MSEC_FAILED_ATTEMPTS, sanitized.failedLoginAttempts)
                putLong(Keys.MSEC_LOCKOUT_UNTIL, sanitized.lockoutUntilMillis)
                putString(Keys.MSEC_AUDIT_JSON, sanitized.auditLogJson)
            }
            return sanitized
        }

        private fun readReceiptDisplayFromBucket(kv: MmkvKvBucket): ReceiptDisplayPreferences {
            return ReceiptDisplayPreferences(
                showLogo = kv.getBoolean(Keys.REC_LOGO, true),
                showStoreContact = kv.getBoolean(Keys.REC_CONTACT, true),
                showReceiptNumber = kv.getBoolean(Keys.REC_NUMBER, true),
                showCustomerName = kv.getBoolean(Keys.REC_CUSTOMER, true),
                showBillingDetail = kv.getBoolean(Keys.REC_BILLING, true),
                showRemainingBalance = kv.getBoolean(Keys.REC_REMAINING, true),
                showDueDate = kv.getBoolean(Keys.REC_DUE_DATE, true),
                showOfficerName = kv.getBoolean(Keys.REC_OFFICER, true),
                showNotes = kv.getBoolean(Keys.REC_NOTES, true),
                showFooterNote = kv.getBoolean(Keys.REC_FOOTER, true),
                fontSizeSp = kv.getFloat(Keys.REC_FONT_SIZE, 13f).coerceIn(
                    ReceiptDisplayPreferences.MIN_GLOBAL_FONT_SP,
                    ReceiptDisplayPreferences.MAX_GLOBAL_FONT_SP
                ),
                fontStyle = runCatching { ReceiptFontStyle.valueOf(kv.getString(Keys.REC_FONT_STYLE)) }.getOrDefault(ReceiptFontStyle.MONOSPACE),
                paperTheme = runCatching { ReceiptPaperTheme.valueOf(kv.getString(Keys.REC_PAPER_THEME)) }.getOrDefault(ReceiptPaperTheme.THERMAL_CREAM),
                dividerStyle = runCatching { ReceiptDividerStyle.valueOf(kv.getString(Keys.REC_DIVIDER_STYLE)) }.getOrDefault(ReceiptDividerStyle.DASHED),
                elementStyles = ReceiptDisplayPreferences.decodeElementStylesJson(kv.getStringOrNull(Keys.REC_ELEMENT_STYLES_JSON))
            )
        }

        private fun readStaffSessionFromBucket(kv: MmkvKvBucket): StaffSessionPreferences {
            return StaffSessionPreferences(
                isLoggedIn = kv.getBoolean(Keys.SESSION_LOGGED_IN, false),
                firebaseUid = kv.getString(Keys.SESSION_FIREBASE_UID, ""),
                role = WorkspaceRole.fromRaw(kv.getString(Keys.SESSION_ROLE, WorkspaceRole.SUPER_USER.name)),
                staffAccountId = kv.getString(Keys.SESSION_ACCOUNT_ID, "SUPER_USER"),
                username = kv.getString(Keys.SESSION_USERNAME, ""),
                displayName = kv.getString(Keys.SESSION_DISPLAY_NAME, ""),
                parentAccountId = kv.getString(Keys.SESSION_PARENT_ID, "")
            )
        }

        private fun readAppModeFromBucket(kv: MmkvKvBucket): AppOperatingMode {
            return AppOperatingMode.fromRaw(kv.getString(Keys.APP_OPERATING_MODE, AppOperatingMode.KREDIT.name))
        }

        private fun readCalculatorRatesFromBucket(kv: MmkvKvBucket): CalculatorRatePreferences {
            return CalculatorRatePreferences(
                dailyPercentPerDay = kv.getDouble(Keys.CALC_DAILY_RATE, 0.5).coerceIn(0.0, 500.0),
                weeklyPercentPer7Days = kv.getDouble(Keys.CALC_WEEKLY_RATE, 6.5).coerceIn(0.0, 500.0),
                monthlyPercentPer30Days = kv.getDouble(Keys.CALC_MONTHLY_RATE, 16.0).coerceIn(0.0, 500.0),
                selectedFrequency = InstallmentFrequency.fromRaw(
                    kv.getString(Keys.CALC_FREQUENCY, InstallmentFrequency.MONTHLY.name)
                ),
                marginBasis = runCatching {
                    CreditMarginBasis.valueOf(kv.getString(Keys.CALC_MARGIN_BASIS))
                }.getOrDefault(CreditMarginBasis.FROM_CASH_PRICE),
                roundToThousand = kv.getBoolean(Keys.CALC_ROUND_THOUSAND, false)
            )
        }

        private fun readThemePackageLibraryFromBucket(
            kv: MmkvKvBucket,
            appContext: Context
        ): ThemePackageLibraryState {
            val permanentlyDeletedIds = kv.getString(Keys.THEME_PKG_PERMANENTLY_DELETED, "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it !in ThemePackageManager.BUILT_IN_IDS }
                .toSet()

            val activeGestureId = kv.getString(
                Keys.GESTURE_PRESET_ACTIVE_ID,
                GestureScrollPresetManager.ID_GESTUR_AI
            )
            val isGesturAiActive = activeGestureId == GestureScrollPresetManager.ID_GESTUR_AI
            val aiTemaBuiltIn = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                context = appContext,
                isGestureAiActive = isGesturAiActive
            )

            // Built-in Tema AI (default), Terang & Gelap are ALWAYS present and CANNOT be deleted
            val builtIns = listOf(aiTemaBuiltIn, ThemePackageManager.TEMA_TERANG, ThemePackageManager.TEMA_GELAP)
            val extraPreinstalled = CuratedThemePackages.ALL_EXTRA_PACKAGES
                .filterNot { it.id in permanentlyDeletedIds }
            val extraIds = extraPreinstalled.map { it.id }.toSet()
            val customPackages = ThemePackageManager.decodeCustomPackagesJson(kv.getStringOrNull(Keys.THEME_PKG_CUSTOM_JSON))
                .filterNot { it.id in ThemePackageManager.BUILT_IN_IDS || it.id in extraIds }
            val allPackages = builtIns + extraPreinstalled + customPackages
            val storedActive = kv.getStringOrNull(Keys.THEME_PKG_ACTIVE_ID)
            val resolvedActiveId = when {
                storedActive != null && allPackages.any { it.id == storedActive } -> storedActive
                else -> ThemePackageManager.ID_TEMA_AI
            }
            return ThemePackageLibraryState(
                packages = allPackages,
                activePackageId = resolvedActiveId,
                removedBuiltInIds = emptySet()
            )
        }

        private fun readGestureScrollLibraryFromBucket(kv: MmkvKvBucket, appContext: Context): GestureScrollLibraryState {
            val deletedCuratedIds = kv.getString(Keys.GESTURE_PRESET_DELETED_IDS, "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !GestureScrollPresetManager.isPermanentBuiltIn(it) }
                .toSet()

            val activeThemeId = kv.getString(Keys.THEME_PKG_ACTIVE_ID, ThemePackageManager.ID_TEMA_AI)
            val isTemaAiActive = activeThemeId == ThemePackageManager.ID_TEMA_AI

            // "Gestur AI" (Default & Spesial Hardware Adaptif) & "Gestur Standart" selalu hadir dan TIDAK BISA dihapus
            val aiBuiltIn = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                context = appContext,
                temaAiSynergyActive = isTemaAiActive
            )
            val standardBuiltIn = GestureScrollPresetManager.GESTUR_STANDART
            val curatedRemaining = GestureScrollPresetManager.CURATED_49_PRESETS
                .filterNot { it.id in deletedCuratedIds }
            val curatedIds = curatedRemaining.map { it.id }.toSet()
            val customPresets = GestureScrollPresetManager.decodeCustomPresetsJson(
                kv.getStringOrNull(Keys.GESTURE_PRESET_CUSTOM_JSON)
            ).filterNot {
                GestureScrollPresetManager.isPermanentBuiltIn(it.id) || it.id in curatedIds
            }
            val allPresets = listOf(aiBuiltIn, standardBuiltIn) + curatedRemaining + customPresets
            val storedActiveId = kv.getStringOrNull(Keys.GESTURE_PRESET_ACTIVE_ID)
            val resolvedActivePreset = allPresets.firstOrNull { it.id == storedActiveId } ?: aiBuiltIn

            val resolvedConfig = if (resolvedActivePreset.id == GestureScrollPresetManager.ID_GESTUR_AI) {
                // Gestur AI selalu menyelaraskan diri dengan kemampuan maksimal hardware HP (+ sinergi Tema AI)
                aiBuiltIn.config
            } else {
                val rawConfigJson = kv.getStringOrNull(Keys.GESTURE_ACTIVE_CONFIG_JSON)
                if (!rawConfigJson.isNullOrBlank()) {
                    runCatching {
                        GestureScrollPresetManager.decodeConfig(org.json.JSONObject(rawConfigJson))
                    }.getOrDefault(resolvedActivePreset.config)
                } else {
                    resolvedActivePreset.config
                }
            }

            return GestureScrollLibraryState(
                presets = allPresets,
                activePresetId = resolvedActivePreset.id,
                activeConfig = resolvedConfig
            )
        }

        fun isFullScreenSecureSync(context: Context): Boolean {
            return try {
                val appCtx = context.applicationContext
                val bucket = MmkvEngine.bucket(appCtx, MMKV_CUSTOMIZATION_ID)
                if (bucket.containsKey(Keys.MSEC_SCREEN_SECURE)) {
                    bucket.getBoolean(Keys.MSEC_SCREEN_SECURE, false)
                } else {
                    appCtx
                        .getSharedPreferences(SYNC_SECURITY_PREFS, Context.MODE_PRIVATE)
                        .getBoolean(KEY_SYNC_FULL_SCREEN_SECURE, false)
                }
            } catch (_: Exception) {
                false
            }
        }

        fun setFullScreenSecureSync(context: Context, enabled: Boolean) {
            try {
                val appCtx = context.applicationContext
                MmkvEngine.bucket(appCtx, MMKV_CUSTOMIZATION_ID).write {
                    putBoolean(Keys.MSEC_SCREEN_SECURE, enabled)
                }
                appCtx
                    .getSharedPreferences(SYNC_SECURITY_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_SYNC_FULL_SCREEN_SECURE, enabled)
                    .apply()
            } catch (_: Exception) {
            }
        }
    }
}
