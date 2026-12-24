# Panduan Build R8 Tingkat Lanjut & GitHub Actions — BukuKredit

Dokumen ini merangkum konfigurasi **Build R8 Tingkat Lanjut** (`v2.41.0`, Build `57`) serta alur **GitHub Actions CI/CD** untuk repositori `cahyonoAsr/BukuKredit`.

## 1. Optimasi R8 Tingkat Lanjut yang Diaktifkan
- **`app/proguard-rules.pro`**:
  - `-optimizationpasses 5`, `-allowaccessmodification`, `-mergeinterfacesaggressively`
  - `-repackageclasses 'o'` & `-renamesourcefileattribute SourceFile` (menyembunyikan struktur paket/nama file `.kt` asli)
  - `-keepattributes ...,SourceFile,LineNumberTable` agar stack trace crash tetap bisa dideobfuskasi memakai `mapping.txt`
  - Keep rules aman untuk model Firestore (`@Keep`, `data.model.**`, `data.preferences.**`), enum aplikasi, Coroutines, Credentials, Biometric, dan MMKV
  - Stripping `Log.v`, `Log.d`, `Log.i`, dan `Log.isLoggable` (`Log.w` & `Log.e` tetap disimpan untuk diagnostik error)
- **`app/build.gradle.kts`**:
  - `isDebuggable = false`, `isJniDebuggable = false`, `isPseudoLocalesEnabled = false`
  - `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true` (AGP 9.1.1 menjalankan R8 Full Mode secara default)
  - `ndk.abiFilters` untuk varian `r8` disetel ke `arm64-v8a` & `armeabi-v7a` agar lib emulator `x86`/`x86_64` tidak ikut terkemas (varian `release` AAB tetap membawa seluruh ABI untuk split Google Play)
  - `vcsInfo { include = false }` (tidak menyematkan metadata git ke dalam APK)
  - Pembersihan `packaging.resources.excludes` untuk lisensi/metadata/proto redundan (tetap mempertahankan `META-INF/services/**` dan `assets/dexopt/baseline.prof*`)

## 2. Daftar GitHub Secrets yang Diperlukan
Tambahkan melalui **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Wajib? | Keterangan |
| :--- | :---: | :--- |
| `GOOGLE_SERVICES_JSON_BASE64` | **Wajib** | Base64 dari `app/google-services.json`. Nilai siap salin tersedia di artefak `GitHub_Secrets_BukuKredit.md`. |
| `DEBUG_KEYSTORE_BASE64` | **Wajib (R8 APK)** | Base64 dari `debug.keystore` (SHA-1 `3E:48:E3:5B:51:99:1F:CA:BC:59:63:45:44:3C:15:40:B3:BE:D4:01`). Tersedia di `GitHub_Secrets_BukuKredit.md`. |
| `RELEASE_KEYSTORE_BASE64` | Opsional (Play Store) | Base64 dari `my-upload-key.jks` untuk build `:app:bundleRelease` (`.aab`). |
| `STORE_PASSWORD` | Opsional (Play Store) | Password keystore rilis Play Store. |
| `KEY_PASSWORD` | Opsional (Play Store) | Password key alias rilis Play Store. |
| `KEY_ALIAS` | Opsional (Play Store) | Alias key rilis (default: `upload`). |
| `FIREBASE_APPCHECK_DEBUG_TOKEN` | Opsional | Token debug Firebase App Check jika ingin dimasukkan ke `.env` saat build CI. |

> Jangan pernah meng-commit `app/google-services.json`, `debug.keystore`, `.env`, atau `my-upload-key.jks` ke repositori GitHub.

## 3. Cara Menjalankan Build R8 di GitHub Actions
1. **Manual (`workflow_dispatch`)**:
   - Buka tab **Actions → Build Advanced R8 & GitHub Release → Run workflow**.
   - Pilih `build_target`: `r8_apk`, `release_aab`, atau `all`.
   - Centang `create_github_release` jika ingin langsung mengunggah ke **GitHub Releases**.
2. **Otomatis lewat Git Tag**:
   ```bash
   git tag v2.41.0
   git push origin v2.41.0
   ```
   Workflow otomatis menjalankan unit test, build R8 APK, verifikasi tanda tangan + manifest, membuat `.sha256` + arsip `mapping.zip`, dan menerbitkan GitHub Release.
3. **Lokal**:
   ```bash
   ./scripts/build-r8-advanced.sh
   ```

## 4. Cara Push Branch Lokal `main` ke GitHub
Token integrasi GitHub di lingkungan remote ini mengembalikan **HTTP 403** saat `git push`, dan `origin/main` masih menyimpan 2 commit lama (`b7180e0` dan `802d37f`) yang tidak ada di riwayat lokal. Jalankan dari komputer lokal Anda (atau setelah token diberi izin `Contents: Read and write`):

```bash
# 1. Periksa perbedaan terhadap origin/main
git fetch origin
git log --oneline --graph --decorate origin/main..HEAD

# 2. Push branch lokal ke GitHub (gunakan --force-with-lease hanya setelah yakin riwayat lokal terbaru adalah sumber kebenaran)
git push -u origin main
```

## 5. Dekode Stack Trace R8 dengan `mapping.txt`
Setiap rilis menghasilkan `BukuKredit-v<versi>-r8-mapping.zip` yang berisi `mapping.txt`, `seeds.txt`, `usage.txt`, `configuration.txt`, dan `resources.txt`.
Gunakan tool `retrace` (tersedia di Android SDK / R8 jar) untuk mengembalikan stack trace terobfuskasi:
```bash
retrace mapping.txt stacktrace.txt
```
