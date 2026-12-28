"""python3 tests/looks.py LIB [NAME…] : on the real sites, the look of the shared link's window and the download that goes on from it.
LIB: a folder with yt_dlp and the app's engine.py, browser.py. For each site: how long the look took and what it said, then the download."""
import concurrent.futures,json,os,re,shutil,subprocess,sys,tempfile,time
from pathlib import Path
sys.path.insert(0,str(Path(__file__).parent));import sites
lib=os.path.abspath(sys.argv[1]);bin=tempfile.mkdtemp()
for n in ('ffmpeg','ffprobe'):os.symlink(shutil.which(n),f'{bin}/lib{n}.so')
if shutil.which('qjs'):os.symlink(shutil.which('qjs'),bin+'/libqjs.so')
def run(d,u,q):
    a=time.time()
    try:o=subprocess.run([sys.executable,lib+'/engine.py',json.dumps(dict(bin=bin,url=u,quality=q,parts=4))],cwd=d,capture_output=True,text=True,timeout=100,env={**os.environ,'PYTHONPATH':lib}).stdout.splitlines()
    except subprocess.TimeoutExpired:o=['late']
    return round(time.time()-a,1),o
def site(n):
    code,l=sites.call(lib,'links',n);out=[]
    for u in (json.loads(l.strip().splitlines()[-1]) if not code else [])[:4]:
        with tempfile.TemporaryDirectory() as d:
            t,o=run(d,u,'look');said=(o or ['nothing'])[-1]
            if not said.startswith('LOOK'):out=out or [f'{n:18}{t:5}s {said[:150]}'];continue
            s=json.loads(said[5:]);size=os.path.getsize(d+'/look.json') if os.path.exists(d+'/look.json') else 0
            t2,o2=run(d,u,'480');end=(o2 or ['nothing'])[-1];again=any('LOG' in x and 'window' in x for x in o2);retry=sum('ERROR' in x for x in o2)
            return [f"{n:18}{t:5}s {s['type']:6}{s.get('high') or '':5} no={s.get('no')} kept={size>>10}K | {t2:5}s {'went on' if again else 'read again'}{' after an error' if again and retry else ''}: {end[:110]}"]
    return out or [f'{n:18} no example']
with concurrent.futures.ThreadPoolExecutor(5) as x:
    for l in x.map(site,sys.argv[2:] or sites.SITES):print(*l,sep='\n',flush=True)
