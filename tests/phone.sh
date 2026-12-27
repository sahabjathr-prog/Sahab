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
adb logcat -c
adb shell am start -a android.intent.action.SEND -t text/plain -n $p/.Share --es android.intent.extra.TEXT "'$*'" >/dev/null
for i in $(seq 1 60);do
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
print(json.dumps(t,ensure_ascii=False,indent=1))
P
adb shell "ls -d $d/files/*; ls $d/files/*/browser 2>/dev/null" | tr '\n' ' ';echo
adb logcat -d | grep -E "linker|sahab|FATAL|DEBUG" | grep -vi "ActivityTaskManager\|PackageManager" | tail -30
grep -q 10.0.2.2 <(python3 -c "
import json,xml.etree.ElementTree as E
m={x.get('name'):x.text for x in E.parse('now.xml').getroot()};print([o['url'] for o in json.loads(m.get('archive') or '[]')])")
