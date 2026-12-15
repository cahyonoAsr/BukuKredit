# BUKU PANDUAN TEKNIS & PENJELASAN KODE `MainActivity.kt`
## Aplikasi BukuKredit — Manajemen Kredit Barang, Arus Kas & Asisten Suara AI Offline

---

## BAB 1: Pendahuluan & Peran Utama `MainActivity.kt`

Di dalam pengembangan aplikasi Android modern menggunakan Jetpack Compose, **`MainActivity.kt`** adalah **jantung utama aplikasi**. Jika dianalogikan dengan sebuah gedung perkantoran, `MainActivity` adalah **Lobi Utama & Pusat Pengendali** yang menyambut pengguna, mengamankan pintu masuk, menyalakan sistem keamanan, mengatur tata letak ruangan, serta menghubungkan seluruh lantai (tab aplikasi).

File `MainActivity.kt` di aplikasi BukuKredit memuat kode yang sangat komprehensif, mulai dari:
1. **Inisialisasi Keamanan & Firebase App Check** (mencegah akses ilegal dan memastikan koneksi aman).
2. **Pengaturan Edge-to-Edge & Tampilan Layar Penuh** (menghilangkan batas kaku agar aplikasi tampak modern dan menyatu dengan bezel HP).
3. **Navigasi Utama (Tab Beranda, Kredit/Piutang, Data/Debitur, Laporan, dan Akun)**.
4. **Penyematan Asisten Suara AI Bayar (100% Offline)** yang melayang di atas tombol `+` di seluruh tab.
5. **Manajemen Sesi Pengguna, PIN Keamanan, dan Pemulihan Sistem Otomatis**.

---

## BAB 2: Bedah Struktur Kode `MainActivity.kt`

Mari kita bedah bagian-bagian kode penting di dalam file `MainActivity.kt` beserta penjelasan sederhananya:

### 1. Deklarasi Tab Utama (`enum class AppTab`)
```kotlin
enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tabKey: AppNavTabKey
) {
    DASHBOARD("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, AppNavTabKey.DASHBOARD),
    CREDITS("Kredit", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, AppNavTabKey.CREDITS),
    CATALOG("Data", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, AppNavTabKey.CATALOG),
    REPORTS("Laporan", Icons.Rounded.Assessment, Icons.Outlined.Assessment, AppNavTabKey.REPORTS),
    SETTINGS("Akun", Icons.Rounded.Settings, Icons.Outlined.Settings, AppNavTabKey.SETTINGS);
}
```
* **Penjelasan Bahasa Sederhana:**
  Bagian ini mendefinisikan 5 menu utama bawah di aplikasi: **Beranda**, **Kredit**, **Data**, **Laporan**, dan **Akun**. Kode ini juga otomatis mengubah nama label jika aplikasi sedang dalam *Mode Hutang Piutang* (misalnya "Kredit" berubah jadi "Piutang" dan "Data" berubah jadi "Debitur").

---

### 2. Fungsi `onCreate()` — Saat Aplikasi Pertama Kali Dihidupkan
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // 1. Amankan koneksi Firebase dengan App Check
    configureAppCheck(this, intent)
    
    // 2. Aktifkan mode layar penuh tanpa batas (Edge-to-Edge)
    enableEdgeToEdge()
    
    // 3. Muat antarmuka utama Compose
    setContent {
        BukuKreditTheme {
            BukuKreditWorkspace(...)
        }
    }
}
```
* **Penjelasan Bahasa Sederhana:**
  Fungsi `onCreate` adalah hal pertama yang dijalankan Android saat pengguna membuka aplikasi BukuKredit. Di sinilah **Firebase App Check** dipanggil agar sistem cloud terlindungi, tampilan layar diatur agar memenuhi seluruh layar HP tanpa terhalang bilah status atas/bawah, lalu antarmuka utama (`setContent`) dirender.

---

### 3. Pengamanan Layar & Privasi (`applyWindowScreenSecurity`)
```kotlin
private fun applyWindowScreenSecurity(
    secure: Boolean,
    privacyCurtain: Boolean = AppIntelligenceGuardian.snapshot.value.settings.autoPrivacyCurtainEnabled
) {
    if (secure) {
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
```
* **Penjelasan Bahasa Sederhana:**
  Fitur keamanan tingkat lanjut. Jika pengguna mengaktifkan kunci sandi atau proteksi privasi di pengaturan Akun, fungsi ini memerintahkan Android untuk mencegah layar aplikasi direkam (*screen recording*) atau difoto dari menu *Recent Apps* HP, sehingga data keuangan toko tetap aman rahasia.

---

### 4. Penyematan Asisten Suara AI Bayar & Floating Overlay
```kotlin
// Asisten Suara AI Bayar (100% Offline) mengambang di seluruh tab
FloatingVoicePayOverlay(
    data = data,
    bottomOverlayClearance = bottomOverlayClearance,
    onExecuteVoicePay = { req ->
        selectTab(AppTab.CREDITS)
        voicePayRequest = req
        if (req.targetCredit != null) {
            playAppSound(SoundEvent.NOTIFICATION)
        }
    },
    onMessage = { msg -> viewModel.postMessage(msg) }
)
```
* **Penjelasan Bahasa Sederhana:**
  Bagian ini menempatkan tombol mikrofon **AI** melayang di atas tombol tambah (`+`) pada semua tab (Beranda, Kredit, Data, Laporan, Akun). Ketika pengguna bersuara atau mengetik perintah bayar, `MainActivity` menangkap permintaannya, memindahkan layar secara instan ke tab Kredit, mencari pelanggan yang dimaksud, dan membuka dialog pembayaran otomatis.

---

## BAB 3: Tanya Jawab (FAQ) Seputar `MainActivity.kt`

* **Q: Mengapa file `MainActivity.kt` cukup panjang?**
  *A: Karena bertindak sebagai orkestrator utama yang menyatukan database lokal, sinkronisasi cloud, pemutar suara notifikasi, gestur layar lanjut, serta dialog-dialog bisnis penting.*
* **Q: Apakah aplikasi ini butuh koneksi internet untuk fitur suaranya?**
  *A: Tidak. Mesin suara AI Bayar berjalan 100% secara offline di dalam perangkat menggunakan kecerdasan pencocokan fonetik lokal.*

---
*Dokumen panduan teknis ini disusun khusus untuk menjelaskan arsitektur kode aplikasi BukuKredit.*
