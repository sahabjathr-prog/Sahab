import copy,glob,html,io,json,mimetypes,os,re,signal,subprocess,sys,threading,time
from itertools import islice
from urllib.parse import quote,unquote,urljoin,urlparse
from yt_dlp import YoutubeDL
from yt_dlp.extractor.common import InfoExtractor
from yt_dlp.networking import Request,Response
from yt_dlp.networking.exceptions import HTTPError,TransportError
from yt_dlp.downloader.fragment import FragmentFD
from yt_dlp.downloader.http import HttpFD
from yt_dlp.postprocessor import FFmpegEmbedSubtitlePP
from yt_dlp.networking.impersonate import ImpersonateTarget
from yt_dlp.utils import GeoRestrictedError,UnsupportedError,MEDIA_EXTENSIONS,dfxp2srt
# The way of a real browser, where the phone has the library for it: for the sites that ask for it, and for any that refuses us once.
try:
    import browser
    as_browser=bool(browser.BrowserRH.supported_targets)
except Exception:as_browser=False
# Speaks with Engine.java. After changing this file raise REVISION in tools/fetch_engine.py; after changing the way
# they speak raise "protocol" there and in Engine.java too.
# url, quality (best, a number, audio, text, files = what a page links to), parts; item = which one of a page with several; file = save it as it is; subs = with subtitles
job=json.loads(sys.argv[1])
if job['quality']=='warm': # Python writes down what it prepared; the next start is quicker
    import yt_dlp.extractor.extractors,yt_dlp.extractor.youtube
    YoutubeDL(dict(quiet=True)).close();sys.exit(0)
bin,quality,url,item=job['bin'],job['quality'],job['url'],job.get('item') or 0
workers=job.get('parts') or 4
# page = what the phone's own browser was given, for a site that did not answer us: its address, cookies, the films it asked for; its text is in page.html
page=job.get('page') or {}
# What the sites gave the person who signed in to them, in the app's own page of the site; each goes to its site only.
signed=[]
try:
    with open('signed.json',encoding='utf-8') as f:signed=json.load(f)
    os.remove('signed.json')
except FileNotFoundError:pass
# "Cancel" in the app: yt-dlp then closes its connections and FFmpeg by itself.
stopping=[]
def stop(*_):
    stopping.append(1)
    signal.signal(signal.SIGTERM,signal.SIG_IGN)
    # where Python may not pass it on (a call from curl, the end of an object) it would be lost: then it ends all the same
    end=threading.Timer(6,os._exit,(143,));end.daemon=True;end.start()
    raise KeyboardInterrupt
signal.signal(signal.SIGTERM,stop)
files=[]
ydl=None;shown=False
def say(word,d):
    print(word+' '+json.dumps(d),flush=True)
def progress(d):
    if stopping:raise KeyboardInterrupt # it was asked where Python could not pass it on
    if (d.get('filename') or '').endswith(('.vtt','.srt','.ass','.ttml','.json3')):return
    i=d.get('info_dict') or {}
    if not files:say('INFO',dict(title=i.get('title') or '',artist=artist(i),duration=i.get('duration') or 0,thumbnail=i.get('thumbnail') or ''))
    if not files:lighter(i)
    if d.get('filename') not in files:files.append(d.get('filename'))
    if d['status']!='downloading':return
    total=d.get('total_bytes') or d.get('total_bytes_estimate') or 0
    n=d.get('downloaded_bytes') or 0
    part=min(1,n/total) if total else -1
    # picture and sound come as two files: the picture is most of the way, so the number never goes back
    if part>=0 and i.get('vcodec')!='none' and i.get('acodec')=='none':part*=.92
    elif part>=0 and i.get('vcodec')=='none' and len(files)>1:part=.92+part*.08
    print(f'PROGRESS {int(part*100) if part>=0 else -1} {int(n)} {int(total)}',flush=True)
def lighter(i):
    """Picture and sound come apart, or in small parts: nothing to be seen before the end. A copy in one, not large, from the site itself."""
    global shown
    if shown or sound or job.get('file') or i.get('vcodec')=='none':return
    good=[f for f in i.get('formats') or () if f.get('vcodec')!='none' and f.get('acodec')!='none' and str(f.get('url')).startswith('https://') and not f.get('has_drm')
        and (f.get('protocol')=='https' and f.get('ext') in ('mp4','webm','m4v') or str(f.get('protocol')).startswith('m3u8')) and (f.get('vcodec') or f.get('acodec') or f.get('protocol')=='https')]
    if not good:return
    side=lambda f:min(f.get('height') or 480,f.get('width') or 9999)
    f=min(good,key=lambda f:(side(f)>720,abs(side(f)-480),f['protocol']!='https'));h=dict(f.get('http_headers') or i.get('http_headers') or {});c=ydl.cookiejar.get_cookie_header(f['url']) if ydl else None
    if c:h['Cookie']=c
    shown=True;say('WATCH',dict(url=f['url'],headers=h))
def after(d):
    if d['status']=='started' and d.get('postprocessor') in ('Merger','ExtractAudio','EmbedSubtitle'):print('MERGE',flush=True)
# The words of Engine.why() in the app; the first one that fits.
KINDS=(('space',r'no space left|errno 28'),
    ('geo',r'your country|your location|geo.?restrict|not available in your'),
    ('drm',r'\bdrm\b'),
    ('login',r'log ?in|sign ?in|private|members.only|subscriber|cookies|confirm your age|age.restrict|account'),
    ('net',r'timed out|timeout|resolve|no address associated|unreachable|connection (?:reset|refused|aborted)|urlopen error|network is|temporary failure|remote end closed|incompleteread|bytes read'),
    ('gone',r'unavailable|not available|removed|deleted|does not exist|no longer|http error 4(?:04|10)'),
    ('link',r'unsupported url|no video|no media|not a valid url|requested format'))
def kind(e):
    text=str(e)
    for x in (e,*(getattr(e,'exc_info',None) or ())):
        if isinstance(x,GeoRestrictedError):return 'geo'
        if isinstance(x,UnsupportedError):return 'link'
    text=text.lower().replace(url.lower(),'')
    if sound and re.search(r'requested format|audio codec|no audio',text):return 'mute'
    return next((k for k,p in KINDS if re.search(p,text)),'other')
# "res" is the short side, so 720 is also right for a video filmed upright: the best up to it, else the nearest above.
sound=quality=='audio'
res='res' if quality in ('best','text','files','look','news') else 'res:360' if sound else f'res:{int(quality)}'
opts=dict(concurrent_fragment_downloads=workers,skip_unavailable_fragments=False,noprogress=True,noplaylist=True,playlistend=1,quiet=True,no_warnings=True,socket_timeout=25,retries=3,fragment_retries=5,continuedl=True,
    js_runtimes={'quickjs':{'path':bin+'/libqjs.so'}},ffmpeg_location=bin+'/libffmpeg.so',
    format='bv*+ba/b/bv',format_sort=[res,'ext:mp4:m4a'],merge_output_format='mp4/mkv',
    match_filter=lambda d,**kw:'live' if d.get('is_live') else None,
    outtmpl='clip.%(ext)s',progress_hooks=[progress],postprocessor_hooks=[after])
