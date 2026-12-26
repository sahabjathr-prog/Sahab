import copy,glob,html,json,mimetypes,os,re,signal,sys
from itertools import islice
from urllib.parse import unquote,urljoin,urlparse
from yt_dlp import YoutubeDL
from yt_dlp.networking import Request
from yt_dlp.postprocessor import FFmpegEmbedSubtitlePP
from yt_dlp.utils import GeoRestrictedError,UnsupportedError,MEDIA_EXTENSIONS
# Speaks with Engine.java. After changing this file raise REVISION in tools/fetch_engine.py; after changing the way
# they speak raise "protocol" there and in Engine.java too.
# url, quality (best, a number, audio), parts; item = which one of a page with several; file = save it as it is; subs = with subtitles
job=json.loads(sys.argv[1])
bin,quality,url,item=job['bin'],job['quality'],job['url'],job.get('item') or 0
workers=job.get('parts') or 4
# "Cancel" in the app: yt-dlp then closes its connections and FFmpeg by itself.
def stop(*_):
    signal.signal(signal.SIGTERM,signal.SIG_IGN)
    raise KeyboardInterrupt
signal.signal(signal.SIGTERM,stop)
files=[]
def say(word,d):
    print(word+' '+json.dumps(d),flush=True)
def progress(d):
    if (d.get('filename') or '').endswith(('.vtt','.srt','.ass','.ttml','.json3')):return
    i=d.get('info_dict') or {}
    if not files:say('INFO',dict(title=i.get('title') or '',duration=i.get('duration') or 0,thumbnail=i.get('thumbnail') or ''))
    if d.get('filename') not in files:files.append(d.get('filename'))
    if d['status']!='downloading':return
    total=d.get('total_bytes') or d.get('total_bytes_estimate') or 0
    n=d.get('downloaded_bytes') or 0
    part=min(1,n/total) if total else -1
    # picture and sound come as two files: the picture is most of the way, so the number never goes back
    if part>=0 and i.get('vcodec')!='none' and i.get('acodec')=='none':part*=.92
    elif part>=0 and i.get('vcodec')=='none' and len(files)>1:part=.92+part*.08
    print(f'PROGRESS {int(part*100) if part>=0 else -1} {int(n)} {int(total)}',flush=True)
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
res='res' if quality in ('best','text') else 'res:360' if sound else f'res:{int(quality)}'
opts=dict(concurrent_fragment_downloads=workers,skip_unavailable_fragments=False,noprogress=True,noplaylist=True,playlistend=1,quiet=True,no_warnings=True,socket_timeout=25,retries=3,fragment_retries=5,continuedl=True,
    js_runtimes={'quickjs':{'path':bin+'/libqjs.so'}},ffmpeg_location=bin+'/libffmpeg.so',
    format='bv*+ba/b/bv',format_sort=[res,'ext:mp4:m4a'],merge_output_format='mp4/mkv',
    match_filter=lambda d,**kw:'live' if d.get('is_live') else None,
    outtmpl='clip.%(ext)s',progress_hooks=[progress],postprocessor_hooks=[after])
def fail(k):
    print('FAIL '+k,flush=True);sys.exit(1)
# Only the sound: AAC as it is when the site has it (nothing lost, no work for the phone), else turned into it.
if sound:
    opts.update(format='ba[acodec^=mp4a]/ba/b',postprocessors=[dict(key='FFmpegExtractAudio',preferredcodec='m4a',preferredquality='160')])
    opts.pop('merge_output_format')
def open_page(y,u):
    r=y.extract_info(u,download=False,process=False)
    while r and r.get('_type')=='url':r=y.extract_info(r['url'],ie_key=r.get('ie_key'),download=False,process=False)
    if not r:fail('link')
    return r
def several(r):
    return r.get('_type') in ('playlist','multi_video')
def offer(title,entries):
    say('LIST',dict(title=title or '',entries=entries));sys.exit(0)
