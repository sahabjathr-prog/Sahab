import json,re,signal,sys
from yt_dlp import YoutubeDL
from yt_dlp.utils import GeoRestrictedError,UnsupportedError
# Speaks with Engine.java. After changing this file raise REVISION in tools/fetch_engine.py; after changing the way
# they speak raise "protocol" there and in Engine.java too.
bin,mode,quality,url,parts=sys.argv[1:]
workers=int(parts) if parts in ("1","2","4","8") else 4
# "Cancel" in the app: yt-dlp then closes its connections and FFmpeg by itself.
def stop(*_):
    signal.signal(signal.SIGTERM,signal.SIG_IGN)
    raise KeyboardInterrupt
signal.signal(signal.SIGTERM,stop)
files=[]
def say(word,d):
    print(word+' '+json.dumps(d),flush=True)
def progress(d):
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
    if d['status']=='started' and d.get('postprocessor') in ('Merger','ExtractAudio'):print('MERGE',flush=True)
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
res='res' if quality=='best' else 'res:360' if sound else f'res:{int(quality)}'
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
try:
    with YoutubeDL(opts) as y:
        d=y.extract_info(url,download=mode=='save')
        if d and 'entries' in d:d=next(iter(d['entries']),None)
        if not d:fail('link')
        if d.get('is_live'):fail('live')
        say('RESULT',dict(title=d.get('title') or ''))
except KeyboardInterrupt:sys.exit(130)
except Exception as e:fail(kind(e))
