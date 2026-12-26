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
