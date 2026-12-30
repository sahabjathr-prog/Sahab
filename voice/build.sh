#!/usr/bin/env bash
# What writes the words from the sound, made from its source: out/voice/pack/{write-arm64-v8a,write-armeabi-v7a,voice-ar-1.zip,SHA256}.
# Needs rustup and NDK=the folder of Android's NDK r27c. Run by the workflow "voice"; its results are pinned in tools/fetch_engine.py and android/Voice.java.
set -euo pipefail
cd "$(dirname "$0")/.."
COMMIT=c2e03f26442ab2e4b9e14c3919a85eede2f86d84
T=$PWD/out/voice; rm -rf "$T"; mkdir -p "$T/tinyasr" "$T/pack"
( cd "$T/tinyasr"; git init -q; git remote add origin https://github.com/dkaraush/tinyasr
  git sparse-checkout set --no-cone '/*' '!/models/*' '/models/ar.tzf.gz' '/models/silero_vad.onnx.gz'
  git fetch -q --depth 1 --filter=blob:none origin $COMMIT; git checkout -q FETCH_HEAD; test "$(git rev-parse HEAD)" = $COMMIT )
printf '%s  %s\n' 5fe1ead077de58c3ad899b9ca8f25bf64797872ca8f8a380d41a8ed927e8cbb4 "$T/tinyasr/models/ar.tzf.gz" 4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13 "$T/tinyasr/models/silero_vad.onnx.gz" | sha256sum -c -
rustup target add aarch64-linux-android armv7-linux-androideabi
BIN=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
make(){ # target, linker, name, flags
 RUSTFLAGS="$4 --remap-path-prefix=$PWD=/sahab" cargo build -q --release --manifest-path voice/Cargo.toml --target $1 --target-dir "$T/$3" --config "target.$1.linker='$BIN/$2'"
 cp "$T/$3/$1/release/write" "$T/pack/write-$3"
}
make aarch64-linux-android aarch64-linux-android29-clang arm64-v8a "-C link-arg=-Wl,-z,max-page-size=16384"
make armv7-linux-androideabi armv7a-linux-androideabi29-clang armeabi-v7a "-C target-feature=+neon"
python3 - "$T" <<'P'
import sys,zipfile
from pathlib import Path
t=Path(sys.argv[1])
with zipfile.ZipFile(t/'pack/voice-ar-1.zip','w') as z:
 for n,f in (('ar.tzf.gz','models/ar.tzf.gz'),('silero_vad.onnx.gz','models/silero_vad.onnx.gz'),('LICENSE','LICENSE')):z.writestr(zipfile.ZipInfo(n),(t/'tinyasr'/f).read_bytes())
P
cd "$T/pack"; sha256sum write-* voice-ar-1.zip | tee SHA256; ls -l
