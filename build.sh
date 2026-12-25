#!/usr/bin/env bash
# Build Chess Overlay APK (Fase 4: Stockfish 19 + Maia-3 5M) without Gradle.
set -euo pipefail

export JAVA_HOME="$HOME/tools/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$HOME/tools/sdk"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-34/android.jar"
ORT_JAR="libs/ort-classes.jar"

cd "$(dirname "$0")"
rm -rf build dist
mkdir -p build/classes build/dex build/gen dist

"$BT/aapt2" link -o build/base.apk --manifest AndroidManifest.xml -I "$AJ" -A assets \
      --java build/gen --min-sdk-version 29 --target-sdk-version 34 --version-code 4 --version-name 4.0

javac -nowarn -classpath "$AJ:$ORT_JAR" -d build/classes $(find java build/gen -name '*.java')

"$BT/d8" --lib "$AJ" --output build/dex $(find build/classes -name '*.class') "$ORT_JAR"

python3 - <<'PY'
import zipfile, shutil
shutil.copyfile('build/base.apk', 'build/withdex.apk')
with zipfile.ZipFile('build/withdex.apk', 'a', zipfile.ZIP_DEFLATED, compresslevel=6) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
    for so in ['libstockfish.so', 'libonnxruntime.so', 'libonnxruntime4j_jni.so']:
        z.write('libs/arm64-v8a/' + so, 'lib/arm64-v8a/' + so)
PY

"$BT/zipalign" -f 4 build/withdex.apk build/aligned.apk

# Keep the same key between builds so a new APK installs over an old one.
mkdir -p keystore
if [ ! -f keystore/debug.keystore ]; then
  keytool -genkeypair -keystore keystore/debug.keystore -storepass android -keypass android \
    -alias overlay -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Chess Overlay, O=Freebuff, C=ID" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks keystore/debug.keystore --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias overlay --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out dist/chess-overlay.apk build/aligned.apk
"$BT/apksigner" verify --verbose dist/chess-overlay.apk | head -4
"$BT/aapt2" dump badging dist/chess-overlay.apk | grep -E "^(package|sdkVersion|targetSdkVersion|application-label:|launchable-activity)"
ls -la dist/chess-overlay.apk
