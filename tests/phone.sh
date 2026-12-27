#!/usr/bin/env bash
# tests/phone.sh APK LINK... : installs Sahab in the running emulator, shares the links with it and tells what became of each.
# Needs an image that allows `adb root` and runs ARM (google_apis, Android 11). The first link is a film of our own that is
# given only to a browser (tests/browser.py).
set -eu
apk=$1;shift;p=app.sahab.video;d=/data/data/$p
adb root >/dev/null;adb wait-for-device
adb uninstall $p >/dev/null 2>&1 || true;adb install "$apk"
adb shell am start -W -n $p/.Main >/dev/null;sleep 6;adb exec-out screencap -p > "${apk%.apk}-start.png";adb shell am force-stop $p
u=$(adb shell stat -c %U $d)
printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map><int name="now" value="1"/><boolean name="asked" value="true"/></map>\n' > local.xml
adb push local.xml $d/shared_prefs/local.xml >/dev/null;adb shell "chown $u:$u $d/shared_prefs/local.xml;chmod 660 $d/shared_prefs/local.xml;restorecon $d/shared_prefs/local.xml"
share(){ adb shell am start -a android.intent.action.SEND -t text/plain -n $p/.Share --es android.intent.extra.TEXT "'$1'" >/dev/null; }
# The engine unpacks itself with the first link. The translator of ARM is a program of this machine and trips over libraries
# of ours that are named like Android's own: those are put aside, here only. A real phone has no translator.
share "$1";for i in $(seq 1 30);do sleep 3;adb pull $d/shared_prefs/local.xml now.xml >/dev/null 2>&1;grep -q 'state&quot;:&quot;fail\|state":"fail\|quot;size' now.xml && break;done
r=$(adb shell "ls -d $d/files/runtime*"|tail -1);b=$(adb shell pm path $p|sed 's/package://;s/base.apk//')lib;b=$b/$(adb shell ls $b)
for i in $(seq 1 25);do
 o=$(adb shell "cd $d/files;export LD_LIBRARY_PATH=$r/python/usr/lib:$r/ffmpeg/usr/lib:$b PYTHONHOME=$r/python/usr;$b/libpython.so -c 'import sys,ssl,ctypes;print(sys.version,ssl.OPENSSL_VERSION)' 2>&1;$b/libffmpeg.so -version 2>&1|head -2" || true)
 l=$(echo "$o"|sed -n 's/.*"\([^"]*runtime[^"]*[.]so[^"]*\)" is for EM.*/\1/p'|head -1);[ -n "$l" ] || break
 echo "aside: ${l##*/}";adb shell mv "$l" "$l.aside"
done
echo "ENGINE $o"
adb shell "cd $d/files;export LD_LIBRARY_PATH=$r/python/usr/lib:$r/ffmpeg/usr/lib:$b PYTHONHOME=$r/python/usr PYTHONPATH=$r;$b/libpython.so -c 'import browser;print(\"BROWSER\",len(browser.BrowserRH.supported_targets),browser.PATH)' 2>&1|tail -1" || true
adb shell am force-stop $p;adb push local.xml $d/shared_prefs/local.xml >/dev/null;adb shell "chown $u:$u $d/shared_prefs/local.xml;chmod 660 $d/shared_prefs/local.xml;restorecon $d/shared_prefs/local.xml"
adb logcat -c
share "$*"
for i in $(seq 1 45);do
 sleep 10;adb pull $d/shared_prefs/local.xml now.xml >/dev/null
 python3 - "$#" <<'P' && break || true
import json,sys,xml.etree.ElementTree as E
m={x.get('name'):x.text for x in E.parse('now.xml').getroot()};q=json.loads(m.get('queue') or '[]');a=json.loads(m.get('archive') or '[]')
sys.exit(0 if len([j for j in q if j['state']=='FAIL'])+len(a)>=int(sys.argv[1]) else 1)
P
done
adb exec-out screencap -p > "${apk%.apk}-end.png"
python3 - <<'P'
import json,xml.etree.ElementTree as E
m={x.get('name'):x.text for x in E.parse('now.xml').getroot()};t=json.loads(m.get('tally') or '{}')
for o in json.loads(m.get('archive') or '[]'):print('SAVED ',o['url'],o['size'],o['name'][:50])
for o in json.loads(m.get('queue') or '[]'):print(o['state'],o['url'],o['kind'],o['title'][:40])
for k,v in t.items():print('  ',k,v)
P
adb shell "ls -d $d/files/*; ls $d/files/*/browser 2>/dev/null" | tr '\n' ' ';echo
adb logcat -d | grep -E "linker|sahab|FATAL|DEBUG" | grep "linker\|FATAL\|DEBUG  \|translation" | tail -15 | cut -c1-250
grep -q 10.0.2.2 <(python3 -c "
import json,xml.etree.ElementTree as E
m={x.get('name'):x.text for x in E.parse('now.xml').getroot()};print([o['url'] for o in json.loads(m.get('archive') or '[]')])")
