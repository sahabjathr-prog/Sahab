import json,sys,os
from pathlib import Path
from yt_dlp import YoutubeDL
bin,mode,h,url,parts=sys.argv[1:]
workers=int(parts) if parts in ("1","2","4","8") else 4
def progress(d):
    if d['status']=='downloading':
        total=d.get('total_bytes') or d.get('total_bytes_estimate')
        n=d.get('downloaded_bytes',0)
        print('PROGRESS '+(f'{min(100,int(n*100/total))}%' if total else f'{n/1048576:.1f} MB'),flush=True)
q='' if h=='best' else f'[height={int(h)}]'
opts=dict(concurrent_fragment_downloads=workers,skip_unavailable_fragments=False,noprogress=True,noplaylist=True,playlistend=1,quiet=True,no_warnings=True,socket_timeout=25,retries=2,
    js_runtimes={'quickjs':{'path':bin+'/libqjs.so'}},ffmpeg_location=bin+'/libffmpeg.so',
    format=f'bv*{q}+ba/b{q}/bv{q}',format_sort=['res','ext:mp4:m4a'],merge_output_format='mp4/mkv',
    match_filter=lambda d,**kw:'live' if d.get('is_live') else None,
    outtmpl='clip.%(ext)s',progress_hooks=[progress])
with YoutubeDL(opts) as y:
    d=y.extract_info(url,download=mode=='save')
    if 'entries' in d:d=next(iter(d['entries']))
    if d.get('is_live'):raise ValueError()
    heights=sorted({int(f['height']) for f in d.get('formats',[]) if f.get('height') and f.get('vcodec')!='none' and not f.get('has_drm')},reverse=True)
    print('RESULT '+json.dumps(dict(title=d.get('title') or '',heights=heights)))
