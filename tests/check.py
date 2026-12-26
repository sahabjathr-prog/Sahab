import subprocess,sys,threading,http.server,functools,time,tempfile,os
lock=threading.Lock()
class Handler(http.server.SimpleHTTPRequestHandler):
 def log_message(self,*args):pass
 def do_GET(self):
  global active,peak
  if not self.path.endswith('.ts'):return super().do_GET()
  with lock:
   active+=1;peak=max(peak,active)
  try:
   time.sleep(.12)
   super().do_GET()
  finally:
   with lock:active-=1
server=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Handler,directory='parallel'))
threading.Thread(target=server.serve_forever,daemon=True).start()
for n in (1,2,4,8):
 active=peak=0
 with tempfile.TemporaryDirectory() as folder:
  subprocess.run([sys.executable,'-S',os.path.abspath('engine.py'),os.getcwd(),'save','240',f'http://127.0.0.1:{server.server_port}/list.m3u8',str(n)],cwd=folder,check=True,stdout=subprocess.DEVNULL)
  frames=subprocess.check_output(['ffmpeg','-loglevel','error','-i',folder+'/clip.mp4','-f','framemd5','-'])
  print(n,peak,len(frames.splitlines()),flush=True)
  if n==1:base=frames
  assert frames==base and peak==n
# Causes the app explains to the user, and "cancel".
def engine(url,mode='save',**kw):
 return subprocess.Popen([sys.executable,'-S',os.path.abspath('engine.py'),os.getcwd(),mode,'best',url,'1'],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,**kw)
reference=base
base=f'http://127.0.0.1:{server.server_port}'
for url,want in ((base+'/none.mp4','gone'),(base+'/','link'),('http://127.0.0.1:1/a.mp4','net')):
 p=engine(url);out=p.communicate(timeout=60)[0]
 print(want,repr(out.splitlines()[-1]),flush=True)
 assert p.returncode==1 and out.splitlines()[-1]=='FAIL '+want,out
# Stopped half way, then continued in the same folder: the same video, and the percentage never goes back.
whole=None
with tempfile.TemporaryDirectory() as folder:
 p=engine(base+'/list.m3u8',cwd=folder);seen=[]
 for line in p.stdout:
  seen.append(line.split()[0])
  if seen.count('PROGRESS')>12:break
 assert seen[0]=='INFO',seen
 p.terminate();t=time.time();p.communicate(timeout=20)
 print('cancel',p.returncode,round(time.time()-t,1),flush=True)
 assert p.returncode not in (0,1) and not os.path.exists(folder+'/clip.mp4')
 p=engine(base+'/list.m3u8',cwd=folder);out=p.communicate(timeout=60)[0].splitlines()
 steps=[int(l.split()[1]) for l in out if l.startswith('PROGRESS')]
 frames=subprocess.check_output(['ffmpeg','-loglevel','error','-i',folder+'/clip.mp4','-f','framemd5','-'])
 print('continue',p.returncode,steps[:3],steps[-1],frames==reference,flush=True)
 assert p.returncode==0 and out[-1].startswith('RESULT') and frames==reference
