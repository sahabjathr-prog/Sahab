#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p out
t=$(mktemp -d "$PWD/out/test.XXXXXX")
unzip -p release/Sahab.apk assets/runtime.zip > "$t/runtime.zip"
unzip -q "$t/runtime.zip" 'yt_dlp/*' 'yt_dlp_ejs/*' 'certifi/*' -d "$t"
cp android/engine.py tests/check.py "$t"
cp -r tests/parallel "$t"
ln -s "$(command -v ffmpeg)" "$t/libffmpeg.so"
ln -s "$(command -v ffprobe)" "$t/libffprobe.so"
cd "$t"
python3 check.py
