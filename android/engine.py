import json,re,signal,sys
from yt_dlp import YoutubeDL
from yt_dlp.utils import GeoRestrictedError,UnsupportedError
bin,mode,h,url,parts=sys.argv[1:]
workers=int(parts) if parts in ("1","2","4","8") else 4
# "Cancel" in the app: yt-dlp then closes its connections and FFmpeg by itself.
def stop(*_):
    signal.signal(signal.SIGTERM,signal.SIG_IGN)
    raise KeyboardInterrupt
signal.signal(signal.SIGTERM,stop)
def progress(d):
    if d['status']=='downloading':
        total=d.get('total_bytes') or d.get('total_bytes_estimate')
        n=d.get('downloaded_bytes',0)
        print('PROGRESS '+(f'{min(100,int(n*100/total))}%' if total else f'{n/1048576:.1f} MB'),flush=True)
# The words of Work.why() in the app; the first one that fits.
KINDS=(('space',r'no space left|errno 28'),
    ('geo',r'your country|your location|geo.?restrict|not available in your'),
    ('drm',r'\bdrm\b'),
    ('login',r'log ?in|sign ?in|private|members.only|subscriber|cookies|confirm your age|age.restrict|account'),
    ('net',r'timed out|timeout|resolve|no address associated|unreachable|connection (?:reset|refused|aborted)|urlopen error|network is|temporary failure|remote end closed|incompleteread'),
    ('gone',r'unavailable|not available|removed|deleted|does not exist|no longer|http error 4(?:04|10)'),
    ('link',r'unsupported url|no video|no media|not a valid url|requested format'))
def kind(e):
    text=str(e)
    for x in (e,*(getattr(e,'exc_info',None) or ())):
        if isinstance(x,GeoRestrictedError):return 'geo'
        if isinstance(x,UnsupportedError):return 'link'
    text=text.lower().replace(url.lower(),'')
    return next((k for k,p in KINDS if re.search(p,text)),'other')
q='' if h=='best' else f'[height={int(h)}]'
opts=dict(concurrent_fragment_downloads=workers,skip_unavailable_fragments=False,noprogress=True,noplaylist=True,playlistend=1,quiet=True,no_warnings=True,socket_timeout=25,retries=2,
    js_runtimes={'quickjs':{'path':bin+'/libqjs.so'}},ffmpeg_location=bin+'/libffmpeg.so',
    format=f'bv*{q}+ba/b{q}/bv{q}',format_sort=['res','ext:mp4:m4a'],merge_output_format='mp4/mkv',
    match_filter=lambda d,**kw:'live' if d.get('is_live') else None,
    outtmpl='clip.%(ext)s',progress_hooks=[progress])
def fail(k):
    print('FAIL '+k,flush=True);sys.exit(1)
try:
    with YoutubeDL(opts) as y:
        d=y.extract_info(url,download=mode=='save')
        if d and 'entries' in d:d=next(iter(d['entries']),None)
        if not d:fail('link')
        if d.get('is_live'):fail('live')
        heights=sorted({int(f['height']) for f in d.get('formats',[]) if f.get('height') and f.get('vcodec')!='none' and not f.get('has_drm')},reverse=True)
        print('RESULT '+json.dumps(dict(title=d.get('title') or '',heights=heights)))
except KeyboardInterrupt:sys.exit(130)
except Exception as e:fail(kind(e))
