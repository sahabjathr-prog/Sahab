#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash tests/carry/run.sh
python3 tests/sites.py --self
python3 tools/users.py --self
python3 tests/chapters.py
mkdir -p out
t=$(mktemp -d "$PWD/out/test.XXXXXX")
python3 tools/fetch_engine.py "$t/engine"
unzip -q "$t/engine/assets/runtime.zip" 'yt_dlp/*' 'yt_dlp_ejs/*' 'certifi/*' -d "$t"
cp android/engine.py tests/check.py "$t"
cp -r tests/parallel "$t"
ln -s "$(command -v ffmpeg)" "$t/libffmpeg.so"
ln -s "$(command -v ffprobe)" "$t/libffprobe.so"
python3 -c "import sys;sys.path.insert(0,'tools');from fetch_engine import fetch;open('$t/curl.so','wb').write(fetch('curl_test').read('curl_cffi/_wrapper.abi3.so'))"
SAHAB_CURL="$t/curl.so" PYTHONPATH="$t" python3 tests/browser.py 2>/dev/null | tail -1
PYTHONPATH="$t" python3 tests/signed.py
PYTHONPATH="$t" python3 tests/look.py | tail -1
PYTHONPATH="$t" python3 tests/pieces.py | tail -1
cp android/browser.py "$t"
cd "$t"
python3 check.py
