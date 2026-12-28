"""The window's look at a link, and the download that goes on from it without reading the page again."""
import http.server,json,os,subprocess,sys,tempfile,threading,shutil
here=os.path.dirname(os.path.abspath(__file__));engine=os.path.abspath(sys.argv[1] if len(sys.argv)>1 else os.path.join(here,'..','android','engine.py'));d=tempfile.mkdtemp();asked=[];shut=False
ff=['ffmpeg','-loglevel','error','-y','-f','lavfi','-i']
subprocess.run(ff+['testsrc=d=2:s=640x360','-f','lavfi','-i','sine=d=2',d+'/film.mp4'],check=True);subprocess.run(ff+['sine=d=2',d+'/song.mp3'],check=True);subprocess.run(ff+['testsrc=d=2:s=640x360','-an',d+'/mute.mp4'],check=True)
open(d+'/book.pdf','wb').write(b'%PDF-1.4'+b'x'*5000)
open(d+'/film.html','w').write('<title>A trip</title><video src="film.mp4"></video>')
open(d+'/songs.html','w').write('<title>Songs</title><audio src="song.mp3"></audio><audio src="/s/song.mp3"></audio>')
open(d+'/docs.html','w').write('<title>Lessons</title><a href="book.pdf">Book one</a>');open(d+'/none.html','w').write('<title>Nothing</title>')
class H(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        asked.append(self.path)
        if self.path=='/film.mp4' and 'pass=1' not in (self.headers.get('Cookie') or '') and shut:self.send_error(403);return
        self.path=self.path.replace('/s/','/');super().do_GET()
    def end_headers(self):
        if self.path=='/film.html':self.send_header('Set-Cookie','pass=1; Path=/')
        super().end_headers()
    def log_message(self,*a):pass
    def __init__(self,*a):super().__init__(*a,directory=d)
s=http.server.ThreadingHTTPServer(('127.0.0.1',0),H);threading.Thread(target=s.serve_forever,daemon=True).start();at=f'http://127.0.0.1:{s.server_port}/'
bin=os.path.dirname(shutil.which('ffmpeg'))
def run(folder,q,name):
    o=subprocess.run([sys.executable,engine,json.dumps(dict(bin=os.environ.get('BIN',bin),url=at+name,quality=q,parts=2))],cwd=folder,capture_output=True,text=True).stdout.splitlines()
    return o,json.loads(o[-1].split(' ',1)[1]) if o and o[-1].split(' ',1)[0] in ('LOOK','LIST','RESULT') else o[-1:]
shut=True # the film itself is given only with what the page had handed out
for name,want in (('film.html',dict(type='video')),('film.mp4',dict(type='video',no=[])),('song.mp3',dict(type='audio',no=['video'])),('songs.html',dict(type='list',count=2)),('book.pdf',dict(type='file',no=['video','audio','text'])),('docs.html',dict(type='page',count=1)),('none.html',dict(type='page',count=0))):
    with tempfile.TemporaryDirectory() as f:
        shut=name=='film.html';o,r=run(f,'look',name);print(name,r,os.listdir(f));assert isinstance(r,dict) and all(r.get(k)==v for k,v in want.items()),o
        assert set(os.listdir(f))<={'look.json'}
        if name in ('film.html','songs.html'):
            assert os.listdir(f);n=len(asked);o,r=run(f,'audio' if name=='songs.html' else 'best',name);print('  then',[x for x in asked[n:]],r)
            assert any('as the window' in x for x in o) or name=='songs.html';assert '/'+name not in asked[n:],asked[n:];assert 'look.json' not in os.listdir(f)
            assert len(r['entries'])==2 if name=='songs.html' else os.path.getsize(f+'/clip.mp4')>1000
shut=False
with tempfile.TemporaryDirectory() as f: # what was read no longer opens anything: it is read again
    run(f,'look','film.html');j=json.load(open(f+'/look.json'));t=json.dumps(j).replace('film.mp4','gone.mp4');open(f+'/look.json','w').write(t);o,r=run(f,'best','film.html');assert isinstance(r,dict) and os.path.exists(f+'/clip.mp4'),o
o,r=run(d,'look','nothere.html');assert o[-1].startswith('FAIL gone'),o
# a site that lets only a browser in: what the phone's own browser was given is enough, for the look and for the list after it, without the network
with tempfile.TemporaryDirectory() as f:
    u='https://songs.bandcamp.com/album/winter';data=dict(current=dict(title='Winter'),trackinfo=[dict(track_id=i,title=f'Song {i}',title_link=f'/track/song-{i}',duration=61) for i in range(1,6)])
    from html import escape
    for q in ('look','audio'):
        open(f+'/page.html','w').write(f'<title>Winter</title><script data-tralbum="{escape(json.dumps(data))}"></script>')
        o=subprocess.run([sys.executable,engine,json.dumps(dict(bin=os.environ.get('BIN',bin),url=u,quality=q,parts=2,page=dict(url=u,cookies='a=1',agent='Mozilla/5.0 Chrome/140',media=[])))],cwd=f,capture_output=True,text=True,env={**os.environ,'https_proxy':'http://127.0.0.1:9','HTTPS_PROXY':'http://127.0.0.1:9'}).stdout.splitlines();print(o[-1][:200])
        r=json.loads(o[-1].split(' ',1)[1]);assert (r['title'],r['count'],r['heard'],r['no'])==('Winter',5,True,['video','text']) if q=='look' else len(r['entries'])==5
assert subprocess.run([sys.executable,engine,json.dumps(dict(bin=bin,url='',quality='warm'))],cwd=d).returncode==0
print('The look is right')
