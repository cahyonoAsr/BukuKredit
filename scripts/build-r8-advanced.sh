#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

VERSION_NAME="$(grep -E '^\s*versionName\s*=' app/build.gradle.kts | head -n1 | sed -E 's/.*"([^"]+)".*/\1/')"
VERSION_CODE="$(grep -E '^\s*versionCode\s*=' app/build.gradle.kts | head -n1 | sed -E 's/.*=\s*([0-9]+).*/\1/')"

if [[ -z "$VERSION_NAME" || -z "$VERSION_CODE" ]]; then
  echo "ERROR: Gagal membaca versionName/versionCode dari app/build.gradle.kts" >&2
  exit 1
fi

echo "==> BukuKredit Advanced R8 Build: v${VERSION_NAME} (Build ${VERSION_CODE})"

./gradlew :app:assembleR8 --console=plain

SRC_APK="app/build/outputs/apk/r8/app-r8.apk"
OUT_DIR="app/build/outputs/apk/r8"
OUT_APK="${OUT_DIR}/BukuKredit-v${VERSION_NAME}-r8.apk"
SHA_FILE="${OUT_APK}.sha256"
MAPPING_DIR="app/build/outputs/mapping/r8"
MAPPING_ZIP="${OUT_DIR}/BukuKredit-v${VERSION_NAME}-r8-mapping.zip"
MERGED_MANIFEST="app/build/intermediates/merged_manifest/r8/processR8MainManifest/AndroidManifest.xml"

if [[ ! -f "$SRC_APK" ]]; then
  echo "ERROR: APK hasil build tidak ditemukan: $SRC_APK" >&2
  exit 1
fi

cp -f "$SRC_APK" "$OUT_APK"

# Detect latest apksigner in ANDROID_HOME / ANDROID_SDK_ROOT
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
APKSIGNER=""
if [[ -n "$SDK_ROOT" && -d "$SDK_ROOT/build-tools" ]]; then
  LATEST_BT="$(ls -1 "$SDK_ROOT/build-tools" | sort -V | tail -n1)"
  if [[ -x "$SDK_ROOT/build-tools/${LATEST_BT}/apksigner" ]]; then
    APKSIGNER="$SDK_ROOT/build-tools/${LATEST_BT}/apksigner"
  fi
fi

if [[ -n "$APKSIGNER" ]]; then
  echo "==> Verifikasi tanda tangan APK ($APKSIGNER)"
  "$APKSIGNER" verify --print-certs "$OUT_APK"
else
  echo "WARNING: apksigner tidak ditemukan di ANDROID_HOME/build-tools, melewati verifikasi tanda tangan." >&2
fi

# Verify merged manifest stays free from persistent foreground service entries
if [[ -f "$MERGED_MANIFEST" ]]; then
  if grep -nE "SuperUserRealtimeAlertService|FOREGROUND_SERVICE" "$MERGED_MANIFEST"; then
    echo "ERROR: Ditemukan referensi Foreground Service yang dilarang pada merged manifest R8!" >&2
    exit 1
  fi
  echo "==> Merged manifest R8 bersih (tanpa FOREGROUND_SERVICE / SuperUserRealtimeAlertService)."
fi

# Generate SHA-256 checksum
sha256sum "$OUT_APK" | tee "$SHA_FILE"

# Archive R8 mapping files for crash stack-trace deobfuscation
if [[ -d "$MAPPING_DIR" ]]; then
  rm -f "$MAPPING_ZIP"
  FILES_TO_ZIP=()
  for f in mapping.txt seeds.txt usage.txt configuration.txt resources.txt; do
    if [[ -f "${MAPPING_DIR}/${f}" ]]; then
      FILES_TO_ZIP+=("$f")
    fi
  done
  if [[ ${#FILES_TO_ZIP[@]} -gt 0 ]]; then
    (cd "$MAPPING_DIR" && zip -q -9 "${ROOT_DIR}/${MAPPING_ZIP}" "${FILES_TO_ZIP[@]}")
    echo "==> Arsip mapping R8 tersimpan: $MAPPING_ZIP ($(du -h "$MAPPING_ZIP" | cut -f1))"
  fi
fi

echo "==> Ringkasan Isi & Ukuran APK"
APK_BYTES="$(wc -c < "$OUT_APK" | tr -d ' ')"
echo "APK: $OUT_APK (${APK_BYTES} bytes / $(du -h "$OUT_APK" | cut -f1))"
unzip -l "$OUT_APK" | grep -E "classes.*\.dex|lib/.*\.so$|resources\.arsc|baseline\.prof|META-INF/version-control-info|META-INF/.*LICENSE" || true
echo "==> Selesai: BukuKredit v${VERSION_NAME} (Build ${VERSION_CODE})"
