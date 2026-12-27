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
trap 'rm -rf "$T"' EXIT
mkdir -p "$T/classes"
cd android
"$B/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$API" -F "$T/base.apk"
java -jar ../tools/ecj-3.38.0.jar -nowarn -8 -proc:none -classpath "$API" -d "$T/classes" *.java
cd "$T"
"$B/d8" --lib "$API" --min-api 29 classes/app/sahab/video/*.class
zip -q base.apk classes.dex
if [ -n "${SAHAB_KEY:-}" ] && [ -z "${PASS:-}" ]; then read -rs -p 'Keystore password: ' PASS; echo; fi
export PASS=${PASS:-}
# The same app twice, one key and one number: a phone holds only one of them. Sahab-32 is for phones whose Android is 32-bit.
for abi in arm64-v8a armeabi-v7a; do
 name=Sahab; [ $abi = arm64-v8a ] || name=Sahab-32
 mkdir "$T/$abi"; cd "$T/$abi"
 python3 "$base/tools/fetch_engine.py" . $abi
 cp ../base.apk .
 zip -q base.apk assets/engine.id assets/engine.version
 zip -q -0 base.apk assets/runtime.zip lib/$abi/*.so
 "$B/zipalign" -f 4 base.apk aligned.apk
 python3 "$base/tools/check.py" aligned.apk
 if [ -z "${SAHAB_KEY:-}" ]; then
  cp aligned.apk "$base/out/$name-unsigned.apk"
  echo "Unsigned $name in out/. Supply SAHAB_KEY to sign."
 else
  "$B/apksigner" sign --ks "$SAHAB_KEY" --ks-pass env:PASS --out "$base/out/$name.apk" aligned.apk
  "$B/apksigner" verify --verbose --print-certs "$base/out/$name.apk"
 fi
done
