#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
B=${BUILD_TOOLS:-$SDK/build-tools/35.0.0}
API=${ANDROID_JAR:-$SDK/platforms/android-35/android.jar}
test -r "$API" && test -x "$B/aapt" || { echo "Set ANDROID_HOME to your Android SDK (platform 35, build-tools 35.0.0)"; exit 1; }
B=$(realpath "$B")
API=$(realpath "$API")
mkdir -p out
base=$PWD
T=$(mktemp -d "$PWD/out/build.XXXXXX")
mkdir -p "$T/classes"
python3 tools/check.py
unzip -q release/Sahab.apk assets/runtime.zip 'lib/*' -d "$T"
cd android
zip -q "$T/assets/runtime.zip" engine.py
"$B/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$API" -F "$T/base.apk"
java -jar ../tools/ecj-3.38.0.jar -nowarn -8 -proc:none -classpath "$API" -d "$T/classes" Main.java
cd "$T"
"$B/d8" --lib "$API" --min-api 29 classes/app/sahab/video/*.class
zip -q base.apk classes.dex
zip -q -0 base.apk assets/runtime.zip lib/arm64-v8a/*.so
"$B/zipalign" -f 4 base.apk aligned.apk
if [ -z "${SAHAB_KEY:-}" ]; then
 cp aligned.apk "$base/out/Sahab-unsigned.apk"
 echo "Unsigned APK in out/. Supply SAHAB_KEY to sign."
else
 if [ -z "${PASS:-}" ]; then read -rs -p 'Keystore password: ' PASS; echo; fi
 export PASS
 "$B/apksigner" sign --ks "$SAHAB_KEY" --ks-pass env:PASS --out "$base/out/Sahab.apk" aligned.apk
 "$B/apksigner" verify --verbose --print-certs "$base/out/Sahab.apk"
fi
