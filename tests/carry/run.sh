#!/usr/bin/env bash
# The sending from phone to phone, without phones: bash tests/carry/run.sh
set -euo pipefail
cd "$(dirname "$0")/../.."
mkdir -p out/cache;j=out/cache/json-20250517.jar
[ -s $j ] || curl -sSfL --retry 3 -o $j https://repo1.maven.org/maven2/org/json/json/20250517/json-20250517.jar
t=$(mktemp -d "$PWD/out/carry.XXXXXX");trap 'rm -rf "$t"' EXIT
java -jar tools/ecj-3.38.0.jar -nowarn -encoding UTF-8 -11 -proc:none -classpath $j -d "$t" android/Carry.java tests/carry/CarryTest.java
TMPDIR=$t java -Djava.io.tmpdir="$t" -cp "$t:$j" app.sahab.video.CarryTest