# many sites say which words they have only when they are asked for from the beginning
if quality in ('look','news'):opts.update(socket_timeout=12,retries=1,extractor_retries=1)
if quality=='text' or job.get('subs'):opts.update(writesubtitles=True,writeautomaticsub=True)
def fail(k,e=None):
    """The kind, then the engine's own words, for the report to the studio."""
    said=re.sub(r'\s+',' ',re.sub(r'\x1b\[[0-9;]*m','',str(e or ''))).replace('ERROR: ','').split('; please report')[0].strip()[:300]
    print(('FAIL '+k+' '+said).strip(),flush=True);sys.exit(1)
# Only the sound: AAC as it is when the site has it (nothing lost, no work for the phone), else turned into it.
if sound:
    opts.update(format='ba[acodec^=mp4a]/ba/b',postprocessors=[dict(key='FFmpegExtractAudio',preferredcodec='m4a',preferredquality='160')])
    opts.pop('merge_output_format')
plain=lambda u:re.sub(r'^https?://(www\.)?','',re.split(r'[?#]',u)[0]).rstrip('/')
def seen_page():
    text=open('page.html',encoding='utf-8',errors='replace').read() if os.path.exists('page.html') else ''
    # the same data under the name it has on a phone
    return text if '"webapp.video-detail"' in text else text.replace('"webapp.reflow.video.detail"','"webapp.video-detail"')
# A film that comes in pieces: what is written down is not only how many of them are there but how long the file was with them. A stop
# at any moment, even between the two, can then neither double a piece nor lose one.
def keep_piece(self,ctx,content):
    ctx['dest_stream'].write(content);ctx['dest_stream'].flush()
    if self._FragmentFD__do_ytdl_file(ctx):self._write_ytdl_file(ctx)
    if not self.params.get('keep_fragments'):self.try_remove(ctx['fragment_filename_sanitized'])
    del ctx['fragment_filename_sanitized']
def write_state(self,ctx):
    d=dict(current_fragment=dict(index=ctx['fragment_index']))
    if 'extra_state' in ctx:d['extra_state']=ctx['extra_state']
    if ctx.get('fragment_count') is not None:d['fragment_count']=ctx['fragment_count']
    if ctx.get('dest_stream'):d['size']=ctx['dest_stream'].tell()
    name=self.ytdl_filename(ctx['filename'])
    with open(name+'.new','w',encoding='utf-8') as f:json.dump(dict(downloader=d),f)
    os.replace(name+'.new',name)
def read_state(self,ctx,old=FragmentFD._read_ytdl_file):
    old(self,ctx);part=ctx['tmpfilename'];there=os.path.getsize(part) if os.path.exists(part) else 0
    if ctx.get('ytdl_corrupt'):size=0
    else:
        with open(self.ytdl_filename(ctx['filename']),encoding='utf-8') as f:size=json.load(f)['downloader'].get('size')
        if size is None:return
        if there<size:ctx['ytdl_corrupt']=True;size=0
    if there>size:os.truncate(part,size)
# A film that is one file came over one connection, whatever speed was chosen. Now it is fetched in pieces, as many at once as the speed
# says; the first and the last piece come first, so that it can be watched meanwhile. What is there is written down beside it (.map).
class NoPieces(Exception):pass
def in_pieces(self,filename,info,old=HttpFD.real_download):
    if type(self) is not HttpFD:return old(self,filename,info) # a piece of a stream
    part=self.temp_name(filename);note=part+'.map';h=dict(info.get('http_headers') or {})
    known=os.path.exists(note)
    if any(k.lower()=='range' for k in h) or info.get('request_data') or os.path.exists(part) and not known or 0<(info.get('filesize') or 0)<3000000:
        return old(self,filename,info)
    try:return pieces(self,filename,part,note,info,h)
    except NoPieces:
        for f in (part,note):
            if os.path.exists(f):os.remove(f)
        return old(self,filename,info)
