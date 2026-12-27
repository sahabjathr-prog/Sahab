"""python3 tests/sites.py OUT : tries the sites people use, with the yt-dlp of the app and with the newest one.
Every site is tried with the open examples that yt-dlp's own authors keep for it; one that works is enough. Only the first
kilobytes are fetched. OUT/state.json is read (yesterday) and written (today); OUT/alarm.md is written when there is news.
A machine of GitHub is refused by some sites that let phones in: that is "shut", never "broken"."""
import concurrent.futures,json,os,re,subprocess,sys,tempfile
from pathlib import Path
SITES='Youtube TikTok Instagram Facebook Twitter Soundcloud Vimeo Dailymotion Reddit Pinterest TwitchClips BiliBili VK Rumble Streamable TedTalk ArchiveOrg Bandcamp KickClip BBC AlJazeera SnapchatSpotlight Odnoklassniki LinkedIn'.split()
SHUT=r'confirm you.{0,3}re not a bot|sign in|log ?in|cookies|429|403|forbidden|too many requests|blocked|captcha|account|geo|your country|your location|rate.?limit|unauthorized|401'
GONE=r'404|410|unavailable|not available|removed|deleted|does not exist|private|no longer|not found|empty media'
TRY='''
import sys,json
sys.path.insert(0,sys.argv[1])
import yt_dlp
try:
    sys.path.insert(0,'ANDROID');import browser
except Exception as e:print(e,file=sys.stderr)
from yt_dlp.extractor import extractors as X
name=sys.argv[2]
if name=='links':
    ie=getattr(X,sys.argv[3]+'IE',None);l=[]
    for t in (ie.get_testcases(include_onlymatching=False) if ie else ()):
        if t.get('skip') or t.get('playlist') or t.get('playlist_mincount') or t.get('expected_exception') or t.get('info_dict',{}).get('_type')=='playlist':continue
        l.append(t['url'])
    print(json.dumps(l[:8]))
else:
    with yt_dlp.YoutubeDL(dict(quiet=True,no_warnings=True,test=True,noplaylist=True,playlistend=1,socket_timeout=20,retries=1,extractor_retries=0,format='b/bv*+ba/ba',js_runtimes={'node':{}},outtmpl='x.%(ext)s')) as y:y.extract_info(name)
'''
TRY=TRY.replace('ANDROID',str(Path(__file__).resolve().parents[1]/'android'))
def call(lib,*a):
    with tempfile.TemporaryDirectory() as d:
        try:p=subprocess.run([sys.executable,'-c',TRY,lib,*a],cwd=d,capture_output=True,text=True,timeout=75)
        except subprocess.TimeoutExpired:return 1,'timed out'
        return p.returncode,(p.stdout if p.returncode==0 else (p.stderr.strip().splitlines() or ['?'])[-1])
def site(lib,name):
    """good, shut, broken or none (no example left), and what was said."""
    code,links=call(lib,'links',name)
    if code:return 'none',links
    said=[]
    for u in json.loads(links.strip().splitlines()[-1]):
        code,s=call(lib,u)
        if code==0:return 'good',''
        s=re.sub(r'\x1b\[[0-9;]*m','',s);said.append(s[:240])
    broken=[s for s in said if not re.search(SHUT,s,re.I) and not re.search(GONE,s,re.I)]
    return ('broken',broken[0]) if broken else ('shut',said[0]) if any(re.search(SHUT,s,re.I) for s in said) else ('none',said[0] if said else 'no example')
def news(old,mine,new,versions):
    """What is worth a letter: a site that worked and is broken for the second day, whether the newest engine cures it, a new engine."""
    out=[];state={}
    for n,(s,why) in mine.items():
        b=old.get('sites',{}).get(n,{});good=s=='good' or b.get('worked',False) and s!='good';days=b.get('days',0)+1 if s=='broken' else 0
        state[n]=dict(now=s,worked=good,days=days,why=why)
        if days==2 and good:out.append(f'- **{n}** لا يعمل منذ يومين. '+('المحرك الأحدث يصلحه.' if new.get(n,('',))[0]=='good' else 'المحرك الأحدث لا يصلحه أيضًا.')+f' `{why}`')
        elif s=='good' and b.get('days',0)>=2 and b.get('worked'):out.append(f'- **{n}** عاد يعمل.')
    a,b=versions
    if a!=b and old.get('told')!=b:out.append(f'- صدر محرك جديد: {b} (في سحاب الآن {a}).')
    return out,dict(sites=state,told=b if a!=b else old.get('told',''),mine=a,newest=b)
def main(out,mine,newest):
    mine,newest=os.path.abspath(mine),os.path.abspath(newest);out=Path(out);out.mkdir(parents=True,exist_ok=True);f=out/'state.json';old=json.loads(f.read_text()) if f.exists() else {}
    ver=lambda lib:re.search(r"__version__ = '([^']+)'",(Path(lib)/'yt_dlp/version.py').read_text())[1]
    with concurrent.futures.ThreadPoolExecutor(6) as x:
        a=dict(zip(SITES,x.map(lambda n:site(mine,n),SITES)));bad=[n for n in SITES if a[n][0]=='broken'];b=dict(zip(bad,x.map(lambda n:site(newest,n),bad)))
    for n in SITES:print(f'{a[n][0]:7}{b.get(n,("",))[0]:7}{n:14}{a[n][1][:150]}')
    if not any(x[0]=='good' for x in a.values()):sys.exit('Not one site worked: the look itself is broken, nothing is written')
    told,state=news(old,a,b,(ver(mine),ver(newest)));f.write_text(json.dumps(state,ensure_ascii=False,indent=1))
    (out/'alarm.md').write_text('\n'.join(told));print('\n'.join(told) or 'nothing new')
if __name__=='__main__':
    if sys.argv[1:]==['--self']:
        g,b=('good',''),('broken','x');n1,s1=news({},{'A':g,'B':b},{},('1','1'));assert not n1
        n2,s2=news(s1,{'A':b,'B':b},{},('1','2'));assert len(n2)==1 and '2' in n2[0],n2
        n3,s3=news(s2,{'A':b,'B':b},{'A':g},('1','2'));assert len(n3)==1 and 'يصلحه' in n3[0] and '**A**' in n3[0],n3
        n4,s4=news(s3,{'A':b,'B':('shut','')},{'A':g},('1','2'));assert not n4
        n5,_=news(s4,{'A':g,'B':g},{},('1','2'));assert n5==['- **A** عاد يعمل.'],n5
        print('Sites are told right')
    else:main(*sys.argv[1:])
