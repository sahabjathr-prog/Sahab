"""python release.py Sahab-40.apk https://github.com/OWNER/REPO/releases/download/v4.0/Sahab-40.apk "ملاحظات الإصدار" > sahab.json
Requires Android build-tools aapt and apksigner on PATH. Upload sahab.json and the APK to the same public GitHub release.
"""
import hashlib,json,re,subprocess,sys,pathlib
apk,url,notes=sys.argv[1:]
if not url.startswith('https://'):sys.exit('HTTPS required')
sig=subprocess.check_output(['apksigner','verify','--print-certs',apk],text=True)
if 'certificate SHA-256 digest: 93fa2337f764f37b52dcf5da77efb3f36f7652a9e17fb7be474b774d78e7e443' not in sig:sys.exit('Unexpected signer')
info=subprocess.check_output(['aapt','dump','badging',apk],text=True)
code,name=re.search(r"package: name='app\.sahab\.video' versionCode='(\d+)' versionName='([\d.]+)'",info).groups()
print(json.dumps(dict(versionCode=int(code),versionName=name,url=url,notes=notes,sha256=hashlib.sha256(pathlib.Path(apk).read_bytes()).hexdigest()),ensure_ascii=False,indent=2))
