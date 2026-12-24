# Test Plan Lengkap — Aplikasi BukuKredit v2.39.0

Dokumen rencana pengujian otomatis & manual (Positive, Negative, dan Edge Cases) untuk seluruh modul utama aplikasi **BukuKredit v2.39.0 (Build 50)**.

---

## Modul 1: Autentikasi Google, Sandi Master Tanpa Hardcode, OTP Email & Pendaftaran Otomatis 7 Hari

| ID Tes | Nama Fitur | Prasyarat | Langkah Pengujian | Data Uji | Hasil yang Diharapkan (Expected Result) |
|---|---|---|---|---|---|
| TC-AUTH-001 | Layar Awal & Login Google (Positive) | Pengguna belum masuk akun Google | 1. Buka aplikasi pertama kali.<br>2. Periksa tampilan hangat `Welcome back` & tombol `Masuk dengan Google`.<br>3. Ketuk tombol Google dan pilih akun terdaftar. | Akun Google aktif (`saputragadel@gmail.com` / akun cabang) | Autentikasi Google sukses dan pengguna diarahkan ke layar `RoleLoginScreen`. |
| TC-AUTH-002 | Hapus Sandi Master Tertanam & Buat Sandi Baru (Positive/Negative) | Akun Master belum memiliki hash sandi tersimpan | 1. Masuk sebagai Master (`saputragadel@gmail.com`).<br>2. Uji verifikasi dengan sandi lama/sembarang.<br>3. Buat sandi baru (>= 8 karakter) + konfirmasi di form login. | Sandi lama/sembarang (Negative) vs `KunciUtama#2026` (Positive) | Tidak ada sandi tertanam yang diterima; form buat sandi baru menyimpan hash PBKDF2-SHA256 secara lokal & cloud lalu langsung masuk Beranda. |
| TC-AUTH-003 | Lupa Sandi via OTP Email (Positive) | Pengguna berada di `RoleLoginScreen` | 1. Ketuk `🔑 Lupa Sandi`.<br>2. Kirim kode OTP 6 digit ke email terdaftar.<br>3. Masukkan kode OTP valid.<br>4. Tetapkan sandi baru >= 8 karakter. | Email: `toko.baru@gmail.com`, OTP 6 digit CSPRNG, Sandi baru: `SandiReset#2026` | OTP terverifikasi, sandi baru tersimpan (hash PBKDF2), dan pengguna dapat langsung login dengan sandi baru. |
| TC-AUTH-004 | Proteksi Brute-Force & Kedaluwarsa OTP (Negative/Edge) | Tantangan OTP aktif (TTL 5 menit) | 1. Masukkan OTP salah 5 kali berturut-turut.<br>2. Uji kirim ulang sebelum 60 detik.<br>3. Uji OTP benar setelah 5 menit + 1 ms. | Kode salah `000000` (5x); cooldown < 60 dtk; waktu > 300.000 ms | Setelah 5 salah OTP terkunci (`lockedOut = true`), kirim ulang ditahan 60 detik, dan OTP kedaluwarsa ditolak meski kode benar. |
| TC-AUTH-005 | Pendaftaran Super User Otomatis Aktif 7 Hari (Positive/Boundary) | Akun Google cabang baru belum terdaftar | 1. Buka `Sign up` -> `Pendaftaran Super User`.<br>2. Isi nama, WA, usaha, alamat, dan sandi baru.<br>3. Verifikasi Google.<br>4. Cek masa aktif hari ke-0, hari ke-6, dan hari ke-7 + 1 ms. | `cabang.baru@gmail.com`, `requestedDays = 7` | Akun langsung aktif otomatis selama 7 hari penuh (hari ke-0..6 aktif, hari ke-7 + 1 ms otomatis `EXPIRED`). |
| TC-AUTH-006 | Blokir Pendaftar oleh Super User Utama (Negative/Security) | Pendaftar cabang masih dalam masa aktif 7 hari | 1. Login sebagai Super User Utama (`saputragadel@gmail.com`).<br>2. Tekan tombol `Blokir` pada kartu pendaftar baru.<br>3. Coba akses kembali dari akun cabang. | `active = false`, `status = REJECTED`, alasan blokir | Akses akun cabang langsung dicabut (`SUSPENDED`) seketika meski belum 7 hari dan tidak bisa mendaftar ulang diam-diam. |

---

## Modul 2: Pelanggan Macet Global (Lintas Akun), Isolasi Multi-Tenant (RBAC), Pelanggan, Barang & Transaksi

