#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
bash tests/carry/run.sh
python3 tests/sites.py --self
mkdir -p out
t=$(mktemp -d "$PWD/out/test.XXXXXX")
python3 tools/fetch_engine.py "$t/engine"
unzip -q "$t/engine/assets/runtime.zip" 'yt_dlp/*' 'yt_dlp_ejs/*' 'certifi/*' -d "$t"
cp android/engine.py tests/check.py "$t"
cp -r tests/parallel "$t"
ln -s "$(command -v ffmpeg)" "$t/libffmpeg.so"
ln -s "$(command -v ffprobe)" "$t/libffprobe.so"
cd "$t"
python3 check.py
