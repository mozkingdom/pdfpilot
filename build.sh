#!/usr/bin/env bash
# PDFPilot manual build: aapt2 + javac + d8 + zipalign + apksigner (no Gradle).
# create by moz kingdom team
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$PWD"
TOOLCHAIN="${TOOLCHAIN:-$PWD/../jazvebar-android/toolchain}"
JAVA_HOME="${JAVA_HOME:-$TOOLCHAIN/jdk}"
ANDROID_HOME="${ANDROID_HOME:-$TOOLCHAIN/android-sdk}"
export JAVA_HOME ANDROID_HOME
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
OUT="$PWD/build"
rm -rf "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/aar" "$OUT/compiled.zip"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/aar/pdfbox" "$OUT/aar/tess"
echo "== Extracting AARs =="
(cd "$OUT/aar/pdfbox" && unzip -oq "$ROOT/app/libs/pdfbox-android.aar" classes.jar 'assets/*')
(cd "$OUT/aar/tess" && unzip -oq "$ROOT/app/libs/tesseract4android-4.9.0-arm.aar" classes.jar 'jni/*')
echo "== Resources =="
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/compiled.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets \
  --java "$OUT/gen" \
  --min-sdk-version 21 --target-sdk-version 35 \
  --version-code 3 --version-name 1.0.2 \
  "$OUT/compiled.zip"
# PDFBox fontbox cmap assets
mkdir -p "$OUT/assets-merge"
cp -r "$OUT/aar/pdfbox/assets/"* "$OUT/assets-merge/" 2>/dev/null || true
echo "== Java =="
find app/src/main/java "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -classpath "$ANDROID_JAR:$OUT/aar/pdfbox/classes.jar:$OUT/aar/tess/classes.jar:app/libs/bcprov-jdk15to18.jar" \
  -d "$OUT/classes" @"$OUT/sources.txt"
echo "== Dex (multidex) =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 21 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class') \
  "$OUT/aar/pdfbox/classes.jar" "$OUT/aar/tess/classes.jar" \
  $ROOT/app/libs/bcprov-jdk15to18.jar
echo "== Package =="
cp "$OUT/unsigned.apk" "$OUT/packaged.apk"
(cd "$OUT/dex" && zip -q "$OUT/packaged.apk" classes*.dex)
mkdir -p "$OUT/aar/tess/lib"
cp -r "$OUT/aar/tess/jni/arm64-v8a" "$OUT/aar/tess/jni/armeabi-v7a" "$OUT/aar/tess/lib/"
(cd "$OUT/aar/tess" && zip -q -r "$OUT/packaged.apk" lib)
(cd "$OUT" && zip -q -r "$OUT/packaged.apk" assets-merge >/dev/null 2>&1 || true)
# move fontbox assets to assets/ path inside apk
python3 - "$OUT/packaged.apk" "$OUT/assets-merge" <<'PY'
import zipfile, os, sys, shutil
apk, assets = sys.argv[1], sys.argv[2]
tmp = apk + ".tmp"
with zipfile.ZipFile(apk, 'r') as zin, zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        if item.filename.startswith('assets-merge/'):
            continue
        zout.writestr(item, zin.read(item.filename))
    for root, dirs, files in os.walk(assets):
        for name in files:
            full = os.path.join(root, name)
            arc = 'assets/' + os.path.relpath(full, assets)
            zout.write(full, arc)
shutil.move(tmp, apk)
print("fontbox assets merged")
PY
"$BT/zipalign" -f 4 "$OUT/packaged.apk" "$OUT/aligned.apk"
echo "== Sign =="
if [ -n "${RELEASE_KEYSTORE:-}" ] && [ -n "${RELEASE_KS_PASS_FILE:-}" ]; then
  "$BT/apksigner" sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --ks "$RELEASE_KEYSTORE" --ks-pass "file:$RELEASE_KS_PASS_FILE" \
    --ks-key-alias "${RELEASE_ALIAS:-mozkingdom}" \
    --out "$OUT/pdfpilot-1.0.2-release.apk" "$OUT/aligned.apk"
  APK="$OUT/pdfpilot-1.0.2-release.apk"
else
  KEYSTORE="$OUT/debug.keystore"
  [ -f "$KEYSTORE" ] || keytool -genkeypair -keystore "$KEYSTORE" -storepass android \
    -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Moz Kingdom,C=IR"
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/pdfpilot-1.0.2-debug.apk" "$OUT/aligned.apk"
  APK="$OUT/pdfpilot-1.0.2-debug.apk"
fi
echo "== Verify =="
"$BT/apksigner" verify --verbose --print-certs "$APK"
"$BT/zipalign" -c 4 "$APK" && echo "zipalign OK"
"$BT/aapt2" dump badging "$APK" | sed -n '1,10p'
"$BT/aapt2" dump permissions "$APK" || true
unzip -l "$APK" | grep -E "lib/|classes.*dex" | head -20
ls -lh "$APK"; sha256sum "$APK"; echo "APK: $APK"
