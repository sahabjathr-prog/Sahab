import subprocess,sys,threading,http.server,functools,time,tempfile,os,json
def job(url,quality,parts,**more):return json.dumps(dict(bin=os.getcwd(),url=url,quality=quality,parts=parts,**more))
lock=threading.Lock()
class Handler(http.server.SimpleHTTPRequestHandler):
 def log_message(self,*args):pass
 def do_GET(self):
  global active,peak
  if self.path=='/media-video-hvc1/':self.path='/mute.mp4'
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
 assert p.returncode==1 and out.splitlines()[-1].split()[:2]==['FAIL',want],out
# Stopped half way, then continued in the same folder: the same video, and the percentage never goes back.
whole=None
import glob
for harm in ('',' twice',' state',' short'):
 with tempfile.TemporaryDirectory() as folder:
  p=engine(base+'/list.m3u8',cwd=folder);seen=[]
  for line in p.stdout:
   seen.append(line.split()[0])
   if seen.count('PROGRESS')>12:break
  assert seen[0]=='INFO',seen
  p.terminate();t=time.time();p.communicate(timeout=20)
  print('cancel',p.returncode,round(time.time()-t,1),flush=True)
  assert p.returncode not in (0,1) and not os.path.exists(folder+'/clip.mp4')
  part,state=[x for x in glob.glob(folder+'/*.part') if 'Frag' not in x][0],glob.glob(folder+'/*.ytdl')[0]
  if harm==' twice':open(part,'ab').write(open(part,'rb').read()[-90000:]) # killed after a piece was written, before it was counted
  if harm==' state':open(state,'w').write('{')
  if harm==' short':os.truncate(part,os.path.getsize(part)//2)
  p=engine(base+'/list.m3u8',cwd=folder);out=p.communicate(timeout=60)[0].splitlines()
  steps=[int(l.split()[1]) for l in out if l.startswith('PROGRESS')]
  frames=subprocess.check_output(['ffmpeg','-loglevel','error','-i',folder+'/clip.mp4','-f','framemd5','-'])
  print('continue'+harm,p.returncode,steps[:3],steps[-1],frames==reference,flush=True)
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
r=sound(base+'/mute.mp4');assert r[0]==1 and r[1].startswith('FAIL mute'),r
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
# the address is in the page, though a button counts down before it: it is read there. Nothing there: told what to do
w('count.html','<html><head><meta charset="utf-8"><title>كتاب الرياضيات</title><script src="/a.js"></script></head><body><img src="cover.jpg"><button onclick="go()">تحميل</button><div>جاري معالجة وتجهيز الرابط...</div><script>var o={"file":"https:\\/\\/files.example.com\\/up\\/a1b2.pdf?x=1&y=2","css":"/s/font.woff2","api":"/v1/data.json"};</script></body></html>')
w1,d,f,_=run(base+'/count.html',quality='files');assert [e['url'] for e in d['entries'] if e['ext']=='pdf']==['https://files.example.com/up/a1b2.pdf?x=1&y=2'] and d['entries'][0]['title']=='كتاب الرياضيات' and all(e['ext'] in ('pdf','jpg') for e in d['entries']),d
w('data.html','<html><title>Two</title><button data-href="/files/unit one.pdf">Get</button><button data-href="files/unit2.docx">Get</button><a href="/files/unit%20one.pdf">الوحدة الأولى</a></html>')
w1,d,f,_=run(base+'/data.html',quality='files');assert [(e['title'],e['ext']) for e in d['entries']]==[('الوحدة الأولى','pdf'),('unit2','docx')],d
w('later.html','<html><head><meta charset="utf-8"></head><title>x</title><img src="cover.jpg"><p>يرجى الانتظار، جاري معالجة وتجهيز ملف PDF... تجهيز رابط التحميل</p></html>')
for q in ('files','best'):assert run(base+'/later.html',want=1,quality=q)[1].split()[0]=='wait'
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
w1,d,f,_=run(base+'/two.html',quality='text',item=1,want=1);assert d.split()[0]=='words',d
w1,d,f,t=run(base+'/roll.html',subs=True);assert d['words']=='words.json' and 'words.json' in f and 'clip.mp4' in f,(d,f)
# A site that refuses: the next form of the same video; a file kept for real browsers; a page that only a browser was given.
class Shy(Handler):
 asked=[]
 def do_GET(self):
  p=self.path.split('?')[0];Shy.asked.append(p)
  if p in ('/no.mp4','/never.mp4') or p=='/shy.html' or p=='/@me/video/7123456789012345678':return self.send_error(403)
  if p=='/need.mp4' and 'pass=1' not in (self.headers.get('Cookie') or ''):return self.send_error(403)
  self.path={'/need.mp4':'/aac.mp4','/yes.mp4':'/aac.mp4'}.get(p,self.path);return super().do_GET()
shy=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Shy,directory='parallel'));threading.Thread(target=shy.serve_forever,daemon=True).start();here=f'http://127.0.0.1:{shy.server_port}'
w('forms.html','<html><head><title>Forms</title></head><body><video><source src="/no.mp4" type="video/mp4" label="720p" res="720"><source src="/yes.mp4" type="video/mp4" label="360p" res="360"></video></body></html>')
w1,d,f,_=run(here+'/forms.html');assert w1=='RESULT' and 'clip.mp4' in f and '/no.mp4' in Shy.asked,(d,f,Shy.asked)
w('never.html','<html><head><title>Never</title></head><body><video src="/never.mp4"></video></body></html>')
w1,d,f,_=run(here+'/never.html');assert w1=='DIRECT' and d['url']==here+'/never.mp4' and d['title'].startswith('Never'),d
w1,d,f,_=run(here+'/shy.html',want=1);assert d.startswith('other') and '403' in d,d
def browser(url,text,media=(),cookies='pass=1',want=0,**more):
 with tempfile.TemporaryDirectory() as folder:
  open(folder+'/page.html','w').write(text);a=job(more.pop('ask',url),more.pop('quality','best'),4,page=dict(url=url,cookies=cookies,agent='Mozilla/5.0 Chrome/140',media=list(media)),**more)
  p=subprocess.run([sys.executable,'-S',os.path.abspath('engine.py'),a],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,timeout=60);out=p.stdout.splitlines();print('browser',url[-30:],p.returncode,out[-1][:200],sorted(os.listdir(folder)),flush=True)
  assert p.returncode==want,out[-8:]
  word,_,d=out[-1].partition(' ');return word,json.loads(d) if d[:1]=='{' else d,os.listdir(folder)
