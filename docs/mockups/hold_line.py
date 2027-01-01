"""python3 docs/mockups/hold_line.py SHOTS FILM.jpg OUT.html: the speed while the finger is held, on the line of the time itself: before and after."""
import sys,types,base64
from pathlib import Path
here=Path(__file__).resolve().parent;keep=sys.argv;film,out=Path(keep[2]),Path(keep[3]);sys.argv=[keep[0],keep[1],str(out.parent)]
m=types.ModuleType('five');m.__file__=str(here/'five_65.py');exec(compile((here/'five_65.py').read_text().rsplit('\nfor n,l in',1)[0],m.__file__,'exec'),m.__dict__)
F='data:image/jpeg;base64,'+base64.b64encode(film.read_bytes()).decode()
def arrows(back=False,s=17):return f'<svg width={s} height={s} viewBox="0 0 24 24" fill=currentColor><path d="{"M12 5v14l10-7zM2 5v14l10-7z" if back else "M12 5v14L2 12zM22 5v14l-10-7z"}"/></svg>'
def line(at,pill,time,hint='',was=None):
    gone=f'<u style="right:{was}%;width:{abs(at-was)}%"></u>' if was is not None else ''
    return f'<div class=ln2><div class=rl><i style="width:{at}%"></i>{gone}</div><div class=pl style="right:{at}%"><small>{time}</small><b dir=ltr>{pill}</b></div><em>0:00</em><em style="left:0;right:auto">12:05</em></div>'+(f'<div class=ht>{hint}</div>' if hint else '')
def wide(cap,body,note,up=False,finger=None):
    f=f'<div class=fg style="left:{finger}%"></div>' if finger else ''
    return f'<section class=w><h2>{cap}</h2><div class=fm style="background-image:url({F})">{body}<div class="sb {"up" if up else ""}">وهكذا تمشي القافلة نحو الماء</div>{f}</div><p>{note}</p></section>'
tip=f'<div class=tp><span>2×&nbsp;&nbsp; 5:50</span>{arrows()}</div>'
a=[wide('الآن: السرعة في الأعلى',tip,'لا ترى أين أنت من الفيديو كله.',finger=24),
 wide('بعد: ضغط مطول',line(48,arrows()+'2×','5:50','اسحب يسارًا للأسرع'),'الحبة على الخط وتمشي مع مكانك. والتلميح أول أربع مرات فقط.',True,24),
 wide('بعد: سحبت وأنت ضاغط',line(63,arrows()+'8×','7:36'),'يتغير الرقم داخل الحبة حتى 16×.',True,13),
 wide('بعد: رجوع',line(31,'4×'+arrows(True),'3:45',was=31),'في يمين الفيديو: السهمان إلى الخلف، والحبة ترجع.',True,80),
 wide('بعد: تمرير الإصبع',line(56,'+1:02','6:52',was=47.5),'الخط نفسه عند السحب: من أين بدأت، وكم قفزت.',True,45)]
shot=m.pic('play_hold0')
def page(cap,body,note):return f'<section><h2>{cap}</h2><div class="ph pg" style="background-image:url({shot})"><div class=pf style="background-image:url({F})"></div><div class=sb>ثم نجمع النصف مع الربع</div>{body}</div><p>{note}</p></section>'
b=[page('الآن: في الصفحة',f'<div class="tp s"><span>2×&nbsp;&nbsp; 5:50</span>{arrows()}</div>','العلامة فوق الفيديو، والخط تحته لا يقول شيئًا.'),
 page('بعد: في الصفحة',f'<div class=kn></div><div class="pl q" style="right:174px"><b dir=ltr>{arrows()}2×</b></div>','تصير الدائرة حبة السرعة وهي في مكانها، ولا شيء يغطي الفيديو.')]
css=m.css+'''body{flex-wrap:wrap;width:2760px;justify-content:center}.w{width:870px}.fm{position:relative;width:870px;height:392px;background-size:cover;background-position:center;border-radius:26px;overflow:hidden;box-shadow:0 8px 26px #1a355a40;color:#fff}.fm:after{content:"";position:absolute;inset:auto 0 0;height:170px;background:linear-gradient(transparent,#000b);z-index:0}
.sb{position:absolute;z-index:2;left:0;right:0;margin:auto;width:max-content;bottom:22px;background:#000a;padding:7px 18px 9px;border-radius:12px;font-weight:700;font-size:22px}.sb.up{bottom:112px}.tp{position:absolute;top:16px;left:0;right:0;margin:auto;width:max-content;background:#1d2c42d9;border-radius:18px;padding:10px 18px;display:flex;gap:12px;align-items:center;font-weight:700;font-size:18px}
.ln2{position:absolute;z-index:2;left:60px;right:60px;bottom:38px;height:8px}.rl{position:absolute;inset:0;border-radius:8px;background:#ffffff55}.rl i{position:absolute;right:0;top:0;height:8px;border-radius:8px;background:linear-gradient(270deg,#57a6ff,#c6b6bb,#ff7526)}.rl u{position:absolute;top:0;height:8px;background:#ffffffd0}.ln2 em{position:absolute;top:15px;right:0;font-style:normal;font-size:14px;opacity:.9}
.pl{position:absolute;z-index:3;top:4px;transform:translate(50%,-50%);direction:rtl}.pl b{display:flex;gap:7px;align-items:center;white-space:nowrap;background:linear-gradient(100deg,#ff9434,#ff4a00);border:2px solid #fff;border-radius:20px;height:38px;padding:0 15px;font-size:19px;box-shadow:0 3px 12px #0008}.pl small{position:absolute;bottom:45px;left:0;right:0;text-align:center;font-size:17px;font-weight:700;text-shadow:0 1px 4px #000}
.ht{position:absolute;z-index:2;top:18px;left:0;right:0;margin:auto;width:max-content;font-size:16px;background:#1d2c42d9;border-radius:16px;padding:8px 16px}.fg{position:absolute;z-index:3;top:120px;width:58px;height:58px;border-radius:50%;background:#ffffff55;border:3px solid #ffffffc0;margin-left:-29px}
.pg{height:430px;background-position:top}.pf{position:absolute;left:14px;top:56px;width:364px;height:205px;background-size:cover;background-position:center}.pg .sb{bottom:180px;font-size:17px}.tp.s{top:66px;font-size:14px;padding:8px 14px}.kn{position:absolute;left:186px;top:274px;width:0;height:0}.q{top:289px;color:#fff}.q b{height:34px;font-size:17px;padding:0 13px}'''
out.write_text(f'<!doctype html><html dir=rtl><meta charset=utf-8><style>{css}</style>{"".join(a)}{"".join(b)}')
