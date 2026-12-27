import subprocess,sys,threading,http.server,functools,time,tempfile,os,json
def job(url,quality,parts,**more):return json.dumps(dict(bin=os.getcwd(),url=url,quality=quality,parts=parts,**more))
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
  subprocess.run([sys.executable,'-S',os.path.abspath('engine.py'),job(f'http://127.0.0.1:{server.server_port}/list.m3u8','240',n)],cwd=folder,check=True,stdout=subprocess.DEVNULL)
  frames=subprocess.check_output(['ffmpeg','-loglevel','error','-i',folder+'/clip.mp4','-f','framemd5','-'])
  print(n,peak,len(frames.splitlines()),flush=True)
  if n==1:base=frames
  assert frames==base and peak==n
# Causes the app explains to the user, and "cancel".
def engine(url,**kw):
 return subprocess.Popen([sys.executable,'-S',os.path.abspath('engine.py'),job(url,'best',1)],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,**kw)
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
# Only the sound: AAC is copied untouched, another codec is turned into it, and a mute video says so.
def sound(url):
 with tempfile.TemporaryDirectory() as folder:
  p=subprocess.Popen([sys.executable,'-S',os.path.abspath('engine.py'),job(url,'audio',4)],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
  out=p.communicate(timeout=60)[0].splitlines();f=folder+'/clip.m4a'
  codec=subprocess.check_output(['ffprobe','-v','error','-show_entries','stream=codec_name:format=duration','-of','csv=p=0',f],text=True).split() if os.path.exists(f) else None
  print('sound',p.returncode,out[-1][:60],codec,os.listdir(folder),flush=True)
  return p.returncode,out[-1],codec
make=['ffmpeg','-loglevel','error','-y','-f','lavfi','-i','testsrc=d=3:s=160x90','-f','lavfi','-i','sine=d=3']
subprocess.run(make+['-c:v','mpeg4','-c:a','aac','parallel/aac.mp4'],check=True)
subprocess.run(make+['-c:v','mpeg4','-c:a','mp3','parallel/mp3.mp4'],check=True)
subprocess.run(make+['-map','0:v','-c:v','mpeg4','parallel/mute.mp4'],check=True)
for name in ('aac','mp3'):
 r=sound(base+f'/{name}.mp4');assert r[0]==0 and r[2][0]=='aac',r
r=sound(base+'/mute.mp4');assert r[:2]==(1,'FAIL mute'),r
# Several in one link, one of them, a document, the picture of a page, and subtitles inside the video.
w=lambda n,t:open('parallel/'+n,'w').write(t)
w('feed.xml','<rss version="2.0"><channel><title>Series</title>'+''.join(f'<item><title>Part {i}</title><enclosure url="{base}/{n}.mp4" type="video/mp4"/><link>{base}/{n}.mp4</link></item>' for i,n in ((1,'aac'),(2,'mp3')))+'</channel></rss>')
w('two.html','<html><head><title>Two</title></head><body>'+''.join(f'<video src="{n}.mp4"></video>' for n in ('aac','mp3'))+'</body></html>')
w('subs.html','<html><head><title>Subs</title></head><body><video><source src="aac.mp4" type="video/mp4"><track kind="subtitles" srclang="en" src="en.vtt"><track kind="subtitles" srclang="ar" src="%s"></video></body></html>'%'ar.vtt')
w('bad.html','<html><head><title>Bad</title></head><body><video><source src="aac.mp4" type="video/mp4"><track kind="subtitles" srclang="ar" src="gone.vtt"></video></body></html>')
for l in ('en','ar'):w(l+'.vtt','WEBVTT\n\n00:00.500 --> 00:02.000\n'+l+'\n')
w('photo.html','<html><head><title>Photo &amp; me</title><meta property="og:image" content="a.png?x=1&amp;y=2"></head><body>words</body></html>')
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','lavfi','-i','color=red:s=40x40','-frames:v','1','parallel/a.png'],check=True)
open('parallel/book one.pdf','wb').write(b'%PDF-1.4'+bytes(300000))
def run(url,want=0,**more):
 with tempfile.TemporaryDirectory() as folder:
  p=subprocess.Popen([sys.executable,'-S',os.path.abspath('engine.py'),job(url,more.get('quality','best'),4,**{k:v for k,v in more.items() if k not in ('quality','show')})],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
  out=p.communicate(timeout=60)[0].splitlines();word,_,d=out[-1].partition(' ')
  print(url.rsplit('/')[-1],more,p.returncode,out[-1][:170],{f:os.path.getsize(folder+'/'+f) for f in os.listdir(folder)},flush=True)
  assert p.returncode==want,out
  tracks=subprocess.check_output(['ffprobe','-v','error','-show_entries','stream=codec_type:stream_tags=language','-of','csv=p=0',folder+'/clip.mp4'],text=True).split() if os.path.exists(folder+'/clip.mp4') else []
  d=json.loads(d) if d[:1]=='{' else d
  if more.get('show') and want==0:d['shown']=json.load(open(folder+'/'+more['show'],encoding='utf-8'))
  return word,d,sorted(os.listdir(folder)),tracks
w1,d,f,_=run(base+'/feed.xml');assert w1=='LIST' and [e['title'] for e in d['entries']]==['Part 1','Part 2'] and d['entries'][0]['url'].endswith('aac.mp4') and not f,d
w1,d,f,_=run(base+'/two.html');assert w1=='LIST' and [e['item'] for e in d['entries']]==[1,2],d
w1,d,f,_=run(base+'/two.html',item=2);assert w1=='RESULT' and f==['clip.mp4'],d
w1,d,f,_=run(base+'/book%20one.pdf');assert (d['title'],d['file'],d['mime'],f)==('book one','clip.pdf','application/pdf',['clip.pdf']),d
w('files.html','<html><head><meta charset="utf-8"><title>أوراق العمل</title></head><body><!-- <a href="old.pdf">x</a> --><a href="book one.pdf"><b>كتاب  الطالب</b></a><a href="/book%20one.pdf#page=2">تحميل</a><a href="get.php?f=ورقة.docx">ورقة عمل</a><a href="sheet_2.xlsx">تحميل</a><a href="two.html">صفحة</a><a href="mailto:a@b.c">m</a><iframe src="https://docs.google.com/viewer?url=http%3A%2F%2Fe.com%2Fplan.pdf"></iframe><img src="a.png" alt="غلاف"><img src="i.png" width="16"></body></html>')
w1,d,f,_=run(base+'/files.html',quality='files');assert w1=='LIST' and d['title']=='أوراق العمل' and [(e['title'],e['ext']) for e in d['entries']]==[('كتاب الطالب','pdf'),('ورقة عمل','docx'),('sheet 2','xlsx'),('plan','pdf'),('غلاف','png')],d
w1,g,f,_=run(d['entries'][0]['url'],quality='files',file=True);assert f==['clip.pdf'] and g['mime']=='application/pdf',g
w1,d,f,_=run(base+'/files.html');assert w1=='LIST' and len(d['entries'])==4,d
w1,d,f,_=run(base+'/book%20one.pdf',quality='files');assert f==['clip.pdf'],d
w('empty.html','<html><title>x</title><p>hello</p></html>');run(base+'/empty.html',want=1,quality='files')
w1,d,f,_=run(base+'/photo.html');assert w1=='LIST' and d['title']=='Photo & me' and d['entries'][0]['url'].endswith('a.png?x=1&y=2') and d['entries'][0]['file'],d
w1,d,f,_=run(d['entries'][0]['url'],file=True);assert d['mime']=='image/png' and f==['clip.png'],d
w1,d,f,t=run(base+'/subs.html',subs=True);assert d['subs']=='ar' and any('ara' in x for x in t) and 'clip.mp4' in f,(d,f,t)
w1,d,f,t=run(base+'/bad.html',subs=True);assert w1=='RESULT' and d['subs']=='' and 'clip.mp4' in f,(d,f)
# A site of songs: the sound as it is, even when a video was asked for.
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','lavfi','-i','sine=d=2','parallel/song.mp3'],check=True)
w1,d,f,_=run(base+'/song.mp3');assert w1=='RESULT' and f==['clip.mp3'],(d,f)
# The words alone: which languages there are, then one of them; lines that roll up are said once.
w1,d,f,_=run(base+'/subs.html',quality='text');assert w1=='LIST' and [(e['lang'],e['auto']) for e in d['entries']]==[('ar',False),('en',False)],d
w('roll.vtt','WEBVTT\n\n00:00.000 --> 00:02.000\n \nfirst<00:00:01.000><c> one</c>\n\n00:02.000 --> 00:02.010\nfirst one\n \n\n00:02.010 --> 00:04.000\nfirst one\nsecond &amp; two\n')
w('roll.html','<html><head><title>Roll</title></head><body><video><source src="aac.mp4" type="video/mp4"><track kind="subtitles" srclang="ar" src="roll.vtt"></video></body></html>')
for lang in ('ar','best'):
 w1,d,f,_=run(base+'/roll.html',quality='text',lang=lang,show='words.json');assert w1=='RESULT' and d['lang']=='ar' and 'words.json' in f and d['shown']['lines']==[[0,2010,'first one'],[2010,4000,'second & two']],(d,f)
w1,d,f,_=run(base+'/bad.html',quality='text',lang='ar',want=1)
w1,d,f,_=run(base+'/two.html',quality='text',item=1,want=1);assert d=='words',d
w1,d,f,t=run(base+'/roll.html',subs=True);assert d['words']=='words.json' and 'words.json' in f and 'clip.mp4' in f,(d,f)
