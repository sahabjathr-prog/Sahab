import hashlib,json,zipfile,io
from pathlib import Path
p=Path(__file__).resolve().parents[1]/'release'
d=json.loads((p/'sahab.json').read_text())
apk=p/'Sahab.apk'
assert hashlib.sha256(apk.read_bytes()).hexdigest()==d['sha256']
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 for binary in ('python','ffmpeg','ffprobe','qjs'):
  assert z.getinfo(f'lib/arm64-v8a/lib{binary}.so').file_size>0
 with zipfile.ZipFile(io.BytesIO(z.read('assets/runtime.zip'))) as r:
  assert r.testzip() is None
  assert 'yt_dlp/__init__.py' in r.namelist()
print('Verified Sahab',d['versionName'])