w1,d,f=browser(here+'/shy.html','<html><head><title>Seen</title></head><body><video src="/need.mp4"></video></body></html>');assert w1=='RESULT' and d['title'].startswith('Seen') and 'clip.mp4' in f,d
w1,d,f=browser(here+'/shy.html','<html><head><title>Asked</title></head><body><div id="player"></div></body></html>',[here+'/need.mp4']);assert w1=='RESULT' and d['title']=='Asked' and 'clip.mp4' in f,d
w1,d,f=browser(here+'/shy.html','<html><title>Files</title><a href="book one.pdf">كتاب الطالب</a></html>',quality='files');assert w1=='LIST' and d['entries'][0]['title']=='كتاب الطالب',d
# TikTok's own page as it is given to a browser, and under the name it has on a phone
for name in ('webapp.video-detail','webapp.reflow.video.detail'):
 store={'__DEFAULT_SCOPE__':{name:{'statusCode':0,'itemInfo':{'itemStruct':{'id':'7123456789012345678','desc':'صلاة','createTime':'1700000000','author':{'uniqueId':'me','nickname':'Me'},'video':{'duration':3,'width':576,'height':1024,'playAddr':here+'/need.mp4','cover':here+'/a.png'}}}}}}
 w1,d,f=browser('https://www.tiktok.com/@me/video/7123456789012345678','<html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">'+json.dumps(store)+'</script></html>',cookies='',want=0,ask='https://vt.tiktok.com/x/')
 assert w1=='DIRECT' and d['title']=='صلاة' and d['url']==here+'/need.mp4' and 'tiktok.com' in d['headers']['Referer'],d

