"""python3 docs/mockups/pages_44.py SHOTS_DIR OUT.html night|day : home and archive before (real shots of tests/screens) and after (drawn)."""
import base64,sys
from pathlib import Path
R=Path(__file__).resolve().parents[2]/'android'/'assets';shots=Path(sys.argv[1]);night=sys.argv[3]=='night'
b=lambda p:'data:image/png;base64,'+base64.b64encode(Path(p).read_bytes()).decode()
f=lambda n:'data:font/ttf;base64,'+base64.b64encode((R/n).read_bytes()).decode()
ico=dict(home='<path d="M3 10Q3 8.5 4.5 7.5L10 3.5Q12 2 14 3.5L19.5 7.5Q21 8.5 21 10V17Q21 21 17 21H7Q3 21 3 17Z"/><path d="M9.5 16.7h5"/>',
 arc='<rect x="2" y="4" width="20" height="5" rx="2"/><path d="M4 9v8q0 4 4 4h8q4 0 4-4V9M10 13h4"/>',
 set='<path d="M2.5 7H5M11 7h10.5M2.5 17H13M19 17h2.5"/><circle cx="8" cy="7" r="3"/><circle cx="16" cy="17" r="3"/>',
 down='<path d="M12 4v10M7 10l5 5 5-5M5 20h14"/>',x='<path d="M7 7l10 10M17 7L7 17"/>',play='<path d="M9 6.5v11l9-5.5z" fill="currentColor"/>',
 share='<circle cx="18" cy="5" r="2.6"/><circle cx="6" cy="12" r="2.6"/><circle cx="18" cy="19" r="2.6"/><path d="M8.3 10.8l7.4-4.4M8.3 13.2l7.4 4.4"/>',
 bin='<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5"/>',pen='<path d="M4 20l1-4L16 5l3 3L8 19z"/>',link='<g transform="rotate(45 12 12)"><rect x="7.5" y="1" width="9" height="9.5" rx="4"/><rect x="7.5" y="13.5" width="9" height="9.5" rx="4"/><path d="M12 8v8"/></g>',
 moon='<path d="M10 3C6 11 13 18 21 14 18 25 2 22 3 11Q4 5 10 3Z"/><path d="M17 3v5M14.5 5.5h5"/>',sun='<circle cx="12" cy="12" r="4.5"/><path d="M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.4 1.4M17.6 17.6L19 19M5 19l1.4-1.4M17.6 6.4L19 5"/>',dots='<g fill="currentColor"><circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/></g>',ok='<path d="M5 13l4.5 4.5L19 7"/>')
I=lambda n,s=22:f'<svg class=i width={s} height={s} viewBox="0 0 24 24">{ico[n]}</svg>'
def sky():
 out=''.join(f'<img class=c src="{C[i%3]}" style="left:{l}px;top:{t}px;width:{w}px;opacity:{o}">' for i,l,t,w,o in ((0,-60,560,330,.8),(1,120,600,330,.8),(2,-20,655,360,.8),(0,170,520,260,.7),(1,90,270,200,.35)))
 if night:out=out.replace('opacity:0.','opacity:.').replace('.8"','.24"').replace('.7"','.2"').replace('.35"','.12"')
 import random;r=random.Random(4)
 if night:out+=''.join(f'<i class=s style="left:{r.random()*392:.0f}px;top:{r.random()*870:.0f}px;opacity:{.2+r.random()*.6:.2f}"></i>' for _ in range(70))
 return out
