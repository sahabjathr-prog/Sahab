"""python release.py out/Sahab.apk out/Sahab-32.apk https://github.com/OWNER/REPO/releases/download/v5.5 "ملاحظات الإصدار" > sahab.json
Requires Android build-tools aapt and apksigner on PATH. Upload sahab.json and both APKs to the same public GitHub release.
url and sha256 are the usual file (phones before 5.6 read only these); url32 and sha256_32 the one for phones whose Android is 32-bit.
"""
import hashlib,json,re,subprocess,sys,pathlib
apk,small,place,notes=sys.argv[1:]
if not place.startswith('https://'):sys.exit('HTTPS required')
def read(p,abi):
 sig=subprocess.check_output(['apksigner','verify','--print-certs',p],text=True)
 if 'certificate SHA-256 digest: 93fa2337f764f37b52dcf5da77efb3f36f7652a9e17fb7be474b774d78e7e443' not in sig:sys.exit('Unexpected signer')
 info=subprocess.check_output(['aapt','dump','badging',p],text=True)
 if f"native-code: '{abi}'" not in info:sys.exit(f'{p} is not {abi}')
 return re.search(r"package: name='app\.sahab\.video' versionCode='(\d+)' versionName='([\d.]+)'",info).groups(),hashlib.sha256(pathlib.Path(p).read_bytes()).hexdigest()
(who,sha),(who2,sha2)=read(apk,'arm64-v8a'),read(small,'armeabi-v7a')
if who!=who2:sys.exit('The two files are not of the same version')
print(json.dumps(dict(versionCode=int(who[0]),versionName=who[1],url=f'{place}/{pathlib.Path(apk).name}',notes=notes,sha256=sha,url32=f'{place}/{pathlib.Path(small).name}',sha256_32=sha2),ensure_ascii=False,indent=2))
