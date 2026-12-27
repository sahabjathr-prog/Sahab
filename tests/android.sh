#!/bin/bash
# The engine on Android's own system, without a phone: root, qemu-user-static, debugfs, ffmpeg.
#   tests/android.sh SYSTEM.img ABI WORK     (arm64-v8a, or armeabi-v7a)
# SYSTEM.img out of dl.google.com/android/repository/sys-img/android/: arm64-v8a-30_r02.zip, arm64-v8a-29_r08.zip, and for 32-bit
# armeabi-v7a-24_r07.zip (Android 7: none newer has 32-bit ARM). SAHAB_CURL and PYTHONPATH as for tests/browser.py.
# Saves a film from a server that lets browsers only (64-bit) and one from a plain server, and cuts it.
set -euo pipefail
I=$1 A=$2 W=$3;here=$(cd "$(dirname "$0")/.." && pwd);H=/data/local/tmp/sahab;R=$W/root;rm -rf "$R";mkdir -p $W/{fs,sys} $R/{dev,proc,apex,tmp,system,data/local/tmp}
python3 -I - "$I" $W/system.ext4 <<'P'
import struct,sys
f=open(sys.argv[1],'rb');at=lambda o,n:(f.seek(o),f.read(n))[1]
def save(runs):
    with open(sys.argv[2],'wb') as o:
        for a,n in runs:
            f.seek(a)
            while n:b=f.read(min(n,1<<24));o.write(b);n-=len(b)
if at(1080,2)==b'\x53\xef':save([(0,f.seek(0,2))]);sys.exit()
B=4096*512;h=at(B+12288,256);assert struct.unpack('<I',h[:4])[0]==0x414C5030,'no system in it' # «super»: more systems in one
T=B+12288+struct.unpack('<I',h[8:12])[0]
def tab(o):a,n,z=struct.unpack('<III',h[o:o+12]);return [at(T+a+i*z,z) for i in range(n)]
E=[struct.unpack('<QIQ',e[:20]) for e in tab(92)]
for p in tab(80):
    if p[:36].rstrip(b'\0')==b'system':a,n=struct.unpack('<II',p[40:48]);save([(B+E[i][2]*512,E[i][0]*512) for i in range(a,a+n)])
P
in=$(debugfs -R "stat /system/bin" $W/system.ext4 2>/dev/null|grep -q Inode && echo /system || true)
for d in bin lib lib64 etc usr apex;do debugfs -R "rdump $in/$d $R/system" $W/system.ext4 >/dev/null 2>&1;done
for a in $R/system/apex/*;do [ -e "$a" ] || continue;n=$(basename $a .apex);n=${n%.debug};n=${n%.release}
 if [ -d $a ];then mv $a $R/apex/$n;else t=$(mktemp -d);unzip -qo $a apex_payload.img -d $t;mkdir -p $R/apex/$n;debugfs -R "rdump / $R/apex/$n" $t/apex_payload.img >/dev/null 2>&1;rm -r $t;fi;done
q=aarch64;[ $A = arm64-v8a ] || q=arm;cp $(command -v qemu-$q-static) $R/qemu;ln -s /system/etc $R/etc;ln -s /system/bin $R/bin
for n in null zero urandom random;do cp -a /dev/$n $R/dev/;done;chmod -R u+rwX $R/system $R/apex
t=$(mktemp -d);python3 $here/tools/fetch_engine.py $t $A;mkdir -p $R$H/{rt,bin,wall,film};unzip -qo $t/assets/runtime.zip -d $R$H/rt
while IFS=$'\t' read -r p to;do mkdir -p $R$H/rt/$(dirname $p);ln -sfn "$to" "$R$H/rt/$p";done <$R$H/rt/links;cp $t/lib/$A/* $R$H/bin/;chmod -R 755 $R$H;rm -r $t
mount -t proc proc $R/proc;ch=$(command -v chroot)
run(){ timeout 100 env -i TMPDIR=/data/local/tmp HOME=/data/local/tmp PYTHONUTF8=1 PYTHONHOME=$H/rt/python/usr PATH=$H/bin:/system/bin ANDROID_ROOT=/system ANDROID_DATA=/data $ch $R /qemu -E LD_LIBRARY_PATH=$H/rt/python/usr/lib:$H/rt/ffmpeg/usr/lib:$H/bin "$@"; }
ffmpeg -loglevel error -y -f lavfi -i testsrc=d=5:s=640x360 -f lavfi -i sine=d=5 -shortest $W/film.mp4
python3 $here/tests/browser.py $W/film.mp4 8099 >/dev/null 2>&1 & s=$!;trap "kill $s;umount $R/proc" EXIT;sleep 2
l=film;[ $A != arm64-v8a ] || l="film wall"
for k in $l;do run $H/bin/libpython.so -c "import os,sys,runpy;os.chdir('$H/$k');sys.path.insert(0,'$H/rt');sys.argv=['engine.py','{\"bin\":\"$H/bin\",\"url\":\"http://127.0.0.1:8099/$k.mp4\",\"quality\":\"best\",\"parts\":4}'];runpy.run_path('$H/rt/engine.py',run_name='__main__')" >$W/$k.txt 2>&1 || true;grep "^LOG\|^FAIL\|^RESULT" $W/$k.txt || tail -5 $W/$k.txt;cmp $R$H/$k/clip.mp4 $W/film.mp4;done
run $H/bin/libffmpeg.so -loglevel error -y -i $H/film/clip.mp4 -ss 1 -t 2 -c:v libx264 -c:a aac $H/cut.mp4
[ "$(ffprobe -v error -show_entries format=duration -of csv=p=0 $R$H/cut.mp4|cut -c1-3)" = 2.0 ];echo "The engine works on this Android ($A)"