HttpFD.real_download=in_pieces
def pieces(self,filename,part,note,info,h):
    h['Accept-Encoding']='identity';target=self._get_impersonate_target(info);ext={'impersonate':target} if target is not None else {}
    lock=threading.Lock();halt=threading.Event();left=[];mine={};errors=[];alive=[0]
    def ask(a,z):
        r=self.ydl.urlopen(Request(info['url'],headers={**h,'Range':f'bytes={a}-{z}'},extensions=ext))
        m=re.match(r'bytes (\d+)-(\d+)/(\d+)',r.headers.get('Content-Range') or '')
        if r.status!=206 or not m or int(m[1])!=a or r.headers.get('Content-Encoding') not in (None,'','identity'):r.close();raise NoPieces
        return r,int(m[3])
    first=None;all_=[]
    try:
        with open(note,encoding='utf-8') as f:d=json.load(f)
        size=d['size'];all_=d['parts']
        if os.path.getsize(part)!=size:all_=[]
    except (OSError,ValueError,KeyError):pass
    if all_:
        # is it still the same file?
        try:r,now=ask(size-1,size-1);r.close()
        except HTTPError:raise NoPieces from None
        if now!=size:raise NoPieces
    else:
        try:first,size=ask(0,1048575)
        except (HTTPError,TransportError):raise NoPieces from None # the old way knows what to do, or says it better
        one=max(1<<20,min(8<<20,size//(workers*6)));cuts=[0,*range(1<<20,size,one),size] if size>1<<20 else [0,size]
        all_=[[a,z,a] for a,z in zip(cuts,cuts[1:]) if z>a]
    fd=os.open(part,os.O_RDWR|os.O_CREAT,0o600)
    def write():
        with open(note+'.new','w',encoding='utf-8') as f:json.dump(dict(size=size,parts=[list(p) for p in all_]),f)
        os.replace(note+'.new',note)
    def work(r):
        tries=0;p=None
        try:
            while not halt.is_set():
                if not p:
                    with lock:p=left.pop(0) if left else None
                    if not p:return
                try:
                    if not r:
                        r,n=ask(p[2],p[1]-1)
                        if n!=size:raise TransportError('another file')
                    while p[2]<p[1] and not halt.is_set():
                        b=r.read(min(65536,p[1]-p[2]))
                        if not b:raise TransportError('connection reset')
                        k=0
                        while k<len(b):k+=os.pwrite(fd,b[k:],p[2]+k)
                        p[2]+=len(b);tries=0
                    if p[2]>=p[1]:p=None
                except (HTTPError,TransportError,NoPieces) as e:
                    tries+=1
                    with lock:
                        # a site that does not want so many at once: those that it lets go on do the rest
                        if alive[0]>1 and (tries>2 or not isinstance(e,TransportError)):left.insert(0,p);p=None;return
                    if tries>5:raise
                    halt.wait(min(8,.5*2**tries))
                finally:
                    if r:r.close();r=None
        except Exception as e:errors.append(e);halt.set()
        finally:
            with lock:
                alive[0]-=1
                if p:left.insert(0,p)
    try:
        os.truncate(fd,size);left=[p for p in all_ if p[2]<p[1]]
        if len(left)>2:left.insert(1,left.pop()) # some films say only at their end how they are to be read
        write()
        if info.get('vcodec')!='none' and info.get('acodec')!='none' and not sound and not job.get('file'):global shown;shown=True;say('WATCH',dict(part=part,size=size))
        n=min(workers,len(left));alive[0]=n;crew=[threading.Thread(target=work,args=(first if i==0 else None,),daemon=True) for i in range(n)]
        for i,t in enumerate(crew):
            t.start()
            if i==0 and first:time.sleep(.02) # it takes the first piece, whose answer is open already
        start=time.time();wrote=0
        while any(t.is_alive() for t in crew):
            time.sleep(.1);t=time.time()
            if t-wrote>.5:
                wrote=t;write();got=size-sum(p[1]-p[2] for p in all_)
                self._hook_progress(dict(status='downloading',downloaded_bytes=got,total_bytes=size,tmpfilename=part,filename=filename,elapsed=t-start,speed=None,eta=None),info)
        if errors:raise errors[0]
        if any(p[2]<p[1] for p in all_):raise TransportError('connection reset')
    finally:
        halt.set()
        for t in crew if 'crew' in locals() else ():t.join(3)
        write();os.close(fd)
    os.remove(note);self.try_rename(part,filename)
    self._hook_progress(dict(status='finished',downloaded_bytes=size,total_bytes=size,filename=filename,elapsed=time.time()-start),info)
    return True
FragmentFD._append_fragment,FragmentFD._write_ytdl_file,FragmentFD._read_ytdl_file=keep_piece,write_state,read_state
def sign(y):
    from http.cookiejar import Cookie
    for s in signed:
        for k,v in s['cookies'].items():y.cookiejar.set_cookie(Cookie(0,k,v,None,False,'.'+s['site'],True,True,'/',True,True,None,False,None,None,{}))
def use_page(y):
    """What the browser was given is read instead of asking the site again."""
    global url
    text=seen_page();url=page['url']
    y.params.setdefault('http_headers',{}).update({'User-Agent':page.get('agent') or '','Referer':page['url']})
    host=re.sub(r'^(?:www|m|mobile|web)\.','',urlparse(page['url']).hostname);dot='' if re.fullmatch(r'[\d.]+',host) else '.'
    from http.cookiejar import Cookie
    for part in (page.get('cookies') or '').split(';'):
        k,s,v=part.strip().partition('=')
        if s:y.cookiejar.set_cookie(Cookie(0,k,v,None,False,dot+host,True,bool(dot),'/',True,page['url'].startswith('https'),None,False,None,None,{}))
    if not text:return
    ask=InfoExtractor._request_webpage
    def request(self,u,*a,**kw):
        at=u if isinstance(u,str) else u.url
        if plain(at)!=plain(page['url']) or kw.get('data') or isinstance(u,Request) and u.method=='HEAD':return ask(self,u,*a,**kw)
        return Response(io.BytesIO(text.encode()),page['url'],{'Content-Type':'text/html; charset=utf-8'})
    InfoExtractor._request_webpage=request
def direct(y,d,e):
    """The site gave the address but refuses the file to Python: the phone itself may ask for it."""
    d=(d.get('entries') or [d])[0] if d else None
    if not d or not refused(e) or d.get('requested_formats') or not str(d.get('protocol') or '').startswith('http') or not d.get('url'):raise e
    h=dict(d.get('http_headers') or {});c=y.cookiejar.get_cookie_header(d['url'])
    if c:h['Cookie']=c
    say('INFO',dict(title=d.get('title') or '',artist=artist(d),duration=d.get('duration') or 0,thumbnail=d.get('thumbnail') or ''))
    say('DIRECT',dict(url=d['url'],headers=h,ext=d.get('ext') or 'mp4',title=d.get('title') or ''));sys.exit(0)
def songs_in(text,u):
    """An article of Bandcamp: the songs that its players carry (wherever in the page they are written down), else the albums it links to."""
    out={}
    def walk(o,up):
        if isinstance(o,list):
            for x in o:walk(x,up)
        if not isinstance(o,dict):return
        word=lambda *k:next((str(o[x]).strip() for x in k if isinstance(o.get(x),(str,int)) and o[x]),'')
        by=word('artist','band_name','artist_name','track_artist') or up[0];art=word('art_id','album_art_id') or up[1]
        for v in o.values():
            if isinstance(v,dict) and re.match(r'(?:https?:)?//',str(v.get('mp3-128') or '')):
                at=urljoin(u,v['mp3-128']);name=word('track_title','title','name');n=str(word('track_id','id') or plain(at))
                try:long=float(o.get('audio_track_duration') or o.get('duration') or 0)
                except (TypeError,ValueError):long=0
                out.setdefault(n,dict(id=re.sub(r'\W','_',n)[-40:],title=f'{by} - {name}' if by and name else name or by or 'Bandcamp',duration=long or None,thumbnail=f'https://f4.bcbits.com/img/a{art.zfill(10)}_2.jpg' if art.isdigit() else None,
                    webpage_url=u,extractor='Bandcamp',extractor_key='Bandcamp',formats=[dict(url=at,format_id='mp3-128',ext='mp3',vcodec='none',acodec='mp3',abr=128)]))
            else:walk(v,(by,art))
    held=[html.unescape(m[2]) for m in re.finditer(r"""\bdata-[\w-]+=(["'])(.*?)\1""",text,re.S) if 'mp3-128' in m[2]]+[m[1] for m in re.finditer(r'<script[^>]*json[^>]*>(.*?)</script>',text,re.S|re.I) if 'mp3-128' in m[1]]
    for t in held:
        try:walk(json.loads(t),('',''))
        except ValueError:pass
    if out:return list(out.values())
    l=dict.fromkeys(re.findall(r'https?://(?!daily\.|www\.)[\w-]+\.bandcamp\.com/(?:album|track)/[\w%-]+',html.unescape(text)))
    return [dict(_type='url',url=x,ie_key='BandcampAlbum' if '/album/' in x else 'Bandcamp',title=unquote(x.rsplit('/',1)[1]).replace('-',' ')) for x in l]
def article(y,u):
    at=urlparse(u)
    if not re.fullmatch(r'(?:.+\.)?bandcamp\.com',at.hostname or '') or re.match(r'/(?:(?:album|track|radio|EmbeddedPlayer)(?:/|$)|(?:music)?/?$)',at.path or '/'):return None
    if page:text=seen_page()
    else:
        with y.urlopen(Request(u)) as h:text=h.read(5000000).decode('utf-8','replace')
    t=re.search(r'<title[^>]*>([^<]*)',text,re.I);t=html.unescape(t[1]).strip() if t else ''
    if t=='Client Challenge':raise Exception('The site wants a real browser (captcha)')
    l=songs_in(text,u)
    return dict(_type='playlist',id='article',title=re.sub(r'\s*[|«]\s*Bandcamp Daily.*$','',t),entries=l,webpage_url=u,extractor='Bandcamp',extractor_key='Bandcamp') if l else None
def open_page(y,u):
    r=article(y,u)
    if r:return r
    r=y.extract_info(u,download=False,process=False)
    while r and r.get('_type')=='url':r=y.extract_info(r['url'],ie_key=r.get('ie_key'),download=False,process=False)
    if not r:fail('link')
    return r
def own_sound(r):
    """A sound that stands beside a film is not always the film's own: TikTok puts there the music that was used. Where a site
    has the film with its sound in one file, that one is believed. Parts of one stream (HLS, DASH) and YouTube belong together."""
    form=r.get('formats') or [];site=str(r.get('extractor_key') or r.get('extractor') or '').lower()
    if site.startswith('youtube'):return r
    loose=lambda f:f.get('vcodec')=='none' and f.get('acodec')!='none' and not f.get('manifest_url') and not re.search('m3u8|dash|mpd|ism|f4m',str(f.get('protocol') or '')+str(f.get('container') or '')+urlparse(f.get('url') or '').path)
    whole=lambda f:f.get('vcodec')!='none' and f.get('acodec')!='none' and f.get('url') and f.get('ext') not in ('mhtml','jpg','webp')
    left=[f for f in form if not loose(f)]
    if len(left)==len(form) or not any(whole(f) for f in left):return r
    music=site.startswith(('tiktok','douyin')) or any('music' in str(f.get('format_note') or f.get('format_id')).lower() for f in form if loose(f))
    if not sound and not music:return r
    track=str(r.get('track') or '').strip()
    if sound and music and job.get('pick')=='music':
        return dict(r,formats=[f for f in form if loose(f)],title=track or str(r.get('title') or '')+' (الموسيقى)',duration=None)
    # "original sound" is the film's own, so there is nothing to choose
    if sound and music and job.get('ask') and not re.search(r'original|orijinal|оригинал|الأصلي|اصلي|اصل|asli',track,re.I):
        pics=[t.get('url') for t in r.get('thumbnails') or () if t.get('url')]
        say('INFO',dict(title=r.get('title') or '',artist=artist(r),duration=r.get('duration') or 0,thumbnail=r.get('thumbnail') or (pics[-1] if pics else '')))
        offer(r.get('title'),[dict(pick='own',title=''),dict(pick='music',title=track)])
    return dict(r,formats=left,_other=None if music else form)
def several(r):
    return r.get('_type') in ('playlist','multi_video')
def offer(title,entries):
    say('LIST',dict(title=title or '',entries=entries));sys.exit(0)
def line(n,e):
    u=e.get('url') if e.get('_type') in ('url','url_transparent') else None
    if not re.match(r'https?://',u or ''):u=None
    pics=[t.get('url') for t in e.get('thumbnails') or () if t.get('url')]
    return dict({'tab':True} if e.get('ie_key')=='YoutubeTab' else {},url=u or url,item=0 if u else n,title=e.get('title') or '',length=e.get('duration') or 0,pic=e.get('thumbnail') or (pics[len(pics)//2] if pics else ''))
def save_file(y,u):
    """Whatever is not a page: a picture, a document, an archive. False for a page."""
    with y.urlopen(Request(u)) as h:
        mime=(h.headers.get('Content-Type') or '').split(';')[0].strip().lower()
        said=h.headers.get('Content-Disposition') or '';at=h.url
    if mime in ('text/html','application/xhtml+xml'):return False
    m=re.search(r"filename\*=[^']*'[^']*'([^;]+)",said,re.I) or re.search(r'filename="?([^";]+)',said,re.I)
    name=os.path.basename(unquote(m[1] if m else urlparse(at).path).strip())
    root,ext=os.path.splitext(name);ext=ext[1:].lower()
    if not re.fullmatch('[a-z0-9]{1,8}',ext):root,ext=name,(mimetypes.guess_extension(mime) or '.bin')[1:]
    if mime in ('','application/octet-stream','binary/octet-stream','application/force-download'):mime=mimetypes.guess_type('x.'+ext)[0] or 'application/octet-stream'
    # yt-dlp refuses to name files it does not know, so it gets a neutral ending first
    for l in y._pps.values():l.clear()
    y.params['fixup']='never'
    y.process_ie_result(dict(id='file',title=root,url=u,ext='unknown_video',extractor='generic',extractor_key='Generic',webpage_url=u),download=True)
    os.replace('clip.unknown_video','clip.'+ext)
    say('RESULT',dict(title=root,file='clip.'+ext,mime=mime))
    return True
PICS=('jpg','jpeg','png','webp','gif','bmp','svg','heic','avif','tif','tiff')
DOCS=('pdf','doc','docx','docm','odt','rtf','pages','xls','xlsx','xlsm','xlsb','ods','csv','tsv','numbers','ppt','pptx','pptm','pps','ppsx','odp','key','epub','mobi','azw3','djvu','fb2',
    'zip','rar','7z','tar','gz','tgz','bz2','xz','apk','xapk','exe','msi','dmg','iso','deb','jar','txt','md','json','xml','srt','vtt','ass','ics','vcf','torrent',
    'ttf','otf','woff','woff2','psd','ai','eps','indd','cdr','dwg','dxf','skp','stl','obj','3mf','step','sb3','gsp','ggb','swf','notebook','flipchart','mbz')
def ending(u):
    m=re.search(r'\.([a-z0-9]{1,8})$',urlparse(u).path.lower())
    return m[1] if m else ''
# what a page says when it hands a link out only after a while
WAITS=re.compile(r'تجهيز.{0,12}(?:ال)?رابط|(?:رابط|التحميل).{0,25}(?:خلال|بعد)\s.{0,12}(?:ثوان|ثاني)|(?:انتظر|الانتظار).{0,40}(?:ثاني|ثوان|رابط|تجهيز|معالجة)|(?:link|download).{0,25}(?:ready|available|start|begin)s?\s+in\b|please wait.{0,40}(?:second|download|link)|(?:generat|prepar)(?:e|ing).{0,16}(?:link|download)',re.I|re.S)
# written somewhere in the page, without a link that can be touched: only what a person would want of it
WRITTEN='pdf|docx?|odt|rtf|xlsx?|ods|pptx?|ppsx?|odp|epub|mobi|azw3|djvu|fb2|zip|rar|7z|apk'
waits=False
def page_files(y):
    """Every file a page links to, with the words of its link, and the pictures it shows."""
    if page:raw,at,head=seen_page().encode(),page['url'],'charset=utf-8'
    else:
        with y.urlopen(Request(url)) as h:raw,at,head=h.read(8000000),h.url,h.headers.get('Content-Type') or ''
    m=re.search(r'charset=["\']?([\w-]+)',head+' '+raw[:4000].decode('latin-1'),re.I)
    try:text=raw.decode(m[1] if m else 'utf-8','replace')
    except LookupError:text=raw.decode('utf-8','replace')
    global waits;text=re.sub(r'<!--.*?-->','',text,flags=re.S);waits=bool(WAITS.search(text));full=html.unescape(re.sub(r'\\u002[fF]','/',text).replace('\\/','/'))
    text=re.sub(r'<script\b(?![^>]*json).*?</script>|<style\b.*?</style>','',text,flags=re.S|re.I)
    clean=lambda s:re.sub(r'\s+',' ',html.unescape(re.sub(r'<[^>]*>',' ',s))).strip()
    def attr(tag,name):
        m=re.search(r'(?<![\w-])'+name+r'\s*=\s*("[^"]*"|\'[^\']*\'|[^\s>]+)',tag,re.I)
        return html.unescape(m[1].strip('"\'')).strip() if m else None
    base=next((attr(t,'href') for t in re.findall(r'<base\b[^>]*>',text,re.I)),None);base=urljoin(at,base) if base else at
    media=tuple(MEDIA_EXTENSIONS.video)+tuple(MEDIA_EXTENSIONS.audio);found={}
    def put(u,title,ext=None):
        u=quote(urljoin(base,u).split('#')[0],safe="%/:=&?~+!$,;'@()*[]|")
        if not u.startswith('http'):return
        ext=ext or ending(u)
        if ext not in DOCS and ext not in PICS and ext not in media:return
        ext={'jpeg':'jpg','tiff':'tif'}.get(ext,ext);name=os.path.splitext(unquote(os.path.basename(urlparse(u).path)))[0].replace('_',' ').strip()
        # «تحميل» says nothing: the file's own name is better
        if len(title)<4 or re.fullmatch(r'(?:اضغط هنا|للتحميل|تحميل|تنزيل|حمل|من هنا|هنا|الملف|عرض|ملف|رابط|مباشر|download|click|here|view|open|file|link|pdf|docx?|pptx?|xlsx?|zip|[\W\d_]|\s)+',title,re.I):title=name or title
        old=found.get(u)
        if not old or old['title']==name and title!=name:found[u]=dict(url=u,item=0,title=title[:160],length=0,pic=u if ext in PICS and ext!='svg' else '',file=True,ext=ext)
    for tag,inner in re.findall(r'(<a\b[^>]*>)(.*?)(?=</a>|<a\b|$)',text,re.S|re.I):
        u=attr(tag,'href')
        if not u or re.match(r'(?:javascript|mailto|tel|data):',u,re.I):continue
        asked=attr(tag,'download');ext=ending(urljoin(base,u))
        if ext not in DOCS+PICS+media:
            # a script that hands the file out: its name is in the query, or in «download»
            q=re.search(r'\.('+'|'.join(DOCS)+r')(?:$|[&;])',unquote(urlparse(u).query),re.I);ext=q[1].lower() if q else ending('http://x/'+asked) if asked else ''
        if ext:put(u,clean(inner) or attr(tag,'title') or '',ext)
    for tag in re.findall(r'<(?:iframe|embed|object|source|audio|video)\b[^>]*>',text,re.I):
        u=attr(tag,'src') or attr(tag,'data')
        if u and not u.startswith('data:'):
            inside=re.search(r'[?&](?:file|url|src)=([^&]+)',u);put(unquote(inside[1]) if inside and ending(unquote(inside[1])) else u,attr(tag,'title') or '')
    for tag in re.findall(r'<img\b[^>]*>',text,re.I):
        u=next((x for x in (attr(tag,k) for k in ('data-src','data-original','data-lazy-src','src')) if x and not x.startswith('data:')),None)
        try:tiny=any(0<int(re.sub(r'\D','',attr(tag,k) or '') or 0)<80 for k in ('width','height'))
        except ValueError:tiny=False
        if u and not tiny and ending(urljoin(base,u))!='svg':put(u,attr(tag,'alt') or '')
    t=re.search(r'<title[^>]*>([^<]*)',text,re.I)
    # a button of the page's own script, or one that counts down first: the address is often there from the beginning
    had=set(found)
    for m in re.finditer(r'''https?://[^\s"'<>\\`]+?\.(?:'''+WRITTEN+r''')(?=["'\s<>\\`?#]|$)(?:\?[^\s"'<>\\`]*)?|(?<=["'`])(?:\.{0,2}/)?[\w%./ \u0600-\u06ff-]+\.(?:'''+WRITTEN+r''')(?:\?[^\s"'<>\\`]*)?(?=["'`])''',full,re.I):put(m[0],'')
    new=[u for u in found if u not in had]
    if t and len(new)==1 and all(found[u]['ext'] in PICS for u in had):found[new[0]]['title']=html.unescape(t[1]).strip()[:160] or found[new[0]]['title']
    # what was put there to be taken first, the pictures of the page last
    return html.unescape(t[1]).strip() if t else '',sorted(found.values(),key=lambda e:e['ext'] in PICS)[:300]
def pictures(y):
    """The pictures a page itself shows when it is shared."""
    with y.urlopen(Request(url)) as h:page,at=h.read(1500000).decode('utf-8','replace'),h.url
    out=[]
    for tag in re.findall(r'<meta\b[^>]*>',page,re.I):
        if re.search(r'["\'](?:og:image(?::(?:secure_)?url)?|twitter:image(?::src)?)["\']',tag,re.I):
            m=re.search(r'content\s*=\s*("[^"]*"|\'[^\']*\')',tag,re.I)
            u=urljoin(at,html.unescape(m[1][1:-1])) if m else ''
            if u.startswith('http') and u not in out:out.append(u)
    t=re.search(r'<title[^>]*>([^<]*)',page,re.I)
    return html.unescape(t[1]).strip() if t else '',out[:20]
LONG=dict(ara='ar',arb='ar',eng='en',fra='fr',fre='fr',deu='de',ger='de',tur='tr',spa='es',urd='ur',fas='fa',per='fa',ind='id',msa='ms',may='ms',rus='ru',ita='it',por='pt',nld='nl',dut='nl',jpn='ja',kor='ko',zho='zh',chi='zh',cmn='zh',hin='hi')
def tongue(k):
    k=re.split('[-_]',k)[0].lower();return LONG.get(k,k)
def by_machine(d,lang):
    """TikTok calls them all subtitles, though it is the machine that writes them."""
    return lang not in (d.get('subtitles') or {}) or str(d.get('extractor_key') or d.get('extractor')).lower().startswith('tiktok')
def lines(path):
    """What is said, as [from, to, words] in thousandths. Automatic captions repeat each line while it rolls up: said once."""
    def ms(t):
        p=[float(x) for x in t.replace(',','.').split(':')];return int(round(sum(x*60**i for i,x in enumerate(reversed(p)))*1000))
    out=[];last=[]
    for block in re.split(r'\n\n+',open(path,encoding='utf-8-sig',errors='replace').read().replace('\r\n','\n')):
        m=re.search(r'((?:\d+:)?\d+:\d+[.,]\d+)\s*-->\s*((?:\d+:)?\d+:\d+[.,]\d+)[^\n]*\n(.*)',block,re.S)
        if not m:continue
        a,z=ms(m[1]),ms(m[2]);said=[re.sub(r'\s+',' ',html.unescape(re.sub(r'<[^>]*>|\{[^}]*\}','',l))).strip() for l in m[3].split('\n')]
        said=[l for l in said if l];new=[l for l in said if l not in last]
        said=[l for l in said if '#xywh=' not in l];new=[l for l in new if l in said]
        if said:last=said
        if new:out.append([a,max(z,a+400),' '.join(new)])
        elif out and said:out[-1][1]=max(out[-1][1],z)
    for x,y in zip(out,out[1:]):x[1]=max(x[0]+200,min(x[1],y[0]))
    return out
WORDS=('.vtt','.srt','.ttml','.dfxp','.tt','.lrc','.json','.ass','.ssa','.scc','.smi','.sami')
def read_words(f,length):
    """Whatever form a site writes its words in."""
    kind=os.path.splitext(f)[1].lower()
    try:
        if kind=='.json':return json_words(json.load(open(f,encoding='utf-8-sig')),length)
        if kind=='.lrc':
            at=[]
            for l in open(f,encoding='utf-8-sig',errors='replace'):
                t=re.sub(r'\[[^\]]*\]|<[\d:.]+>','',l).strip()
                at+=[[int((int(m[0])*60+float(m[1]))*1000),t] for m in re.findall(r'\[(\d+):(\d+(?:\.\d+)?)\]',l)]
            at.sort();ends=[x[0] for x in at[1:]]+[int((length or 0)*1000)]
            return [[x[0],max(x[0]+400,min(z,x[0]+10000)),x[1]] for x,z in zip(at,ends) if x[1]]
        if kind in ('.ttml','.dfxp','.tt'):
            with open(f,'rb') as i,open('words.srt','w',encoding='utf-8') as o:o.write(dfxp2srt(i.read()))
            f='words.srt'
        elif kind not in ('.vtt','.srt'):
            subprocess.run([bin+'/libffmpeg.so','-y','-nostdin','-loglevel','error','-i',f,'words.srt'],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL);f='words.srt'
        return lines(f)
    except Exception:return []
def json_words(o,length):
    """Every site has its own names for the same three things: what is said, from when, to when."""
    pick=lambda x,*ks:next((x[k] for k in ks if isinstance(x.get(k),(int,float,str)) and x[k]!=''),None)
    best=[]
    def look(o):
        nonlocal best
        if isinstance(o,dict):
            for v in o.values():look(v)
        elif isinstance(o,list):
            got=[]
            for x in o:
                if not isinstance(x,dict):continue
                t=pick(x,'text','content','body','caption','line','words');a=pick(x,'start_time','startTime','startMs','start','from','begin','offset');z=pick(x,'end_time','endTime','endMs','end','to')
                try:a=float(a);z=float(z) if z is not None else a+float(pick(x,'duration','dur') or 0)
                except (TypeError,ValueError):continue
                if isinstance(t,str) and t.strip():got.append([a,z,re.sub(r'\s+',' ',html.unescape(re.sub(r'<[^>]*>','',t))).strip()])
            if len(got)>len(best):best=got
            for x in o:look(x)
    look(o)
    if not best:return []
    last=max(z for _,z,_ in best);whole=all(a==int(a) and z==int(z) for a,z,_ in best)
    unit=1 if last>(length*20 if length else 20000 if whole else 1e9) else 1000
    return [[int(a*unit),int(max(z*unit,a*unit+400)),t] for a,z,t in sorted(best)]
def caught():
    """The words that the browser itself was given while the page was open."""
    out={}
    for u in page.get('media') or []:
        m=re.search(r'\.(vtt|srt|ttml|dfxp|ass|lrc)$',urlparse(u).path.lower())
        if not m or re.search(r'thumb|sprite|storyboard|preview|chapter',u,re.I):continue
        l=re.search(r'(?:[/._=-])('+'|'.join([*NAMES,*LONG])+r')(?:[-_][a-z]{2,4})?(?=[/._&-]|$)',urlparse(u).path.lower()+'?'+urlparse(u).query.lower())
        out.setdefault(l[1] if l else 'und',[]).append(dict(url=u,ext=m[1]))
    # a page that sends its words in many small pieces is not read this way
    return out if sum(map(len,out.values()))<=12 else {}
def keep_words(d,lang):
    found=sorted(f for f in glob.glob('clip.*') if f.lower().endswith(WORDS))
    said=read_words(found[0],d.get('duration')) if found else []
    if not said:return ''
    with open('words.json','w',encoding='utf-8') as f:
        json.dump(dict(title=d.get('title') or '',lang=lang,auto=by_machine(d,lang),lines=said),f,ensure_ascii=False)
    return 'words.json'
NAMES=dict(ar='العربية',en='الإنجليزية',fr='الفرنسية',de='الألمانية',tr='التركية',es='الإسبانية',ur='الأردية',fa='الفارسية',id='الإندونيسية',ms='الملايوية',ru='الروسية',it='الإيطالية',pt='البرتغالية',nl='الهولندية',ja='اليابانية',ko='الكورية',zh='الصينية',hi='الهندية',und='النص')
def words(y,r,extra):
    """Only what is said, without the video: first which language, then that one."""
    y.params['ignore_no_formats_error']=True
    if page and not r.get('subtitles') and not r.get('automatic_captions'):r=dict(r,subtitles=caught())
    d=y.process_ie_result(copy.deepcopy(r),download=False,extra_info=extra) or {}
    own=[k for k in d.get('subtitles') or {} if k not in ('live_chat','danmaku','rechat')];auto=list(d.get('automatic_captions') or {})
    spoken=[k for k in auto if k.endswith('-orig')];lang=job.get('lang')
    offered=own+[k for k in dict.fromkeys([k for k in auto if tongue(k)=='ar'][:1]+spoken[:1]+[k for k in auto if k=='en']) if k not in own]
    offered.sort(key=lambda k:(tongue(k)!='ar',k not in own,tongue(k)!='en'))
    if lang=='best':lang=subtitles(d) or (offered or [None])[0]
    say('INFO',dict(title=d.get('title') or '',artist=artist(d),duration=d.get('duration') or 0,thumbnail=d.get('thumbnail') or ''))
    if not offered:fail('words')
    if not lang:
        name=lambda k:NAMES.get(tongue(k)) or ((d.get('subtitles') or {}).get(k) or auto and d['automatic_captions'].get(k) or [{}])[0].get('name') or k
        say('LIST',dict(title=d.get('title') or '',entries=[dict(words=True,lang=k,title=name(k),auto=k not in own or by_machine(d,k),length=d.get('duration') or 0,pic=d.get('thumbnail') or '') for k in offered[:12]]));return
    y.params.update(skip_download=True,writesubtitles=True,writeautomaticsub=True,subtitleslangs=['^'+re.escape(lang)+'$'],subtitlesformat='vtt/srt/ttml/dfxp/ass/lrc/best')
    for l in y._pps.values():l.clear()
    y.process_ie_result(copy.deepcopy(r),download=True,extra_info=extra)
    if not keep_words(d,lang):fail('words')
    say('RESULT',dict(title=d.get('title') or '',words='words.json',lang=lang))
def subtitles(d):
    """Arabic first, written before automatic; else what is written; else the automatic one in the video's own language."""
    own=[k for k in d.get('subtitles') or {} if k not in ('live_chat','danmaku','rechat')];auto=list(d.get('automatic_captions') or {})
    for keys,want in ((own,'ar'),(auto,'ar'),(own,'en'),(own,'')):
        for k in keys:
            if not want or tongue(k)==want:return k
    return next((k for k in auto if k.endswith('-orig')),None)
def save(y,r,extra=None):
    lang=None
    if job.get('subs') and not sound:
        lang=subtitles(y.process_ie_result(copy.deepcopy(r),download=False,extra_info=extra) or {})
    if lang:
        y.params.update(writesubtitles=True,writeautomaticsub=True,subtitleslangs=['^'+re.escape(lang)+'$'],subtitlesformat='vtt/srt/ttml/dfxp/ass/lrc/best')
        y.add_post_processor(FFmpegEmbedSubtitlePP(y,already_have_subtitle=True)) # keeps the file, for the player
        try:return y.process_ie_result(copy.deepcopy(r),download=True,extra_info=extra),lang
        except Exception as e:
            # the video matters more than its subtitles
            if 'subtitle' not in str(e).lower():raise
            y.params.update(writesubtitles=False,writeautomaticsub=False);files.clear()
            for l in y._pps.values():l.clear()
    else:y.params.update(writesubtitles=False,writeautomaticsub=False)
    return y.process_ie_result(r,download=True,extra_info=extra),None
refused=lambda e:re.search(r'http error 40[34]',str(e),re.I)
# refused for the way we speak, perhaps: the second time a browser speaks
walled=lambda e:re.search(r'http error (?:40[1369]|412|429|5\d\d)|fingerprint|impersonat|captcha|cloudflare|not a bot|remote end closed|ssl|handshake',str(e),re.I)
last=reached=used=False
def fetch(y,r,extra=None):
    """The best form of it; when the site refuses that one, the next. In the end the phone itself may ask."""
    global reached
    r=own_sound(r);other=r.pop('_other',None);reached=True;error=None;whole=r
    for turn in range(3):
        try:return save(y,copy.deepcopy(r),extra)
        except Exception as e:
            # the film turned out to be mute: then the sound beside it, if it is not just music
            if other and kind(e)=='mute':r=dict(r,formats=other);other=None;continue
            if not refused(e):raise error or e
            error=error or e
        for l in y._pps.values():
            l[:]=[p for p in l if type(p).__name__=='FFmpegExtractAudioPP']
        files.clear()
        for f in glob.glob('clip.*'):os.remove(f)
        if not r.get('formats'):break
        try:d=y.process_ie_result(copy.deepcopy(r),download=False,extra_info=extra)
        except Exception:break
        used={f.get('url') for f in d.get('requested_formats') or [d]};left=[f for f in r['formats'] if f.get('url') not in used]
        if not left:break
        if turn<2:r=dict(r,formats=left)
    if last or page:
        old=y.format_selector
        y.format_selector=y.build_format_selector('ba[protocol^=http]/b[protocol^=http]' if sound else 'b[protocol^=http]')
        try:d=y.process_ie_result(copy.deepcopy(whole),download=False,extra_info=extra)
        except Exception:raise error
        finally:y.format_selector=old
        direct(y,d,error)
    raise error
# «look»: what a link has, for the window that asks what is wanted. Only what is certain is said not to be there. What was read is kept
# in look.json, so that the download that follows does not read it again.
HEARD=re.compile(r'bandcamp|soundcloud|mixcloud|audiomack|audius|applepodcasts|spreaker|podcast|anghami|hearthis|audioboom|freesound',re.I)
def keep_look(y,**d):
    try:text=json.dumps(dict(d,url=url,time=time.time(),cookies=[vars(c) for c in y.cookiejar]))
    except (TypeError,ValueError):return # something in it that can not be written down: it is read again
    with open('look.json','w',encoding='utf-8') as f:f.write(text)
def told(y):
    """What the window had read a moment ago, or None. Once only."""
    try:
        with open('look.json',encoding='utf-8') as f:d=json.load(f)
        os.remove('look.json')
        if quality in ('text','files') or page or item or job.get('subs') or job.get('file') or d['url']!=url or not 0<=time.time()-d['time']<1800:return None
        from http.cookiejar import Cookie
        for c in d['cookies']:rest=c.pop('_rest',{});y.cookiejar.set_cookie(Cookie(**c,rest=rest))
        return d
    except (OSError,ValueError,KeyError,TypeError):return None
def pic(r):
    l=[t.get('url') for t in r.get('thumbnails') or () if t.get('url')]
    return r.get('thumbnail') or (l[-1] if l else '')
def not_page(y):
    """A link that is a file by itself is told with its name and size."""
    with y.urlopen(Request(url)) as h:
        mime=(h.headers.get('Content-Type') or '').split(';')[0].strip().lower();size=int(h.headers.get('Content-Length') or 0);said=h.headers.get('Content-Disposition') or '';at=h.url
    if mime in ('text/html','application/xhtml+xml',''):return False
    m=re.search(r"filename\*=[^']*'[^']*'([^;]+)",said,re.I) or re.search(r'filename="?([^";]+)',said,re.I)
    say('LOOK',dict(type='file',title=os.path.basename(unquote(m[1] if m else urlparse(at).path)).strip(),size=size,no=['video','audio','text']));return True
def heard_only(r):
    form=r.get('formats') or []
    return bool(HEARD.search(str(r.get('extractor_key') or r.get('ie_key') or r.get('extractor') or ''))) or bool(form) and all(f.get('vcodec')=='none' or f.get('ext') in MEDIA_EXTENSIONS.audio for f in form)
def look(y):
    try:r=open_page(y,url)
    except Exception as e:
        k=kind(e)
        if k!='link':raise
        if not_page(y):return
        title,found=page_files(y);docs=[e for e in found if e['ext'] not in PICS]
        return say('LOOK',dict(type='page',title=title,count=len(docs)))
    if several(r):
        first=list(islice(r['entries'],101));found=[(n,e) for n,e in enumerate(first,1) if e]
        heard=heard_only(r) or bool(found) and all(heard_only(e) for _,e in found)
        if len(first)<101 and len(found)>1:keep_look(y,title=r.get('title') or '',list=[line(n,e) for n,e in found])
        p=pic(r) or next((pic(e) for _,e in found if pic(e)),'')
        return say('LOOK',dict(type='list',title=r.get('title') or '',pic=p,count=min(100,len(found)),more=len(first)>100,heard=heard,no=['video','text'] if heard else []))
    form=r.get('formats') or ([r] if r.get('url') else [])
    if r.get('direct') and r.get('url') and r.get('ext') not in MEDIA_EXTENSIONS.video+MEDIA_EXTENSIONS.audio:
        if not_page(y):return
    seen=[f for f in form if f.get('vcodec')!='none' and f.get('ext') not in MEDIA_EXTENSIONS.audio and f.get('ext')!='mhtml' and f.get('url')]
    heard=bool(form) and not seen # a film without sound is not put out: sites are often wrong about that
    high=max((min(f['width'],f['height']) if f.get('width') and f.get('height') else f.get('height') or 0 for f in seen),default=0)
    if not r.get('is_live') and (form or r.get('_type')):keep_look(y,info=r)
    say('LOOK',dict(type='audio' if heard else 'video',title=r.get('title') or '',pic=pic(r),length=r.get('duration') or 0,high=high,live=bool(r.get('is_live')),no=['video'] if heard else []))
def news(y):
    """For what the person follows: the first of a channel, all of a list (the new ones may be at its end). The parts of a channel are opened."""
    r=open_page(y,url)
    if not several(r):fail('link')
    out=[];many=500 if re.search(r'[?&]list=|/playlists?[/?]|/sets/|/album/|/showcase/',url) else 60
    for n,e in enumerate(islice(r['entries'],many),1):
        if not e:continue
        if e.get('ie_key')!='YoutubeTab':out.append(line(n,e));continue
        try:t=open_page(y,e['url'])
        except Exception:continue # a part without anything in it
        if several(t):out+=[line(0,x) for x in islice(t['entries'],30) if x and x.get('ie_key')!='YoutubeTab']
    say('LOOK',dict(type='news',title=r.get('title') or '',entries=out))
def main(y):
    if quality=='look':return look(y)
    if quality=='news':return news(y)
    if quality=='files' and not job.get('file'):
        if not page and save_file(y,url):return
        title,found=page_files(y)
        if waits and all(e['ext'] in PICS for e in found):fail('wait')
        if not found:fail('files')
        offer(title,found)
    if job.get('file'):
        if not save_file(y,url):fail('link')
        return
    global used
    had=told(y) if not last else None;used=bool(had)
    if had and had.get('list'):offer(had['title'],had['list'])
    r=had and had.get('info') or open_page(y,url);extra=None
    if had:say('LOG','as the window had read it')
    if several(r):
        top=r;extra={k:r.get(k) for k in ('webpage_url','extractor','extractor_key') if r.get(k)}
        if item:
            r=next(islice(r['entries'],item-1,None),None)
        else:
            found=[(n,e) for n,e in enumerate(islice(r['entries'],200),1) if e]
            if len(found)>1:offer(top.get('title'),[line(n,e) for n,e in found])
            r=found[0][1] if found else None
        if not r:fail('link')
        if r.get('_type')=='url':r,extra=open_page(y,r['url']),None
    if r.get('is_live'):fail('live')
    if quality=='text':return words(y,r,extra)
    if r.get('direct') and r.get('url') and r.get('ext') not in MEDIA_EXTENSIONS.video+MEDIA_EXTENSIONS.audio and save_file(y,r['url']):return
    d,lang=fetch(y,r,extra)
    if d and 'entries' in d:d=next(iter(d['entries']),None)
    if not d:fail('link')
    if d.get('is_live'):fail('live')
    say('RESULT',dict(title=d.get('title') or '',chapters=chapters(d),subs=lang or '',words=keep_words(d,lang) if lang else ''))
def artist(d):
    """Who a song or a film is by, as the site says it."""
    many=d.get('artists') or d.get('creators') or []
    return re.sub(r'\s+',' ',str(d.get('artist') or ', '.join(map(str,many)) or d.get('uploader') or d.get('channel') or '')).strip()[:200]
CHAPTERS_KEEP=200
def chapters(d):
    """What its owner divided it into: [second, name] each; one alone is no division."""
    out=[]
    for c in d.get('chapters') or []:
        name=re.sub(r'\s+',' ',str(c.get('title') or '')).strip()
        if name and isinstance(c.get('start_time'),(int,float)):out.append([max(0,int(c['start_time'])),name[:120]])
    out.sort(key=lambda c:c[0])
    return out[:CHAPTERS_KEEP] if len(out)>1 else []
def attempt():
    global url
    files.clear()
    with YoutubeDL(copy.copy(opts)) as y:
        global ydl;ydl=y;sign(y)
        if page:use_page(y)
        try:return main(y)
        except Exception as e:
            error=e
        # the films the browser itself asked for, when the page is not known to the engine
        if page and quality not in ('text','files') and not item:
            media=sorted([u for u in page.get('media') or [] if not re.search(r'\.(?:vtt|srt|ttml|dfxp|ass|lrc)$',urlparse(u).path.lower())],key=lambda u:not re.search(r'\.m3u8|\.mpd',u))
            for u in media[:4]:
                try:
                    r=open_page(y,u);t=re.search(r'<title[^>]*>([^<]*)',seen_page(),re.I)
                    if t and t[1].strip():r['title']=html.unescape(t[1]).strip()
                    if r.get('is_live'):fail('live')
                    d,_=fetch(y,r)
                    return say('RESULT',dict(title=(d or {}).get('title') or '',subs='',words=''))
                except Exception:files.clear()
        if page and quality=='text' and not item and kind(error) in ('link','other') and caught():
            t=re.search(r'<title[^>]*>([^<]*)',seen_page(),re.I)
            return words(y,dict(id='page',title=html.unescape(t[1]).strip() if t else '',webpage_url=url,extractor='generic',extractor_key='Generic',formats=[]),None)
        if quality in ('text','look','news') or kind(error)!='link' or item or job.get('file'):raise error
        if not page and save_file(y,url):sys.exit(0)
        title,found=([],[]) if sound or page else pictures(y)
        found=[dict(url=u,item=0,title='',length=0,pic=u,file=True,ext='jpg') for u in found]
        if not sound:
            name,more=page_files(y);title=title or name
            # nothing to watch, but maybe something to read; the pictures only when the page has nothing else
            docs=[e for e in more if e['ext'] not in PICS]
            found=docs or found
        if not found:
            if waits and not sound:fail('wait')
            raise error
        offer(title,found)
turns=[False,True]
for last in turns:
    try:attempt();break
    except KeyboardInterrupt:sys.exit(130)
    except Exception as e:
        # a file that is refused is not a video that was deleted
        # what the window had read is no longer true: read again, as if nothing had been
        if used:used=False;reached=False;turns.insert(1,False);continue
        k=kind(e)
        if reached and k=='gone' and refused(e):k='other'
        if as_browser and not last and not page and walled(e) and k in ('other','login','net','gone'):
            opts['impersonate']=ImpersonateTarget('chrome');say('LOG','as a browser');continue
        if quality in ('look','news'):fail(k,e)
        # sites that answer oddly once often answer rightly the second time
        if not last and k=='other' and not page:time.sleep(1.5);continue
        fail(k,e)
