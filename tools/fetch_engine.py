"""python3 tools/fetch_engine.py DIR [ABI]
Fetches the download engine from its original sources into DIR, ready to be added to the APK:
  ABI is arm64-v8a, or armeabi-v7a for phones whose Android is 32-bit.
  DIR/lib/ABI/lib{python,qjs,ffmpeg,ffprobe,write}.so
  DIR/assets/runtime.zip   Python, FFmpeg libraries, yt-dlp, certificates and android/engine.py
  DIR/assets/engine.version  number of yt-dlp + engine.py; phones take a renewed engine only if its number is higher
  DIR/assets/engine.id     fingerprint of runtime.zip: a new one makes phones unpack the engine again
Every file is pinned by version and SHA-256. Downloads are kept in out/cache.
To update yt-dlp change its three wheels below (link and SHA-256 are on pypi.org).
yt-dlp-ejs must be the version that yt-dlp asks for.
"""
import hashlib,io,os,re,stat,sys,urllib.request,zipfile
from pathlib import Path
MAVEN='https://repo1.maven.org/maven2/io/github/junkfood02/youtubedl-android/'
PYPI='https://files.pythonhosted.org/packages/'
SOURCES=dict(
 library=(MAVEN+'library/0.18.1/library-0.18.1.aar','579b5fb480892b1abc2b218c2089699d52759cc8d7ba256bf876453f0365faef'),
 ffmpeg=(MAVEN+'ffmpeg/0.18.1/ffmpeg-0.18.1.aar','0a87ffa6cf912b0fe76c1a99b9107f543ee2f247935fae2c71f0822eb7bc5f49'),
 yt_dlp=(PYPI+'c8/b0/648ddb4e9c0a03af66f85e363f8034def1ca281c48e73118238e00676299/yt_dlp-2026.12.12-py3-none-any.whl','76b13e5485f34841bf10807be1103bb9d8e0551c0aef9aedbfd0e8eb69d9d974'),
 yt_dlp_ejs=(PYPI+'96/5b/283da7401a1450e3da44781dc95c6877ffb66769094e4cccf2a3f5443a66/yt_dlp_ejs-0.9.0-py3-none-any.whl','26645e3c6ef8cf9fe1ecd99fbbc56c4e2571ee00d0e405bf042b8ceeed55659b'),
 # libcurl-impersonate: the wheel of curl_cffi carries it, built for Android. There is none for 32-bit phones; the other one is for tests/browser.py
 curl=(PYPI+'9e/c1/2caa57ae8944daa2e1992e93d590dd1fc27086101725bd898ac29909ea46/curl_cffi-0.17.1-cp313-cp313-android_24_arm64_v8a.whl','60d0030e9962553b95850c2b0b4ced93de03b5d20dfb74be593256796bea8174'),
 curl_test=(PYPI+'cc/08/e381c2b9883fa1416ef440a44b39f38363b7d2888311f95591394b2c61b5/curl_cffi-0.17.1-cp310-abi3-manylinux2014_x86_64.manylinux_2_17_x86_64.whl','1772943383feef3e9d3234c0f7955a7a03de8ccf4b9d765a61d03fa3918bd232'),
 certifi=(PYPI+'6d/39/5eec3296860b94ac20bb8ed807725b88f6adfab3f343df592afd975f5f86/certifi-2026.11.20-py3-none-any.whl','7422df25243767b9877031a2248cb14d09ddac9beee846f4cef3d5c9191d488f'))
# Writes words from sound: made from voice/ by the workflow "voice"
WRITE={'arm64-v8a':'8417a492e308e95b2b472e8b99c3ade7b0965784703429de82971d4efa4dda33','armeabi-v7a':'9416e213f39fc0880c8e7ea8c613ca705823017453e6655f6e23e92093801cc5'}
VOICE='https://github.com/sahabjathr-prog/Sahab/releases/download/voice/write-'
# Raise REVISION when android/engine.py changes and yt-dlp does not; back to 0 with a new yt-dlp.
REVISION=21
PROTOCOL=4
ROOT=Path(__file__).resolve().parents[1]
CACHE=ROOT/'out'/'cache'
ABIS=('arm64-v8a','armeabi-v7a')

