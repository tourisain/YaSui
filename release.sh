#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

NO_BUMP=0
BUMP_ARGS=()
for arg in "$@"; do
  case "$arg" in
    --no-bump) NO_BUMP=1 ;;
    --minor) BUMP_ARGS+=("--minor") ;;
    --major) BUMP_ARGS+=("--major") ;;
    -h|--help)
      echo "Usage: ./release.sh [--no-bump] [--minor|--major]"
      echo "  default: increment versionCode + patch, build, sign and verify"
      echo "  --no-bump: build the current version.properties unchanged"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      exit 2
      ;;
  esac
done

if [[ "$NO_BUMP" -eq 0 ]]; then
  python3 tools/bump_version.py "${BUMP_ARGS[@]}"
fi

VERSION_NAME="$(sed -n 's/^versionName=//p' version.properties)"
VERSION_CODE="$(sed -n 's/^versionCode=//p' version.properties)"
if [[ -z "$VERSION_NAME" || -z "$VERSION_CODE" ]]; then
  echo "version.properties is incomplete" >&2
  exit 1
fi

GRADLE="./gradlew"
if [[ ! -f "$GRADLE" ]]; then
  GRADLE="$(find "$HOME/.gradle/wrapper/dists" -path '*/gradle-*/bin/gradle' -type f 2>/dev/null | sort -V | tail -1)"
fi
if [[ -z "$GRADLE" || ! -f "$GRADLE" ]]; then
  echo "Gradle not found." >&2
  exit 1
fi

echo "Building YaSui ${VERSION_NAME} (${VERSION_CODE})"
if [[ -x "$GRADLE" ]]; then
  "$GRADLE" --no-daemon --console=plain :app:clean :app:assembleRelease
else
  sh "$GRADLE" --no-daemon --console=plain :app:clean :app:assembleRelease
fi

SRC_APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
[[ -f "$SRC_APK" ]] || { echo "Release APK missing" >&2; exit 1; }

SDK_DIR="$(sed -n 's/^sdk.dir=//p' local.properties)"
if [[ -z "$SDK_DIR" ]]; then
  SDK_DIR="${ANDROID_HOME:-$HOME/android-sdk}"
fi

APKSIGNER="$SDK_DIR/build-tools/37.0.0/apksigner"
if [[ ! -f "$APKSIGNER" ]]; then
  APKSIGNER="$(find "$SDK_DIR/build-tools" -name apksigner -type f 2>/dev/null | sort -V | tail -1)"
fi
[[ -f "$APKSIGNER" ]] || { echo "apksigner not found" >&2; exit 1; }

AAPT2="/usr/bin/aapt2"
if ! "$AAPT2" version >/dev/null 2>&1; then
  AAPT2="$SDK_DIR/build-tools/37.0.0/aapt2"
fi
[[ -x "$AAPT2" ]] || { echo "aapt2 not found or not executable" >&2; exit 1; }

ZIPALIGN="/usr/bin/zipalign"
if [[ ! -x "$ZIPALIGN" ]]; then
  ZIPALIGN="$SDK_DIR/build-tools/37.0.0/zipalign"
fi

mkdir -p dist "dist/verify"
DIST_APK="$ROOT/dist/YaSui-v${VERSION_NAME}.apk"
cp "$SRC_APK" "$DIST_APK"

echo "Verifying ZIP alignment"
python3 tools/check_zip_align.py "$DIST_APK" | tee "dist/verify/YaSui-v${VERSION_NAME}.zipalign.txt"
if [[ -x "$ZIPALIGN" ]]; then
  "$ZIPALIGN" -c -p 4 "$DIST_APK"
fi

echo "Verifying APK signature"
"$APKSIGNER" verify --verbose --print-certs "$DIST_APK" | tee "dist/verify/YaSui-v${VERSION_NAME}.verify.txt"

CERT_SHA256="$(
  grep -m1 -E 'certificate SHA-256 digest:' "dist/verify/YaSui-v${VERSION_NAME}.verify.txt" \
    | sed 's/.*: //' | tr 'A-F' 'a-f'
)"
if [[ -z "$CERT_SHA256" ]]; then
  echo "Could not read the signing certificate." >&2
  exit 1
fi

CERT_PIN="$ROOT/signing/cert.sha256"
if [[ -f "$CERT_PIN" ]]; then
  PINNED_SHA256="$(tr -d '[:space:]' < "$CERT_PIN" | tr 'A-F' 'a-f')"
  if [[ "$PINNED_SHA256" != "$CERT_SHA256" ]]; then
    echo "Signing certificate mismatch! Refusing to ship." >&2
    echo "Expected: $PINNED_SHA256" >&2
    echo "Found:    $CERT_SHA256" >&2
    exit 1
  fi
else
  printf '%s\n' "$CERT_SHA256" > "$CERT_PIN"
fi

echo "Checking package identity and Android version"
BADGING="$("$AAPT2" dump badging "$DIST_APK")"
printf '%s\n' "$BADGING" \
  | grep -E '^(package:|sdkVersion:|targetSdkVersion:|application-label:)' \
  | tee "dist/verify/YaSui-v${VERSION_NAME}.badging.txt"
if ! printf '%s\n' "$BADGING" | grep -Fq \
  "package: name='com.tourisain.yasui' versionCode='${VERSION_CODE}' versionName='${VERSION_NAME}'"; then
  echo "Package identity or version does not match version.properties." >&2
  exit 1
fi

( cd dist && sha256sum "YaSui-v${VERSION_NAME}.apk" > "YaSui-v${VERSION_NAME}.sha256" )

DELIVERY_DIR="/sdcard/Download/DSH-Go"
mkdir -p "$DELIVERY_DIR"
cp "$DIST_APK" "$DELIVERY_DIR/YaSui-v${VERSION_NAME}.apk"
cp "dist/verify/YaSui-v${VERSION_NAME}.verify.txt" "$DELIVERY_DIR/YaSui-v${VERSION_NAME}.verify.txt"
cp "dist/YaSui-v${VERSION_NAME}.sha256" "$DELIVERY_DIR/YaSui-v${VERSION_NAME}.sha256"

echo
echo "YaSui ${VERSION_NAME} (${VERSION_CODE}) is signed and verified."
echo "Certificate SHA-256: $CERT_SHA256"
echo "APK: $DIST_APK"
echo "Copy: $DELIVERY_DIR/YaSui-v${VERSION_NAME}.apk"
