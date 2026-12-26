"""python3 tools/check.py out/Sahab.apk [sahab.json]
Checks that the APK carries the whole engine; with sahab.json also that its SHA-256 matches."""
import hashlib,io,json,posixpath,sys,zipfile
from pathlib import Path
apk=Path(sys.argv[1])
if len(sys.argv)>2:assert hashlib.sha256(apk.read_bytes()).hexdigest()==json.loads(Path(sys.argv[2]).read_text())['sha256'],'SHA-256 differs from sahab.json'
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 assert z.getinfo('classes.dex').file_size>0
 for binary in ('python','ffmpeg','ffprobe','qjs'):
  assert z.read(f'lib/arm64-v8a/lib{binary}.so')[:5]==b'\x7fELF\x02',binary
 assert len(z.read('assets/engine.id'))==16 and int(z.read('assets/engine.version'))>2026000000
 with zipfile.ZipFile(io.BytesIO(z.read('assets/runtime.zip'))) as r:
  assert r.testzip() is None
  names=set(r.namelist())
  for f in ('engine.py','links','yt_dlp/__init__.py','yt_dlp_ejs/__init__.py','certifi/cacert.pem','python/usr/lib/libpython3.12.so.1.0'):assert f in names,f
  links=dict(l.split('\t') for l in r.read('links').decode().splitlines())
  for link,to in links.items():
   assert link not in names,link
   dest=posixpath.normpath(posixpath.join(posixpath.dirname(link),to))
   assert dest in names or dest in links or any(n.startswith(dest+'/') for n in names),f'{link} -> {to}'
print('Verified',apk.name,len(names),'engine files',len(links),'links')
