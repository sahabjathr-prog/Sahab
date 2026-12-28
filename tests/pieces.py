"""A film that is one file comes in pieces, as many at once as the speed says: PYTHONPATH=<engine> python3 tests/pieces.py"""
import subprocess,sys,threading,http.server,time,tempfile,os,json,re,hashlib,random,glob
engine=os.path.abspath(os.path.join(os.path.dirname(__file__),'../android/engine.py'));random.seed(1)
film=tempfile.mkdtemp()+'/a.mp4'
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','lavfi','-i','testsrc2=d=3:s=320x180','-f','lavfi','-i','sine=d=3','-c:v','mpeg4','-c:a','aac','-movflags','+faststart',film],check=True)
raw=open(film,'rb').read();n=9_000_000-len(raw)-8;raw+=(n+8).to_bytes(4,'big')+b'free'+random.randbytes(n);good=hashlib.md5(raw).hexdigest()
lock=threading.Lock();now=peak=sent=0;asked=[]
class H(http.server.BaseHTTPRequestHandler):
 protocol_version='HTTP/1.1'
 def log_message(self,*a):pass
 def do_HEAD(self):self.do_GET(True)
 def do_GET(self,head=False):
  global now,peak,sent
  how=self.path.split('/')[1];body=raw[:-500] if how=='less' else raw;r=re.match(r'bytes=(\d+)-(\d+)$',self.headers.get('Range') or '')
  if how=='plain':r=None
  with lock:
   if how=='few' and r and now>=2:self.send_response(429);self.send_header('Content-Length','0');self.end_headers();return
   now+=bool(r);peak=max(peak,now)
  try:
   a=int(r[1]) if r else 0;z=min(len(body)-1,int(r[2] or len(body))) if r else len(body)-1
   self.send_response(206 if r else 200);self.send_header('Content-Type','video/mp4');self.send_header('Content-Length',str(z-a+1))
   if r:self.send_header('Content-Range',f'bytes {a}-{z}/{len(body)}');asked.append((a,z))
   self.end_headers()
   if head:return
   for i in range(a,z+1,65536):
    if how=='cut' and random.random()<.04:self.close_connection=True;self.connection.close();return
    b=body[i:min(z+1,i+65536)];time.sleep(.02)
    if i+65536>z and r:
     with lock:now-=1;r=None # it is counted out before the other side can know that it is whole
    self.wfile.write(b);sent+=len(b) # each connection alone is slow: about 3 MB a second
  except (OSError,ValueError):pass
  finally:
   with lock:now-=bool(r)
s=http.server.ThreadingHTTPServer(('127.0.0.1',0),H);threading.Thread(target=s.serve_forever,daemon=True).start();base=f'http://127.0.0.1:{s.server_port}/'
bin=tempfile.mkdtemp()
for t in ('ffmpeg','ffprobe'):os.symlink(subprocess.check_output(['which',t],text=True).strip(),f'{bin}/lib{t}.so')
def start(how,parts,folder):return subprocess.Popen([sys.executable,engine,json.dumps(dict(bin=bin,url=base+how+'/a.mp4',quality='best',parts=parts))],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
def ends(p,folder,want=good):
 l=p.communicate(timeout=60)[0].splitlines();assert l[-1].startswith('RESULT'),l[-6:];f=folder+'/clip.mp4';assert hashlib.md5(open(f,'rb').read()).hexdigest()==want and not glob.glob(folder+'/*.map*'),(os.listdir(folder));return l
def once(how,parts):
 global peak,sent
 with tempfile.TemporaryDirectory() as d:
  peak=sent=0;asked.clear();t=time.time();l=ends(start(how,parts,d),d);t=time.time()-t;print(how,parts,'at once',peak,f'{t:.1f}s',f'{sent/len(raw):.2f} of it',flush=True);steps=[int(x.split()[1]) for x in l if x.startswith('PROGRESS')];assert steps==sorted(steps);return t,l
one,l=once('ok',1);assert peak==1 and any(x.startswith('WATCH') for x in l)
four,_=once('ok',4);assert peak==4 and sorted(asked)[-1][1]==len(raw)-1 and four<one*.6
eight,_=once('ok',8);assert 5<=peak<=8
once('plain',8);assert peak==0
once('few',8);assert peak==2
once('cut',4);assert sent<len(raw)*1.6
# stopped half way and continued: what is there is not fetched again; another file under the same address is fetched anew
for how,want in (('ok',good),('less',hashlib.md5(raw[:-500]).hexdigest())):
 with tempfile.TemporaryDirectory() as d:
  p=start('ok',2,d)
  for x in p.stdout:
   if x.startswith('PROGRESS') and int(x.split()[1])>45:break
  p.terminate();t=time.time();p.communicate(timeout=20);assert time.time()-t<5 and os.path.exists(d+'/clip.mp4.part.map'),os.listdir(d)
  sent=0
  # the folder is told apart by its download, not by the address
  l=ends(start(how,4,d),d,want);print('continued',how,f'{sent/len(raw):.2f}',flush=True);assert (sent<len(raw)*.75)==(how=='ok')
# picture and sound apart: the lighter copy that can be watched meanwhile, and none from a site without one
code='''import sys,json;s=open(sys.argv[2]).read().split('turns=[False,True]')[0];sys.argv=['e',json.dumps(dict(bin='',url='x',quality='best'))];exec(s)
f=lambda h,v,a,p='https',e='mp4',u='https://a/':dict(height=h,vcodec=v,acodec=a,protocol=p,ext=e,url=u+str(h)+p)
lighter(dict(vcodec='avc1',formats=[f(1080,'avc1','none'),f(None,'none','mp4a')]));lighter(dict(vcodec='none',formats=[f(360,'avc1','mp4a')]))
lighter(dict(vcodec='avc1',http_headers={'Referer':'r'},formats=[f(1080,'avc1','none'),f(144,'avc1','mp4a'),f(360,'avc1','mp4a','m3u8_native'),f(360,'avc1','mp4a'),f(1080,'avc1','mp4a'),f(480,'avc1','mp4a',u='http://a/')]))'''
o=subprocess.run([sys.executable,'-c',code,'',engine],capture_output=True,text=True);assert o.stdout.splitlines()==['WATCH {"url": "https://a/360https", "headers": {"Referer": "r"}}'],(o.stdout,o.stderr[-300:])
print('Pieces are right')
