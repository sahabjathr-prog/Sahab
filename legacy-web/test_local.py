from app import app, YoutubeDL
from unittest.mock import patch
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from threading import Thread
from functools import partial
import tempfile, shutil
c=app.test_client()
assert c.get('/').status_code==200
assert c.post('/api/info',data={'url':'https://127.0.0.1/'}).status_code==400
with tempfile.TemporaryDirectory() as folder:
    shutil.copy('/tmp/sample.mp4',folder)
    server=ThreadingHTTPServer(('127.0.0.1',0),partial(SimpleHTTPRequestHandler,directory=folder))
    Thread(target=server.serve_forever,daemon=True).start()
    def fixture(self,url,download=True):
        return self.process_ie_result(dict(id='1',title='فيديو',extractor='test',extractor_key='Test',webpage_url=url,formats=[dict(url=f'http://127.0.0.1:{server.server_port}/sample.mp4',height=240,vcodec='h264',acodec='none')]),download=download)
    with patch.object(YoutubeDL,'extract_info',fixture):
        data=dict(url='https://youtu.be/example',height='240')
        assert c.post('/api/info',data=data).json['heights']==[240]
        r=c.post('/api/save',data=data)
        assert r.data==open('/tmp/sample.mp4','rb').read()
    server.shutdown()
print('OK')