C=[b(R/f'cloud{i}.png') for i in range(3)]
def nav(n):return '<div class="nav g">'+''.join(f'<div class="{"on" if i==n else ""}">{I(k)}<span>{t}</span></div>' for i,(k,t) in enumerate((('home','الرئيسية'),('arc','الأرشيف'),('set','الإعدادات'))))+'</div>'
theme=f'<div class=theme>{I("sun" if night else "moon",20)}</div>'
big=f'<div class=logo></div>{theme}'
small=lambda t:f'<div class=head><b>{t}</b><div class=mini></div></div>{theme}'
def phone(inner,n):return f'<div class=p>{sky()}{nav(n)}{inner}</div>'
def field(u):return f'<div class="field g">{I("link",20)}<span dir=ltr class="{"u" if u else "h"}">{u or "رابط الفيديو"}</span><b class="hot sm">لصق</b></div>'
pics=dict(rum='linear-gradient(#f2b27a,#e58a56 45%,#a8492d 46%,#6e2c1f)',frac='linear-gradient(135deg,#2f6b57,#1d4a3c)',bread='radial-gradient(circle at 50% 60%,#f0c98a 0 32%,#b9713a 33% 45%,#4a2c1c 46%)')
def th(k,d,w=104,h=66):return f'<div class=th style="background:{pics[k]};width:{w}px;height:{h}px">{"<em>½ + ¼</em>" if k=="frac" else ""}<u>{I("play",20)}</u><s>{d}</s></div>'
def card(k,d,name,info,cls=''):return f'<div class="card g {cls}">{th(k,d)}<div class=tx><b>{name}</b><span>{info}</span></div><div class=more>{I("dots",20)}</div></div>'
A=[('rum','4:32','رحلة الشتاء إلى وادي رم','اليوم 10:19 م · 48 م.ب'),('frac','12:05','شرح درس الكسور للصف الرابع','أمس · 96 م.ب'),('bread','2:47','وصفة خبز الطابون في البيت','21 ديسمبر · 31 م.ب')]
home0=big+'<div class=body style="top:176px">'+field('')+f'<div class="row g"><span>الجودة</span><b>أفضل جودة متاحة&nbsp; ▾</b></div><div class="hot go">{I("down")} تحميل</div><p>انسخ رابط الفيديو أو شاركه مع سحاب من أي تطبيق</p></div>'
def job(top,foot):return f'<div class="job g"><div class=jt>{th("rum","4:32",92,58)}<div class=tx><b>رحلة الشتاء إلى وادي رم</b>{top}</div></div>{foot}</div>'
home1=big+'<div class=body style="top:176px">'+field('https://example.com/v/12345')+job('<span>22 من 48 م.ب</span>',f'<div class=bar><i style="width:46%"></i></div><div class=jb><b class=pc>46%</b><div class="btn g">{I("x",20)} إلغاء</div></div>')+'<p>يكمل التحميل ولو خرجت من سحاب</p></div>'
home2=big+'<div class=body style="top:176px">'+field('')+job(f'<span class=done>{I("ok",18)} حُفظ في الأرشيف · 48 م.ب</span>',f'<div class=jb><div class="hot btn">{I("play",20)} تشغيل</div><div class="btn g">{I("share",19)} مشاركة</div></div>')+f'<div class="row g"><span>الجودة</span><b>أفضل جودة متاحة&nbsp; ▾</b></div><div class="hot go">{I("down")} تحميل</div></div>'
arc0=small('الأرشيف')+'<div class=body style="top:100px"><small>3 فيديوهات · 175 م.ب</small>'+''.join(card(*a) for a in A)+'</div>'
arc1=small('الأرشيف')+'<div class=body style="top:100px"><small>3 فيديوهات · 175 م.ب</small>'+card(*A[0])+f'<div class=sw><div class=del>{I("bin",24)}<b>حذف</b></div>{card(*A[1],"moved")}</div>'+card(*A[2])+f'</div><div class="toast g"><span>حُذف «نشيد الصباح»</span><b>تراجع</b></div>'
arc2=small('الأرشيف')+'<div class=body style="top:100px"><small>3 فيديوهات · 175 م.ب</small>'+''.join(card(*a) for a in A)+'</div><div class=dim></div><div class="sheet"><b class=st>رحلة الشتاء إلى وادي رم</b>'+''.join(f'<div class="{c}">{I(k)}<span>{t}</span></div>' for k,t,c in (('play','تشغيل',''),('share','مشاركة',''),('pen','تغيير الاسم',''),('link','تحميله من جديد',''),('bin','حذف من الجوال','red')))+'</div>'
n='night' if night else 'day'
shot=lambda k:f'<div class=p><img src="{b(shots/(n+"_"+k+".png"))}" width=392></div>'
rows=[('الرئيسية',[('قبل',shot('home')),('بعد · زر واحد',phone(home0,0)),('بعد · أثناء التحميل',phone(home1,0)),('بعد · انتهى',phone(home2,0))]),
 ('الأرشيف',[('قبل',shot('archive')),('بعد',phone(arc0,1)),('بعد · سحب للحذف',phone(arc1,1)),('بعد · ضغطة مطوّلة أو ⋯',phone(arc2,1))])]