# Captions that a site hands out only when they are asked for from the beginning (TikTok and many others); also in its own form, and long names of languages.
w('cap.json',json.dumps(dict(utterances=[dict(text='مرحبا بكم',start_time=0,end_time=1500),dict(text='في الدرس',start_time=1500,end_time=3000)])))
def tiktok(caps,**more):
 item={'id':'7123456789012345678','desc':'صلاة','createTime':'1700000000','author':{'uniqueId':'me','nickname':'Me'},'video':{'duration':3,'width':576,'height':1024,'playAddr':here+'/need.mp4','cover':here+'/a.png','subtitleInfos':[dict(Url=here+'/'+u,LanguageCodeName=l,Format=f) for u,l,f in caps]}}
 return browser('https://www.tiktok.com/@me/video/7123456789012345678','<html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">'+json.dumps({'__DEFAULT_SCOPE__':{'webapp.video-detail':{'statusCode':0,'itemInfo':{'itemStruct':item}}}})+'</script></html>',cookies='',ask='https://vt.tiktok.com/x/',**more)
two=[('en.vtt','eng-US','webvtt'),('ar.vtt','ara-SA','webvtt')]
w1,d,f=tiktok(two,quality='text');assert w1=='LIST' and [(e['lang'],e['title'],e['auto']) for e in d['entries']]==[('ara-SA','العربية',True),('eng-US','الإنجليزية',True)],d
w1,d,f=tiktok(two,quality='text',lang='best');assert w1=='RESULT' and d['lang']=='ara-SA' and 'words.json' in f,d
w1,d,f=tiktok([('cap.json','ara-SA','creator_caption')],quality='text',lang='best');assert w1=='RESULT' and 'words.json' in f,d
w1,d,f=tiktok([],quality='text',want=1);assert d.split()[0]=='words',d

# Every form a site writes its words in gives the same lines.
import importlib.util
w('w.lrc','[ti:x]\n[00:00.50]first\n[00:02.00]second\n');w('w.ass','[Script Info]\nScriptType: v4.00+\n\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize\nStyle: Default,Arial,20\n\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\nDialogue: 0,0:00:00.50,0:00:02.00,Default,,0,0,0,,first\nDialogue: 0,0:00:02.00,0:00:03.00,Default,,0,0,0,,{\\i1}second\n')
w('w.ttml','<tt xmlns="http://www.w3.org/ns/ttml"><body><div><p begin="0.5s" end="2s">first</p><p begin="2s" end="3s">second</p></div></body></tt>');w('w.vtt','WEBVTT\n\n00:00.500 --> 00:02.000\nfirst\n\n00:02.000 --> 00:03.000\nsecond\n')
w('w1.json',json.dumps(dict(body=[{'from':.5,'to':2,'content':'first'},{'from':2,'to':3,'content':'second'}])));w('w2.json',json.dumps([dict(start=500,end=2000,text='first'),dict(start=2000,end=3000,text='second')]));w('w3.json',json.dumps(dict(x=[dict(start=.5,duration=1.5,text='first'),dict(start=2,duration=1,text='second')])))
for name in ('w.vtt','w.ass','w.ttml','w.lrc','w1.json','w2.json','w3.json'):
 with tempfile.TemporaryDirectory() as folder:
  code="import sys,json;s=open(sys.argv[2]).read().split('turns=[False,True]')[0];sys.argv=['e',sys.argv[1]];exec(s);print(json.dumps(read_words(%r,3)))"%os.path.abspath('parallel/'+name)
  got=json.loads(subprocess.check_output([sys.executable,'-c',code,job('x','text',1),os.path.abspath('engine.py')],cwd=folder,text=True,env=dict(os.environ,PYTHONPATH=os.getcwd())));print(name,got,flush=True)
  assert [x[0] for x in got]==[500,2000] and got[0][1]==2000 and [x[2] for x in got]==['first','second'],got
