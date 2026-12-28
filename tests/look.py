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
bin=tempfile.mkdtemp()
for n in ('ffmpeg','ffprobe'):os.symlink(shutil.which(n),f'{bin}/lib{n}.so')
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
# an article of Bandcamp: the songs in its players; without them, the albums it links to; nothing of either: as any page
u='https://daily.bandcamp.com/features/winter-songs';from html import escape
songs=[dict(tralbum_id=7,band_name='Rawppl',title='Hope EP',art_id=123,tracklist=[dict(track_id=70+i,track_title=f'Song {i}',audio_track_duration=2.0,audio_url={'mp3-128':at+'song.mp3?n='+str(i)}) for i in (1,2,3)])]
for name,text,n,first in (('players',f"<title>Winter Songs | Bandcamp Daily</title><div data-player-infos='{escape(json.dumps(songs))}'></div>",3,'Rawppl - Song 1'),
        ('script',f'<title>Winter Songs</title><script type="application/json">{json.dumps(dict(a=dict(players=songs)))}</script>',3,'Rawppl - Song 1'),
        ('links','<title>Winter Songs</title><a href="https://one.bandcamp.com/album/first-snow">x</a><a href="https://two.bandcamp.com/track/ice?from=a">x</a><a href="https://daily.bandcamp.com/album/no">x</a><a href="https://one.bandcamp.com/album/first-snow#b">x</a>',2,'first snow')):
    with tempfile.TemporaryDirectory() as f:
        def go(q,**more):
            open(f+'/page.html','w').write(text)
            o=subprocess.run([sys.executable,engine,json.dumps(dict(bin=os.environ.get('BIN',bin),url=u,quality=q,parts=2,page=dict(url=u,cookies='',agent='Mozilla/5.0 Chrome/140',media=[]),**more))],cwd=f,capture_output=True,text=True).stdout.splitlines();assert o[-1][:1] in 'LR',o;return o[-1].split(' ',1)[0],json.loads(o[-1].split(' ',1)[1])
        k,r=go('look');print(name,r);assert k=='LOOK' and (r['type'],r['title'],r['count'],r['heard'])==('list','Winter Songs',n,True),r
        k,r=go('audio');assert k=='LIST' and len(r['entries'])==n and r['entries'][0]['title']==first,r
        if name!='links':
            assert r['entries'][1]['item']==2 and r['entries'][0]['length']==2;k,r=go('audio',item=2);assert k=='RESULT' and r['title']=='Rawppl - Song 2' and any(x.startswith('clip.') for x in os.listdir(f)),(r,os.listdir(f))
        else:assert r['entries'][0]['url']=='https://one.bandcamp.com/album/first-snow'
# what is read once a day for a channel that is followed: its parts are opened, a list is read further than a channel
code='''import sys,json;s=open(sys.argv[2]).read().split('turns=[False,True]')[0];U=sys.argv[3];sys.argv=['e',json.dumps(dict(bin='',url=U,quality='news'))];exec(s)
P=lambda l:dict(_type='playlist',title='Kitchen - Videos',entries=iter(l));V=lambda n:dict(_type='url',url=f'https://www.youtube.com/watch?v={n:011}',ie_key='Youtube',title=str(n),duration=5)
T=lambda n:dict(_type='url',url='https://www.youtube.com/@k/'+n,ie_key='YoutubeTab',title=n)
def open_page(y,u):
    if u.endswith('/live'):raise Exception('nothing in it')
    return P([T('videos'),T('live'),T('shorts')]) if u.endswith('@k') else P([V(i) for i in range(700)])
news(None)'''
for u,n in (('https://www.youtube.com/@k',60),('https://www.youtube.com/@k/videos',60),('https://www.youtube.com/playlist?list=PL1',500)):
    o=subprocess.run([sys.executable,'-c',code,'',engine,u],cwd=d,capture_output=True,text=True);r=json.loads(o.stdout.split(' ',1)[1]);assert len(r['entries'])==n and r['entries'][0]['item']==0 and r['entries'][0]['length']==5 and not any(e.get('tab') for e in r['entries']),(u,len(r['entries']),o.stderr[-300:])
assert subprocess.run([sys.executable,engine,json.dumps(dict(bin=bin,url='',quality='warm'))],cwd=d).returncode==0
print('The look is right')
