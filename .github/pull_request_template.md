## Ringkasan Perubahan
- Jelaskan fitur atau perbaikan yang diubah secara singkat.

## Daftar Periksa Sebelum Merge
- [ ] Unit test (`./gradlew :app:testDebugUnitTest`) lulus tanpa error.
- [ ] Build Advanced R8 (`./scripts/build-r8-advanced.sh`) lulus & tanda tangan APK terverifikasi.
- [ ] Tidak ada rahasia/file sensitif yang ikut di-commit (`app/google-services.json`, `debug.keystore`, `.env`, `my-upload-key.jks`).
- [ ] Tidak ada izin `FOREGROUND_SERVICE` atau kode dinamis (DCL) yang ditambahkan.
- [ ] `versionCode` dan `versionName` di `app/build.gradle.kts` sudah diperbarui jika membuat rilis baru.
