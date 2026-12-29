#!/usr/bin/env bash
# بناء نسخة إصدار موقّعة من غير Gradle: aapt2 + javac + d8 + apksigner.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/sdk}}"
BT="${BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)}"
PLATFORM="${PLATFORM_JAR:-$(ls -d "$SDK"/platforms/android-* 2>/dev/null | sort -V | tail -1)/android.jar}"
JAVAC="${JAVAC:-javac}"
VERSION_NAME="${VERSION_NAME:-1.0.0}"
VERSION_CODE="${VERSION_CODE:-1}"
KEYSTORE="${KEYSTORE:-keys/muse-accounts.jks}"
KS_PASS_FILE="${KS_PASS_FILE:-keys/store.pass}"
KS_ALIAS="${KS_ALIAS:-muse-accounts}"
OUT="${OUT:-build/muse-accounts.apk}"

[ -f libs/webkit.jar ] || ./deps.sh

rm -rf build/obj build/gen build/classes build/dex
mkdir -p build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$PLATFORM" --manifest AndroidManifest.xml \
  -R build/res.zip --java build/gen \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --auto-add-overlay

find java build/gen -name '*.java' > build/sources.txt
"$JAVAC" -source 8 -target 8 -encoding UTF-8 -nowarn -bootclasspath "$PLATFORM" \
  -classpath "libs/webkit.jar:libs/annotation.jar:libs/ann-exp.jar:libs/core.jar:libs/collection.jar:libs/lifecycle-common.jar:libs/lifecycle-runtime.jar:libs/versionedparcelable.jar" \
  -d build/classes @build/sources.txt

"$BT/d8" --lib "$PLATFORM" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class') libs/*.jar

cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -X ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

mkdir -p "$(dirname "$OUT")"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "file:$KS_PASS_FILE" --ks-key-alias "$KS_ALIAS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk
"$BT/apksigner" verify --print-certs "$OUT" | head -5
echo "OK $OUT"
