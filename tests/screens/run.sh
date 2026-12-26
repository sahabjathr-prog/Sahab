#!/usr/bin/env bash
# Draws the real screens without a phone (Robolectric) and checks them: bash tests/screens/run.sh OUTDIR
# Needs ANDROID_HOME (platform 35, build-tools 35.0.0), Java 21 and Gradle 8. Work is done in out/screens.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd);root=$here/../..;P=$root/out/screens;mkdir -p "$1";O=$(realpath "$1")
rm -rf "$P/src";mkdir -p "$P/src/main/java/app/sahab/video" "$P/src/test/java"
cp "$here"/*.gradle "$here/gradle.properties" "$P/";echo "sdk.dir=$ANDROID_HOME" > "$P/local.properties"
cp "$root"/android/*.java "$P/src/main/java/app/sahab/video/";cp -r "$root"/android/{res,assets} "$P/src/main/";cp "$here/ShotTest.java" "$P/src/test/java/"
python3 - "$root/android/AndroidManifest.xml" "$P/src/main" <<'Y'
import re,sys,zipfile
m=re.sub(r' package="[^"]*"| android:version\w+="[^"]*"|<uses-sdk[^>]*/>','',open(sys.argv[1]).read())
open(sys.argv[2]+'/AndroidManifest.xml','w').write(m)
open(sys.argv[2]+'/assets/engine.id','w').write('0123456789abcdef');open(sys.argv[2]+'/assets/engine.version','w').write('2026121201')
zipfile.ZipFile(sys.argv[2]+'/assets/runtime.zip','w').writestr('links','')
Y
cd "$P" && "${GRADLE:-gradle}" --console=plain -q testDebugUnitTest -Dout="$O"