def fetch(name):
 return zipfile.ZipFile(io.BytesIO(get(*SOURCES[name])))
def get(url,sha):
 path=CACHE/url.rsplit('/',1)[1]
 if path.exists():
  data=path.read_bytes()
  if hashlib.sha256(data).hexdigest()==sha:return data
 print('Fetching',path.name,file=sys.stderr)
 with urllib.request.urlopen(url,timeout=120) as r:data=r.read()
 if hashlib.sha256(data).hexdigest()!=sha:sys.exit(f'SHA-256 mismatch: {url}')
 CACHE.mkdir(parents=True,exist_ok=True)
 part=path.with_name(path.name+'.part');part.write_bytes(data);os.replace(part,path)
 return data

def version():
 y,m,d=re.search(r'yt_dlp-(\d+)\.(\d+)\.(\d+)-',SOURCES['yt_dlp'][0]).groups()
 return int(f'{y}{int(m):02}{int(d):02}{REVISION:02}')
def python_files():
 files={n:(ROOT/'android'/n).read_bytes() for n in ('engine.py','browser.py')}
 for name in ('yt_dlp','yt_dlp_ejs','certifi'):
  z=fetch(name)
  for i in z.infolist():
   if not i.is_dir() and (i.filename.startswith(name+'/') or '/licenses/' in i.filename):files[i.filename]=z.read(i)
 return files
def browser_files():
 """Only the library is used, by android/browser.py. It asks for Python 3.13 by name but needs nothing that 3.12 lacks."""
 z=fetch('curl');lib=z.read('curl_cffi/_wrapper.abi3.so');a,b=b'\0libpython3.13.so\0',b'\0libpython3.12.so\0'
 if lib.count(a)!=1:sys.exit('curl.so is not the one that is known')
 files={'browser/curl.so':lib.replace(a,b)};files.update({n:z.read(n) for n in z.namelist() if n.startswith('curl_cffi.libs/') and not n.endswith('/')});return files
def pack(path,files):
 with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as out:
  for name in sorted(files):
   info=zipfile.ZipInfo(name);info.compress_type=zipfile.ZIP_DEFLATED;info.external_attr=0o644<<16
   out.writestr(info,files[name],compresslevel=9)

def main(target,abi=ABIS[0]):
 JNI=f'jni/{abi}/'
 library,ffmpeg=fetch('library'),fetch('ffmpeg')
 libs=target/'lib'/abi;libs.mkdir(parents=True,exist_ok=True)
 for z,names in ((library,('python','qjs')),(ffmpeg,('ffmpeg','ffprobe'))):
  for n in names:(libs/f'lib{n}.so').write_bytes(z.read(f'{JNI}lib{n}.so'))
 (libs/'libwrite.so').write_bytes(get(VOICE+abi,WRITE[abi]))
 files,links={},{}
 for z,name in ((library,'python'),(ffmpeg,'ffmpeg')):
  inner=zipfile.ZipFile(io.BytesIO(z.read(f'{JNI}lib{name}.zip.so')))
  for i in inner.infolist():
   if i.is_dir() or i.filename.endswith('.a'):continue
   path=f'{name}/{i.filename}';data=inner.read(i)
   if stat.S_ISLNK(i.external_attr>>16):links[path]=data.decode()
   else:files[path]=data
 files.update(python_files())
 if abi=='arm64-v8a':files.update(browser_files())
 # Android cannot store links inside an APK: Main.java creates them from this list.
 files['links']=''.join(f'{p}\t{t}\n' for p,t in sorted(links.items())).encode()
 assets=target/'assets';assets.mkdir(parents=True,exist_ok=True)
 h=hashlib.sha256()
 for path in sorted(files):h.update(f'{path}\0{len(files[path])}\0'.encode());h.update(files[path])
 pack(assets/'runtime.zip',files)
 (assets/'engine.version').write_text(str(version()))
 (assets/'engine.id').write_text(h.hexdigest()[:16])
 print('Engine',abi,h.hexdigest()[:16],len(files),'files',len(links),'links',file=sys.stderr)

if __name__=='__main__':
 if len(sys.argv) not in (2,3) or sys.argv[2:] and sys.argv[2] not in ABIS:sys.exit(__doc__)
 main(Path(sys.argv[1]).resolve(),*sys.argv[2:])
