import re, tempfile, threading
from pathlib import Path
from urllib.parse import urlsplit
from flask import Flask, request, send_file, abort
from yt_dlp import YoutubeDL
from yt_dlp.utils import DownloadError

app = Flask(__name__)
app.config['MAX_CONTENT_LENGTH'] = 16384
sites = 'youtube.com youtu.be instagram.com facebook.com fb.watch tiktok.com twitter.com x.com reddit.com redd.it vimeo.com dailymotion.com dai.ly pinterest.com pin.it snapchat.com threads.net threads.com twitch.tv'.split()
slot = threading.Lock()

@app.get('/')
def index():
    return app.send_static_file('index.html')

def qualities(data):
    if data.get('is_live') or data.get('entries') is not None:
        abort(422)
    heights = {int(f['height']) for f in data.get('formats', []) if f.get('height') and f.get('vcodec') != 'none' and not f.get('has_drm')}
    return sorted(heights, reverse=True)

@app.post('/api/<action>')
def video(action):
    if request.headers.get('Sec-Fetch-Site','same-origin') != 'same-origin':
        abort(403)
    url = request.form.get('url','').strip()
    try:
        parsed = urlsplit(url)
        if parsed.scheme != 'https' or parsed.netloc != parsed.hostname or not any(parsed.hostname == s or parsed.hostname.endswith('.'+s) for s in sites):
            abort(400)
    except ValueError:
        abort(400)
    opts = dict(noplaylist=True, quiet=True, socket_timeout=15, retries=2,
                js_runtimes={'node':{}}, playlistend=1, match_filter=lambda d, **kw: 'live' if d.get('is_live') else None)
    try:
        if action == 'info':
            with YoutubeDL(opts) as y:
                d = y.extract_info(url, download=False)
                return dict(title=d.get('title'), heights=qualities(d))
        h = request.form.get('height','')
        if action != 'save' or not re.fullmatch('best|[0-9]{1,5}',h):
            abort(400)
        q = '' if h == 'best' else f'[height={h}]'
        if not slot.acquire(False):
            abort(429)
        try:
            with tempfile.TemporaryDirectory() as folder:
                opts.update(format=f'bv*{q}+ba/b{q}/bv{q}',outtmpl=folder+'/clip.%(ext)s',merge_output_format='mp4/mkv')
                with YoutubeDL(opts) as y:
                    d = y.extract_info(url)
                files = list(Path(folder).glob('clip.*'))
                if len(files)!=1 or files[0].suffix in ('.part','.ytdl'):
                    abort(422)
                title = re.sub(r'[^\w -]', '', d.get('title') or '')[:70] or 'video'
                return send_file(files[0],as_attachment=True,download_name=title+files[0].suffix,conditional=False)
        finally:
            slot.release()
    except DownloadError:
        abort(422)

if __name__ == '__main__':
    app.run(port=8080)
