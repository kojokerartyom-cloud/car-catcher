#!/usr/bin/env bash
# Builds and signs the test APK with the Android SDK tools only (no Gradle). Used by .github/workflows/apk.yml.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
BT="$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)"
PJ="$SDK/platforms/android-34/android.jar"
[ -f "$PJ" ] || PJ="$(ls -d "$SDK"/platforms/android-[0-9]*/ | sort -V | tail -1)android.jar"
VC="${VC:-1}"
echo "build-tools: $BT  platform: $PJ  versionCode: $VC"
rm -rf out && mkdir -p out/gen out/obj out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$PJ" --manifest AndroidManifest.xml out/res.zip --java out/gen \
  --min-sdk-version 29 --target-sdk-version 34 --version-code "$VC" --version-name "1.0.$VC"
javac -source 8 -target 8 -bootclasspath "$PJ" -nowarn -d out/obj $(find src out/gen -name '*.java')
"$BT/d8" --release --min-api 29 --lib "$PJ" --output out/dex $(find out/obj -name '*.class')
cp out/base.apk out/unsigned.apk
(cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 out/unsigned.apk out/aligned.apk
if [ -n "${KEYSTORE_B64:-}" ]; then echo "$KEYSTORE_B64" | base64 -d > out/ks.jks; else
  keytool -genkeypair -keystore out/ks.jks -storepass android -keypass android -alias cc -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Car catcher test"; KS_PASS=android; fi
"$BT/apksigner" sign --ks out/ks.jks --ks-pass "pass:${KS_PASS:-android}" --out out/car-catcher.apk out/aligned.apk
"$BT/apksigner" verify out/car-catcher.apk
ls -la out/car-catcher.apk