# Words that only a browser was given; pictures of the bar are not words.
w('thumb.vtt','WEBVTT\n\n00:00.000 --> 00:02.000\na.jpg#xywh=0,0,9,9\n')
blank='<html><head><title>Lesson</title></head><body><div id="p"></div></body></html>'
w1,d,f=browser(here+'/shy.html',blank,[here+'/x_ar.vtt',here+'/thumbs.vtt'],quality='text');assert w1=='LIST' and [(e['lang'],e['title']) for e in d['entries']]==[('ar','العربية')] and d['title']=='Lesson',d
w1,d,f=browser(here+'/shy.html',blank,[here+'/w.vtt'],quality='text',lang='best');assert w1=='RESULT' and 'words.json' in f,d
w1,d,f=browser(here+'/shy.html',blank,[],quality='text',want=1);assert d.split()[0] in ('link','words'),d

# TikTok puts the music that was used beside the film: the film's own sound is taken, and the music never goes into a film.
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','lavfi','-i','sine=frequency=2000:d=9','-c:a','aac','parallel/music.m4a'],check=True)
def song(quality,more={},track='m',**video):
 item={'id':'7123456789012345678','desc':'صلاة','createTime':'1700000000','author':{'uniqueId':'me'},'music':{'playUrl':base+'/music.m4a','title':track},'video':dict(duration=3,width=576,height=1024,**video)};long=None
 with tempfile.TemporaryDirectory() as folder:
  open(folder+'/page.html','w').write('<html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">'+json.dumps({'__DEFAULT_SCOPE__':{'webapp.video-detail':{'statusCode':0,'itemInfo':{'itemStruct':item}}}})+'</script></html>')
  p=subprocess.run([sys.executable,'-S',os.path.abspath('engine.py'),job('https://vt.tiktok.com/x/',quality,4,**more,page=dict(url='https://www.tiktok.com/@me/video/7123456789012345678',cookies='',agent='x',media=[]))],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
  if more.get('ask') and p.stdout.splitlines()[-1].startswith('LIST '):print(p.stdout.splitlines()[-1]);return 'asked',json.loads(p.stdout.splitlines()[-1][5:])
  f=[x for x in os.listdir(folder) if x.startswith('clip.')];assert p.returncode==0 and len(f)==1,p.stdout[-600:]
  long=float(subprocess.check_output(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',folder+'/'+f[0]],text=True));print('song',quality,f,long,flush=True);assert 'audio' in subprocess.check_output(['ffprobe','-v','error','-show_entries','stream=codec_type','-of','csv=p=0',folder+'/'+f[0]],text=True);return f[0],long
assert song('audio',playAddr=base+'/aac.mp4')[1]<3.5
hvc=dict(bitrateInfo=[dict(PlayAddr=dict(UrlList=[base+'/media-video-hvc1/'],UrlKey='vd_bytevc1_1080p_900000',DataSize=9))])
# the clearest picture is a mute one there
f,long=song('best',playAddr=base+'/aac.mp4',**hvc);assert long<3.5
f,long=song('audio');assert long>8 # pictures with music: there the music is all there is
what,d=song('audio',dict(ask=True),'My Song',playAddr=base+'/aac.mp4');assert what=='asked' and [(e['pick'],e['title']) for e in d['entries']]==[('own',''),('music','My Song')],d
assert song('audio',dict(ask=True),'original sound - me',playAddr=base+'/aac.mp4')[1]<3.5
assert song('audio',dict(pick='own'),playAddr=base+'/aac.mp4')[1]<3.5
assert song('audio',dict(pick='music'),'My Song',playAddr=base+'/aac.mp4')[1]>8
assert song('audio',dict(ask=True))[1]>8