| ID Tes | Nama Fitur | Prasyarat | Langkah Pengujian | Data Uji | Hasil yang Diharapkan (Expected Result) |
|---|---|---|---|---|---|
| TC-MACET-001 | Visibilitas & Pelaporan Pelanggan Macet Global Lintas Akun (Positive) | Akun Super User cabang, User, dan Kolektor masuk | 1. Ketuk tombol `▲ Macet (N)` di kanan atas (atau `Pelanggan Macet` di Navigasi Atas).<br>2. Laporkan pelanggan macet (dari data pelanggan atau input manual).<br>3. Cek dari akun Super User lain, User, dan Kolektor. | Koleksi global `sharedBadDebtCustomers`, nama/NIK/HP/foto/alasan | Laporan tersimpan ke koleksi global dan langsung terlihat real-time oleh seluruh Super User, User, dan Kolektor lainnya. |
| TC-MACET-002 | Pembatasan Hapus Khusus Super User Utama (Negative/Security) | Terdapat data di `sharedBadDebtCustomers` | 1. Buka detail Pelanggan Macet sebagai Super User non-Master, User, dan Kolektor.<br>2. Uji `BadDebtRegistryEngine.canDeleteRecord(...)` dan aturan Firestore `delete`/`update`.<br>3. Ulangi sebagai Super User Utama (`saputragadel@gmail.com`). | Non-master vs `saputragadel@gmail.com` (`SUPER_USER` vs `USER`/`COLEKTOR`) | Tombol Hapus tidak tampil & API/Firestore Rules menolak keras semua akun selain Super User Utama (`saputragadel@gmail.com` peran `SUPER_USER`). |
| TC-MACET-003 | Pencocokan NIK/HP, Anti-Salah-Sasaran & Peringatan Buat Kredit (Edge) | Pelanggan terdaftar di daftar macet global | 1. Pilih pelanggan dengan NIK bertanda hubung atau HP `+62` di `CreateCreditDialog`.<br>2. Uji pelanggan bernama sama dengan NIK & HP berbeda.<br>3. Uji batas auto-deteksi telat 90 hari vs 91 hari & kontrak lunas. | NIK `3201-1234 5678-0001`, HP `+62 812...`, telat 90 hr vs 91 hr | Banner merah `PERINGATAN: PELANGGAN MACET GLOBAL` muncul akurat; nama sama beda NIK/HP tidak terkena peringatan palsu; batas otomatis tepat `> 90` hari. |
| TC-RBAC-001 | Isolasi Data Super User, User, & Kolektor (Positive/Edge) | Terdapat 2 User & 3 Kolektor dalam 1 workspace | 1. Filter data dengan peran `SUPER_USER`, `USER A`, `USER B`, dan `COLEKTOR A1`.<br>2. Uji `actorAccountId` kosong (fail-closed). | 4 pelanggan, 4 kontrak, 4 transaksi kas | Super User melihat semua; User A/B hanya melihat data & kolektornya; Kolektor hanya melihat tagihan tugasnya; ID kosong mengembalikan 0 data. |
| TC-CUST-001 | Normalisasi KTP & Detail Kartu Pelanggan (Positive/Edge) | Berada di tab `Data` | 1. Masukkan NIK bertanda hubung & spasi.<br>2. Ketuk kartu pelanggan untuk melihat detail lengkap dengan tombol Edit, Hapus, dan `Laporkan Pelanggan Macet Global`. | NIK: `3201-1234 5678 0001` | NIK dinormalisasi ke `3201123456780001`; tombol detail dan laporan macet tampil rapi. |
| TC-MODE-001 | Beralih Mode Kredit <-> Hutang Piutang (Positive) | Berada di ruang kerja aktif | 1. Ubah mode ke `Hutang Piutang` lalu kembali ke `Kredit`.<br>2. Periksa label tab, struk, dan tala nada suara. | `AppOperatingMode.HUTANG_PIUTANG` <-> `KREDIT` | Label UI menyesuaikan (`Piutang`, `Debitur`) dan tala suara berbeda (`0.88f` vs `1.0f`) saat opsi pemisah nada aktif. |

---

## Modul 3: Tampilan Kaca Kristal Nova Studio, Navigasi Atas Kanan, Latar Galeri & Penjajaran 1 mm