def line(n,e):
    u=e.get('url') if e.get('_type') in ('url','url_transparent') else None
    if not re.match(r'https?://',u or ''):u=None
    pics=[t.get('url') for t in e.get('thumbnails') or () if t.get('url')]
    return dict(url=u or url,item=0 if u else n,title=e.get('title') or '',length=e.get('duration') or 0,pic=e.get('thumbnail') or (pics[len(pics)//2] if pics else ''))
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
        if said:last=said
        if new:out.append([a,max(z,a+400),' '.join(new)])
        elif out and said:out[-1][1]=max(out[-1][1],z)
    for x,y in zip(out,out[1:]):x[1]=max(x[0]+200,min(x[1],y[0]))
    return out
def keep_words(d,lang):
    found=sorted(f for f in glob.glob('clip.*') if f.endswith(('.vtt','.srt')))
    said=lines(found[0]) if found else []
    if not said:return ''
    with open('words.json','w',encoding='utf-8') as f:
        json.dump(dict(title=d.get('title') or '',lang=lang,auto=lang not in (d.get('subtitles') or {}),lines=said),f,ensure_ascii=False)
    return 'words.json'
NAMES=dict(ar='العربية',en='الإنجليزية',fr='الفرنسية',de='الألمانية',tr='التركية',es='الإسبانية',ur='الأردية',fa='الفارسية',id='الإندونيسية',ms='الملايوية',ru='الروسية',it='الإيطالية',pt='البرتغالية',nl='الهولندية',ja='اليابانية',ko='الكورية',zh='الصينية',hi='الهندية')
def words(y,r,extra):
    """Only what is said, without the video: first which language, then that one."""
    y.params['ignore_no_formats_error']=True
    d=y.process_ie_result(copy.deepcopy(r),download=False,extra_info=extra) or {}
    own=[k for k in d.get('subtitles') or {} if k not in ('live_chat','danmaku','rechat')];auto=list(d.get('automatic_captions') or {})
    spoken=[k for k in auto if k.endswith('-orig')];lang=job.get('lang')
    offered=own+[k for k in dict.fromkeys([k for k in auto if k.split('-')[0]=='ar'][:1]+spoken[:1]+[k for k in auto if k=='en']) if k not in own]
    offered.sort(key=lambda k:(k.split('-')[0]!='ar',k not in own,k.split('-')[0]!='en'))
    if not offered:fail('words')
    if lang=='best':lang=subtitles(d) or offered[0]
    say('INFO',dict(title=d.get('title') or '',duration=d.get('duration') or 0,thumbnail=d.get('thumbnail') or ''))
    if not lang:
        name=lambda k:NAMES.get(k.split('-')[0]) or ((d.get('subtitles') or {}).get(k) or auto and d['automatic_captions'].get(k) or [{}])[0].get('name') or k
        say('LIST',dict(title=d.get('title') or '',entries=[dict(words=True,lang=k,title=name(k),auto=k not in own,length=d.get('duration') or 0,pic=d.get('thumbnail') or '') for k in offered[:12]]));return
    y.params.update(skip_download=True,writesubtitles=True,writeautomaticsub=True,subtitleslangs=['^'+re.escape(lang)+'$'],subtitlesformat='vtt/srt/best')
    for l in y._pps.values():l.clear()
    y.process_ie_result(copy.deepcopy(r),download=True,extra_info=extra)
    if not keep_words(d,lang):fail('words')
    say('RESULT',dict(title=d.get('title') or '',words='words.json',lang=lang))
def subtitles(d):
    """Arabic first, written before automatic; else what is written; else the automatic one in the video's own language."""
    own=[k for k in d.get('subtitles') or {} if k not in ('live_chat','danmaku','rechat')];auto=list(d.get('automatic_captions') or {})
    for keys,want in ((own,'ar'),(auto,'ar'),(own,'en'),(own,'')):
        for k in keys:
            if k.lower().startswith(want):return k
    return next((k for k in auto if k.endswith('-orig')),None)
def save(y,r,extra=None):
    lang=None
    if job.get('subs') and not sound:
        lang=subtitles(y.process_ie_result(copy.deepcopy(r),download=False,extra_info=extra) or {})
    if lang:
        y.params.update(writesubtitles=True,writeautomaticsub=True,subtitleslangs=['^'+re.escape(lang)+'$'],subtitlesformat='vtt/srt/best')
        y.add_post_processor(FFmpegEmbedSubtitlePP(y,already_have_subtitle=True)) # keeps the file, for the player
        try:return y.process_ie_result(copy.deepcopy(r),download=True,extra_info=extra),lang
        except Exception as e:
            # the video matters more than its subtitles
            if 'subtitle' not in str(e).lower():raise
            y.params.update(writesubtitles=False,writeautomaticsub=False);files.clear()
            for l in y._pps.values():l.clear()
    return y.process_ie_result(r,download=True,extra_info=extra),None
def main(y):
    if job.get('file'):
        if not save_file(y,url):fail('link')
        return
    r=open_page(y,url);extra=None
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
    d,lang=save(y,r,extra)
    if d and 'entries' in d:d=next(iter(d['entries']),None)
    if not d:fail('link')
    if d.get('is_live'):fail('live')
    say('RESULT',dict(title=d.get('title') or '',subs=lang or '',words=keep_words(d,lang) if lang else ''))
try:
    with YoutubeDL(opts) as y:
        try:main(y)
        except Exception as e:
            if quality=='text' or kind(e)!='link' or item or job.get('file'):raise
            if save_file(y,url):sys.exit(0)
            title,found=([],[]) if sound else pictures(y)
            if not found:raise
            offer(title,[dict(url=u,item=0,title='',length=0,pic=u,file=True) for u in found])
except KeyboardInterrupt:sys.exit(130)
except Exception as e:fail(kind(e))