V=dict(ink='#f5faff',sec='#c5d5e9',or_='#ff9056',g='linear-gradient(#475b79c5,#2e415fc1 35%,#233552d6 70%,#3e506ccc)',st='#d9ebff52',sky='linear-gradient(#050f22,#102143 33%,#20395d 66%,#0e1b36)',sheet='linear-gradient(#344a69f4,#203250f4)',pg='#0b1322',lt='#fff') if night else dict(ink='#102038',sec='#415977',or_='#a4320e',g='linear-gradient(#ffffffea,#eef7ffbf 35%,#e1effab9 70%,#ffffffd6)',st='#ffffffbf',sky='linear-gradient(#1267ab,#96c8eb 33%,#abd7f3 66%,#e6eff8)',sheet='linear-gradient(#fffffff6,#e6f2fcf4)',pg='#f3f6fa',lt='#102038')
css='''@font-face{font-family:T;src:url(%s);font-weight:500}@font-face{font-family:T;src:url(%s);font-weight:700}
*{box-sizing:border-box;margin:0}body{font:500 16px/1.35 T;direction:rtl;background:%s;color:%s;padding:28px;width:1732px}
h2{font-size:30px;margin:10px 4px 6px}.r{display:flex;gap:28px;margin-bottom:26px}.r>div>h3{font-size:19px;margin:0 6px 10px;font-weight:700}.r>div:first-child h3{opacity:.6}
.p{position:relative;width:392px;height:870px;border-radius:34px;overflow:hidden;background:%s;color:%s;box-shadow:0 8px 30px #0003}
.c{position:absolute}.s{position:absolute;width:2px;height:2px;border-radius:2px;background:#fff}
.i{fill:none;stroke:currentColor;stroke-width:1.85;stroke-linecap:round;stroke-linejoin:round;flex:none}
.g{background:%s;border:1px solid %s;box-shadow:0 4px 12px #21416822}.hot{background:linear-gradient(135deg,#ff9739,#ff720d 35%%,#fa4900 70%%,#ff6419)!important;color:#fff!important;border:1px solid #ffcc987a}
.logo{position:absolute;top:30px;left:116px;width:160px;height:%spx;background:url(%s) 0 %s/160px auto}.mini{width:76px;height:38px;background:url(%s) 0 %s/76px auto}
.theme{position:absolute;top:50px;left:26px;width:38px;height:38px;border-radius:50%%;border:1px solid #ffffff62;background:#082b5122;color:%s;display:grid;place-items:center}
.head{position:absolute;top:44px;right:22px;display:flex;align-items:center;gap:10px;font-size:25px;color:%s}.head .mini{margin-right:6px}
.body{position:absolute;left:16px;right:16px;display:grid;gap:12px}.body p{text-align:center;color:%s;font-size:15px;margin-top:4px}small{font-size:14.5px;color:%s;padding:0 6px}
.field{height:58px;border-radius:22px;display:flex;align-items:center;gap:9px;padding:0 14px 0 6px;color:%s}.field span{flex:1;text-align:right;direction:rtl}.field .u{color:%s;direction:ltr}.sm{padding:9px 20px;border-radius:17px}
.row{height:56px;border-radius:22px;display:flex;align-items:center;justify-content:space-between;padding:0 18px}.row span{color:%s}
.go{height:62px;border-radius:22px;display:flex;align-items:center;justify-content:center;gap:10px;font:700 20px T;box-shadow:0 6px 18px #fa490055}
.card{border-radius:22px;padding:10px;display:flex;align-items:center;gap:12px;min-height:88px}.tx{flex:1;display:grid;gap:5px}.tx b{font-size:16.5px;line-height:1.3}.tx span{font-size:14px;color:%s;display:flex;align-items:center;gap:4px}.more{color:%s;align-self:flex-start;padding:3px}
.th{position:relative;border-radius:14px;overflow:hidden;flex:none;display:grid;place-items:center;color:#fff}.th em{position:absolute;font:700 20px T;opacity:.55}.th u{width:32px;height:32px;border-radius:50%%;background:#0007;display:grid;place-items:center;text-decoration:none;z-index:1}.th s{position:absolute;bottom:4px;left:5px;font:500 11.5px T;background:#000a;border-radius:6px;padding:1px 5px;text-decoration:none}
.job{border-radius:22px;padding:13px;display:grid;gap:13px}.jt{display:flex;gap:12px;align-items:center}.bar{height:8px;border-radius:8px;background:#6b87a855}.bar i{display:block;height:8px;border-radius:8px;background:linear-gradient(270deg,#57a6ff,#c6b6bb,#ff7526)}
.jb{display:flex;gap:10px;align-items:center;justify-content:space-between}.pc{font-size:24px;flex:1}.btn{flex:1;height:48px;border-radius:18px;display:flex;align-items:center;justify-content:center;gap:7px;font-weight:700}.done{color:%s!important}
.nav{position:absolute;left:14px;right:14px;bottom:14px;height:74px;border-radius:30px;display:flex;padding:5px}.nav div{flex:1;display:grid;place-items:center;align-content:center;gap:3px;color:%s;border-radius:25px}.nav .on{background:linear-gradient(135deg,#ff9739,#ff720d 35%%,#fa4900 70%%,#ff6419);color:#fff}
.sw{position:relative}.del{position:absolute;inset:0;border-radius:22px;background:#d63a2f;color:#fff;display:flex;align-items:center;gap:8px;padding-right:20px}.moved{transform:translateX(-112px);background:%s}
.toast{position:absolute;left:26px;right:26px;bottom:104px;height:54px;border-radius:20px;display:flex;align-items:center;justify-content:space-between;padding:0 18px;background:%s}.toast b{color:%s}
.dim{position:absolute;inset:0;background:#0a18305c}.sheet{position:absolute;left:12px;right:12px;bottom:12px;border-radius:28px;background:%s;border:1px solid %s;padding:18px 16px 10px}.sheet div{display:flex;gap:14px;align-items:center;height:54px;font-size:17px}.st{display:block;font-size:18px;color:%s;margin:0 0 6px}.red{color:%s}'''
lh=b(R/'calm.png')
from struct import unpack
w,h=unpack('>II',(R/'calm.png').read_bytes()[16:24])
hh=160*h/w/2;mh=76*h/w/2
css=css%(f('Tajawal-Medium.ttf'),f('Tajawal-Bold.ttf'),V['pg'],V['lt'],V['sky'],V['ink'],V['g'],V['st'],f'{hh:.0f}',lh,'0' if night else f'-{hh:.1f}px',lh,'0' if night else f'-{mh:.1f}px','#ffae70' if night else '#fff','#fff',V['sec'],'#fff',V['sec'],V['ink'],V['sec'],V['sec'],V['sec'],'#7fe0a4' if night else '#0b6b3c',V['sec'],V['sheet'],V['sheet'],V['or_'],V['sheet'],V['st'],V['or_'],'#ff9a90' if night else '#c02a20')
Path(sys.argv[2]).write_text('<!doctype html><meta charset=utf-8><style>'+css+'.mini{height:%.0fpx}</style>'%mh+''.join(f'<h2>{t}</h2><div class=r>'+''.join(f'<div><h3>{a}</h3>{p}</div>' for a,p in ps)+'</div>' for t,ps in rows))