| ID Tes | Nama Fitur | Prasyarat | Langkah Pengujian | Data Uji | Hasil yang Diharapkan (Expected Result) |
|---|---|---|---|---|---|
| TC-UI-001 | Batas Atas Melayang, Tombol `Macet (N)` & Navigasi Atas Kanan Ikon Grid (Positive) | Berada di tab mana saja (Beranda..Akun) | 1. Periksa kapsul batas atas melayang: judul di kiri, pil merah muda `▲ Macet (N)` di kanan, dan tombol lingkaran ikon 4 kotak (`GridView`) di paling kanan.<br>2. Ketuk ikon 4 kotak kanan -> cari `"Laporan"` lalu klik. | Query `"Laporan"`, Light & Dark mode | Tombol Navigasi Atas berada di kanan paling ujung dengan ikon 4 kotak sesuai referensi; panel 3 kartu kaca terbuka dan menyaring menu akurat. |
| TC-UI-002 | Mode Malam & Sembunyikan Navigasi Bawah (Positive) | Navigasi Atas terbuka | 1. Aktifkan sakelar `Mode Malam`.<br>2. Aktifkan sakelar `Sembunyikan Navigasi Bawah`.<br>3. Periksa dock bawah & ruang scroll bawah. | `themeMode = GLASS_DARK`, `hideBottomNavBar = true` | Tampilan berubah ke kaca kristal gelap, dock navigasi bawah hilang total, ruang scroll bawah penuh, dan Navigasi Atas tetap bisa diakses. |
| TC-UI-003 | Ganti Latar Galeri Tajam Tanpa Blur + Auto-Tema (Positive) | Gambar tersedia di galeri perangkat | 1. Ketuk `Ganti Latar Belakang`.<br>2. Pilih foto dari galeri.<br>3. Inspeksi kejernihan latar vs kartu/popup/FAB/dock. | Foto galeri (warna zamrud / biru laut / gelap) | Latar belakang 100% tajam (tidak blur), hanya tombol melayang/popup/kartu/navigasi yang blur, dan warna aksen seluruh aplikasi otomatis mengikuti warna foto. |
| TC-UI-004 | Kembali ke Default Tampilan (Positive/Edge) | Latar galeri kustom & `hideBottomNavBar = true` aktif | 1. Ketuk `Kembali ke Default Tampilan`.<br>2. Cek file latar kustom, palet, dan dock bawah. | `resetAppearanceToDefault()` | File latar kustom terhapus, latar kembali ke Nova Studio default, dock bawah tampil kembali, dan `blurBackdropEnabled` tetap `false`. |
| TC-UI-005 | Penjajaran Jarak 1 mm (`6.dp`) di 5 Tab (Positive/Visual) | Berada di layar utama | 1. Bandingkan posisi atas `Kartu Total Piutang` (Beranda), `Tombol Cari` (Kredit, Data, Laporan), dan `Kartu Akun` (Akun). | `TOP_CONTENT_GAP_1MM_DP = 6.dp` | Seluruh 5 tab memiliki jarak atas identik `6.dp` (~1 mm) tepat di bawah kapsul batas atas melayang. |
| TC-PERF-001 | Scroll Mulus 60–120 FPS & Native Fling (Positive/Performance) | Daftar panjang di 5 tab dengan efek kaca blur aktif | 1. Fling cepat atas-bawah di semua 5 tab.<br>2. Verifikasi overscroll elastis & ketiadaan badai rekomposisi. | `ScrollableDefaults.flingBehavior()`, `CrystalGlassBlurNode` cached brushes | Scroll mulus tanpa merayap lamban, overscroll elastis berfungsi alami, dan blur node tidak mengalokasi objek `Brush` per frame. |

---

## Modul 4: Pengaturan Suara & 50 Efek Suara Unik

| ID Tes | Nama Fitur | Prasyarat | Langkah Pengujian | Data Uji | Hasil yang Diharapkan (Expected Result) |
|---|---|---|---|---|---|
| TC-SND-001 | Katalog 50 Efek Suara Unik Tanpa Duplikat (Positive) | Engine audio siap | 1. Sintesis PCM semua 50 clip di `SoundClip.playableClips`.<br>2. Hitung hash SHA-256 tiap PCM & validasi header WAV. | 50 enum `SoundClip` across 6 kategori | Jumlah tepat 50 suara, seluruh header `RIFF/WAVE` valid, dan seluruh 50 hash SHA-256 100% berbeda (0 duplikat). |
| TC-SND-002 | Pengaturan Suara Lengkap & Audisi Langsung (Positive) | Buka Pengaturan Suara (via Tab Akun atau Navigasi Atas) | 1. Ubah volume slider & paket suara.<br>2. Buka pemilih 50 suara untuk event `Pembayaran Cicilan`.<br>3. Cari/filter kategori lalu ketuk tombol putar & pilih. | Paket `CASH_REGISTER`, clip `COIN_CASCADE`, volume 80% | Audisi langsung berbunyi tanpa jeda, pilihan tersimpan ke MMKV, dan tombol Reset mengembalikan bawaan. |

---

## Modul 5: Keamanan, Baterai, Printer Thermal Bluetooth & Backup Excel/PDF

| ID Tes | Nama Fitur | Prasyarat | Langkah Pengujian | Data Uji | Hasil yang Diharapkan (Expected Result) |
|---|---|---|---|---|---|
| TC-SEC-001 | PIN Sensitif 6 Digit, Lockout & Anti-Screenshot (Positive/Negative) | Fitur keamanan aktif di Pengaturan | 1. Uji format PIN valid/salah.<br>2. Uji lockout bertahap pada percobaan gagal ke-5..7.<br>3. Verifikasi pelepasan `keepScreenOn` saat panas kritis / baterai <= 4%. | PIN `123456` vs `1234a`; baterai 4% non-cas vs cas | Format salah ditolak, lockout bertingkat berjalan (60s -> 120s -> 240s), dan layar otomatis dilepas demi keamanan perangkat saat kritis. |
| TC-PRT-001 | Format Struk Thermal 58mm/80mm & Backup Excel (Positive) | Data transaksi kredit & hutang tersedia | 1. Format struk ESC/POS 58mm/80mm (Kredit & Hutang).<br>2. Ekspor workbook Excel multi-sheet. | Transaksi lunas & cicilan berjalan | Byte ESC/POS & file `.xlsx` valid, bebas karakter corrupt, serta nama kolom sesuai mode aktif. |
