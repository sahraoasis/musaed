#!/bin/bash
# بناء «مساعدي» بدون Gradle: aapt2 + javac + d8 + zipalign + apksigner
# المتطلبات:
#   JDK 17            https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse
#   build-tools 34    https://dl.google.com/android/repository/build-tools_r34-linux.zip
#   platform 34       https://dl.google.com/android/repository/platform-34-ext7_r03.zip
#
# الاستخدام:
#   SDK=/path/to/sdk bash build.sh
#   SDK=/path/to/sdk KEYSTORE=/path/to/your.jks KEYSTORE_PASS=... KEY_ALIAS=... bash build.sh
#
# من غير KEYSTORE بيطلع APK غير موقّع (ينفع للتجربة، مش للتركيب فوق نسخة موقّعة).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${SDK:-/workspace/sdk}"
BT="$SDK/android-14"
PLATFORM="$SDK/android-34/android.jar"
JDK="${JDK:-$SDK/jdk17/bin}"
VER="${VER:-1.0.16}"
VC="${VC:-17}"

cd "$ROOT"
rm -rf build
mkdir -p build/res build/gen build/classes build/dex assets

echo "== aapt2 compile"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "== aapt2 link"
"$BT/aapt2" link -o build/base.apk -I "$PLATFORM" --manifest AndroidManifest.xml \
  -R build/res.zip -A assets --java build/gen \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VC" --version-name "$VER" --auto-add-overlay

echo "== javac"
"$JDK/javac" -source 8 -target 8 -nowarn -encoding UTF-8 -classpath "$PLATFORM" \
  -d build/classes $(find src build/gen -name '*.java')

echo "== d8"
"$BT/d8" --lib "$PLATFORM" --min-api 24 --output build/dex $(find build/classes -name '*.class')

echo "== package"
cp build/base.apk build/full.apk
(cd build/dex && zip -q -X ../full.apk classes.dex)

echo "== zipalign"
"$BT/zipalign" -p -f 4 build/full.apk build/aligned.apk

if [ -n "${KEYSTORE:-}" ] && [ -f "$KEYSTORE" ]; then
  echo "== sign"
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:${KEYSTORE_PASS:?}" \
    --ks-key-alias "${KEY_ALIAS:-}" --key-pass "pass:${KEYSTORE_PASS}" \
    --out "build/musaed-$VER.apk" build/aligned.apk
  "$BT/apksigner" verify --print-certs "build/musaed-$VER.apk"
  ls -la "build/musaed-$VER.apk"
else
  echo "== (بدون توقيع) build/musaed-$VER-unsigned.apk"
  cp build/aligned.apk "build/musaed-$VER-unsigned.apk"
fi
