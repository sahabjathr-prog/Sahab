"""What a site gave the person who signed in goes to that site and to no other, and is not left on the phone's disk."""
import http.server,json,os,subprocess,sys,tempfile,threading
here=os.path.dirname(os.path.abspath(__file__));engine=sys.argv[1] if len(sys.argv)>1 else os.path.join(here,'..','android','engine.py');seen=[]
code='''
import sys,json,runpy
sys.argv=['engine.py',json.dumps(dict(bin='/x',quality='best',url=sys.argv[2]))]
import yt_dlp
real=yt_dlp.YoutubeDL
class Y(real):
    def extract_info(self,u,*a,**k):
        for h in ('https://site.test/v','https://www.site.test/v','http://site.test/v','https://site.test.evil.com/','https://other.test/'):print('GO',h,self.cookiejar.get_cookie_header(h))
        raise KeyboardInterrupt
yt_dlp.YoutubeDL=Y
runpy.run_path(sys.argv0 if hasattr(sys,'argv0') else ENGINE,run_name='__main__')
'''.replace('sys.argv0 if hasattr(sys,\'argv0\') else ENGINE',repr(engine))
d=tempfile.mkdtemp();json.dump([dict(site='site.test',cookies={'s':'key','t':'"a=b"'})],open(d+'/signed.json','w'))
o=subprocess.run([sys.executable,'-c',code,'x','https://site.test/v'],cwd=d,capture_output=True,text=True);l=dict(x.split(' ',2)[1:] for x in o.stdout.splitlines() if x.startswith('GO'))
assert l,o
good='s=key; t="a=b"'
for h,c in l.items():assert (good in c)==(h in ('https://site.test/v','https://www.site.test/v')),(h,c)
assert not os.listdir(d),os.listdir(d);print('Signed in, to its own site only')
