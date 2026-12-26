"""python3 tools/engine_pack.py DIR : the renewed engine for phones, without a new version of the app.
Writes DIR/engine-NUMBER.zip (engine.py, yt-dlp, certificates) and DIR/engine.json. engine.json must then be signed
with the app's own key as DIR/engine.sig: phones refuse any other (Engine.renew). See .github/workflows/engine.yml."""
import hashlib,json,sys
from pathlib import Path
from fetch_engine import PROTOCOL,pack,python_files,version
d=Path(sys.argv[1]);d.mkdir(parents=True,exist_ok=True);v=version();z=d/f'engine-{v}.zip'
pack(z,python_files())
(d/'engine.json').write_text(json.dumps(dict(version=v,protocol=PROTOCOL,sha256=hashlib.sha256(z.read_bytes()).hexdigest())))
print(v)
