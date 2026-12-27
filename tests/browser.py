"""python3 tests/browser.py : the way of a browser, against servers of our own. Needs SAHAB_CURL (the library for this machine)
and yt-dlp on the path."""
import gzip,http.server,json,os,sys,threading,time
sys.path[:0]=[os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','android'))]
import browser
from yt_dlp import YoutubeDL
from yt_dlp.networking import Request
from yt_dlp.networking.exceptions import HTTPError,IncompleteRead,TransportError
from yt_dlp.networking.impersonate import ImpersonateTarget
FILM=open(sys.argv[1],'rb').read() if sys.argv[1:] else os.urandom(300000)
BIG=os.urandom(1<<20)*8;SEEN=[]
class H(http.server.BaseHTTPRequestHandler):
    protocol_version='HTTP/1.1'
    def log_message(self,*a):pass
    def give(self,code,body=b'',**h):
        self.send_response(code)
        for k,v in h.items():self.send_header(k.replace('_','-'),v)
        if 'Content_Length' not in h:self.send_header('Content-Length',str(len(body)))
        self.end_headers()
        if self.command!='HEAD':self.wfile.write(body)
    def do_GET(self):
        n=int(self.headers.get('Content-Length') or 0);data=self.rfile.read(n);p=self.path.split('?')[0];SEEN.append((self.command,self.path,dict(self.headers),data))
        if p=='/echo':self.give(200,json.dumps([self.command,dict(self.headers),data.decode()]).encode(),Content_Type='application/json')
        elif p=='/zip':self.give(200,gzip.compress('سحاب'.encode()*500),Content_Encoding='gzip')
        elif p=='/set':self.give(302,Location='/echo?ي=1'.encode().decode('iso-8859-1'),Set_Cookie='k=v; Path=/')
        elif p=='/loop':self.give(302,Location='/loop')
        elif p=='/big':
            r=self.headers.get('Range');a=int(r[6:].split('-')[0]) if r else 0;self.give(206 if r else 200,BIG[a:],**({'Content_Range':f'bytes {a}-{len(BIG)-1}/{len(BIG)}'} if r else {}))
        elif p=='/short':self.give(200,b'x'*1000,Content_Length='5000');self.close_connection=True
        elif p=='/film.mp4':self.give(200,FILM,Content_Type='video/mp4')
        elif p=='/wall.mp4':
            if 'Chrome/' in self.headers['User-Agent'] and 'sec-ch-ua' in self.headers:self.give(200,FILM,Content_Type='video/mp4')
            else:self.give(403,b'no')
        elif p=='/hang':self.wfile.write(b'HTTP/1.1 200 OK\r\n\r\nall of it');self.close_connection=True
        elif p=='/drip.mp4':
            if 'sec-ch-ua' not in self.headers:return self.give(403,b'no')
            self.send_response(200);self.send_header('Content-Type','video/mp4');self.send_header('Content-Length',str(1<<33));self.end_headers()
            try:
                while self.command!='HEAD':self.wfile.write(BIG[:1<<18]);time.sleep(.002)
            except OSError:pass
            self.close_connection=True
        elif p=='/slow':time.sleep(3);self.give(200,b'late')
        else:self.give(404,b'nothing here')
    do_POST=do_HEAD=do_PUT=do_GET
serve=sys.argv[2:]
s=http.server.ThreadingHTTPServer(('127.0.0.1',int(serve[0]) if serve else 0),H)
if serve:s.serve_forever() # for tests/phone.sh
threading.Thread(target=s.serve_forever,daemon=True).start();at=f'http://127.0.0.1:{s.server_port}'
with YoutubeDL(dict(quiet=True,proxy='',socket_timeout=2,http_headers={'Referer':'https://x.example/'})) as y:
    t=ImpersonateTarget('chrome');ask=lambda u,**k:y.urlopen(Request(at+u,extensions={'impersonate':t},**k))
    assert [r for r in y._request_director.handlers if r=='Browser'],'not registered'
    assert {x.client for x,_ in y._get_available_impersonate_targets()}>={'chrome','firefox','safari'}
    r=ask('/echo');m,h,_=json.loads(r.read());print(r.status,h);assert m=='GET' and 'Chrome/' in h['User-Agent'] and h['Referer']=='https://x.example/' and 'sec-ch-ua' in {k.lower() for k in h}
    assert 'Firefox/' in json.loads(y.urlopen(Request(at+'/echo',extensions={'impersonate':ImpersonateTarget('firefox')})).read())[1]['User-Agent']
    assert ask('/zip').read().decode()=='سحاب'*500
    r=ask('/set');m,h,_=json.loads(r.read());assert h['Cookie']=='k=v' and r.url.startswith(at+'/echo'),r.url;assert y.cookiejar.get_cookie_header(at+'/')=='k=v'
    m,h,d=json.loads(ask('/echo',data=b'a=1&b=%00').read());assert (m,d)==('POST','a=1&b=%00'),(m,d)
    assert json.loads(ask('/echo',data=b'{}',method='PUT').read())[0]=='PUT'
    r=ask('/big',method='HEAD');assert r.get_header('content-length')==str(len(BIG)) and r.read()==b''
    r=ask('/big');b=b''
    while x:=r.read(70000):b+=x
    assert b==BIG;r=ask('/big',headers={'Range':'bytes=8000000-'});assert r.status==206 and r.read()==BIG[8000000:]
    r=ask('/big');r.read(10);r.close()                  # left in the middle
    two=ask('/big'),ask('/echo');assert json.loads(two[1].read()) and two[0].read()==BIG   # two at once
    for u,e in (('/no',HTTPError),('/loop',HTTPError),('/slow',TransportError)):
        try:ask(u);raise SystemExit(u+' did not fail')
        except e as x:print(u,repr(x));assert u!='/no' or x.status==404 and x.response.read()==b'nothing here'
    assert ask('/hang').read()==b'all of it'
    try:ask('/short').read();raise SystemExit('short')
    except IncompleteRead as x:print('/short',x)
    try:y.urlopen(Request('http://127.0.0.1:1/',extensions={'impersonate':t}));raise SystemExit('closed')
    except TransportError as x:print('closed',x)
    l=[threading.Thread(target=lambda:SEEN.append(ask('/big').read()==BIG)) for _ in range(6)];[x.start() for x in l];[x.join() for x in l];assert SEEN.count(True)==6
    n=len(SEEN);y.urlopen(at+'/echo').read();assert 'sec-ch-ua' not in str(SEEN[n][2]).lower(),'asked for without need'
    # a whole file by the downloader itself
    os.chdir(__import__('tempfile').mkdtemp())
with YoutubeDL(dict(quiet=True,proxy='',impersonate=t,outtmpl='f.%(ext)s')) as y:
    y.process_ie_result(dict(id='1',title='t',url=at+'/big',ext='mp4',extractor='x',webpage_url=at));assert open('f.mp4','rb').read()==BIG;assert 'Chrome/' in SEEN[-1][2]['User-Agent']
# the engine: a site that refuses anything but a browser gives the film the second time; without the library it is told honestly
import subprocess
for lib,want in ((browser.PATH,'RESULT'),('/none','FAIL')):
    d=__import__('tempfile').mkdtemp();e=dict(os.environ,SAHAB_CURL=lib);o=subprocess.run([sys.executable,os.path.join(sys.path[0],'engine.py'),json.dumps(dict(bin='/x',url=at+'/wall.mp4',quality='best',parts=1))],cwd=d,env=e,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True).stdout.splitlines()
    print("wall",[l[:200] for l in o if not l.startswith("PROG")],os.listdir(d));assert o[-1].startswith(want) and (want=='FAIL' or open(d+'/clip.mp4','rb').read()==FILM)
# «cancel» comes at any moment and always ends the work
import signal,concurrent.futures as cf
def cancel(ms):
    d=__import__('tempfile').mkdtemp();p=subprocess.Popen([sys.executable,os.path.join(sys.path[0],'engine.py'),json.dumps(dict(bin='/x',url=at+'/drip.mp4',quality='best',parts=1))],cwd=d,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
    for l in p.stdout:
        if l.startswith('PROGRESS'):break
    time.sleep(ms/1000);p.send_signal(signal.SIGTERM);a=time.time();o=p.communicate(timeout=20)[0];return time.time()-a,p.returncode,'RESULT' in o
with cf.ThreadPoolExecutor(4) as x:l=list(x.map(cancel,range(0,240,10)))
print('cancel',max(l),{c for _,c,_ in l});assert all(not r and c not in (0,1) for _,c,r in l) and max(l)[0]<12
assert not browser.OPEN or all(w.closed for w in browser.OPEN.values());print('A browser speaks right')
