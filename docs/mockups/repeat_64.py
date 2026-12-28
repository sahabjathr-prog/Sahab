"""python3 docs/mockups/repeat_64.py SHOTS OUT.html: repeating a part, before and after, on the real screens (play_page, play_loop, play_sound)."""
import sys,base64,io
from pathlib import Path
from PIL import Image
shots,out=Path(sys.argv[1]),sys.argv[2];root=Path(__file__).resolve().parents[2]
font=root/'android/assets/Tajawal-Medium.ttf';fb=root/'android/assets/Tajawal-Bold.ttf'
b=lambda p:base64.b64encode(p.read_bytes()).decode()
def pic(name,cut=None,more=0):
    """The real screen; between the rows of `cut` only the sky is left, and what is under it goes down by `more`."""
    im=Image.open(shots/(name+'.png')).convert('RGB')
    if cut:
        a,z=[2*v for v in cut];h=z-a+2*more;top=im.getpixel((4,a));low=im.getpixel((4,z));s=Image.new('RGB',im.size);s.paste(im.crop((0,0,im.width,a)),(0,0));
        for y in range(h):s.paste(tuple(round(p+(q-p)*y/h) for p,q in zip(top,low)),(0,a+y,im.width,a+y+1))
        s.paste(im.crop((0,z,im.width,im.height)),(0,a+h));im=s
    f=io.BytesIO();im.save(f,'PNG');return 'data:image/png;base64,'+base64.b64encode(f.getvalue()).decode()
LOOP='<svg width=20 height=20 viewBox="0 0 24 24" fill=none stroke=currentColor stroke-width=1.9 stroke-linecap=round stroke-linejoin=round><path d="M4 11V9q0-3 3-3h13M17 3l3 3-3 3M20 13v2q0 3-3 3H4M7 21l-3-3 3-3"/></svg>'
def bar(y,at,part=None):
    p=f'<div class=rail></div><div class=fill style="width:{at}%"></div>'
    if part:a,z=part;p=f'<div class=rail></div><div class=part style="right:{a}%;width:{z-a}%"></div><div class=now style="right:{at}%"></div><div class=grip style="right:{a}%"></div><div class=grip style="right:{z}%"></div>'
    else:p+=f'<div class=dot style="right:{at}%"></div>'
    return f'<div class=bar style="top:{y}px">{p}</div>'
def times(y,a,mid,z):return f'<div class=times style="top:{y}px"><span>{a}</span>{mid}<span>{z}</span></div>'
def seg(y,n=1):
    c=['3','5','10','بلا توقف'];return f'<div class=many style="top:{y}px"><em>كم مرة</em><div class=seg>'+''.join(f'<b class="{"hot" if i==n else ""}">{t}</b>' for i,t in enumerate(c))+'</div></div>'
idle=f'<b class=say>{LOOP} كرّر جزءًا</b>'
on=lambda t:f'<b class="say lit">{LOOP} <bdi>{t}</bdi><i>إيقاف</i></b>'
def phone(cap,img,body='',cls=''):return f'<section><h2>{cap}</h2><div class="ph {cls}" style="background-image:url({img})">{body}</div></section>'
page=[phone('قبل: رمز بلا اسم',pic('play_page')),
 phone('بعد: له اسم',pic('play_page',(320,352)),times(317,'5:07',idle,'12:05')),
 phone('بعد: حين يتكرر',pic('play_loop',(265,352),58),bar(273,44,(33,67))+times(317,'0:16',on('0:20 – 0:24'),'0:28')+seg(362)),
 phone('بعد: مثله في الصوت',pic('play_sound',(300,388),58),bar(309,52,(33,67))+times(353,'8:10',on('8:20 – 8:30'),'8:40')+seg(398,3),'n'),
 phone('بعد: ضغطة مطوّلة تكتب الاسم',pic('play_page',(320,352)),times(317,'5:07',idle,'12:05')+'<div class=ring style="left:131px;top:65px"></div><div class=tip style="left:152px;top:117px">متابعة الصوت فقط</div>')]
Path(out).write_text(f'''<!doctype html><html dir=rtl><meta charset=utf-8><style>
@font-face{{font-family:S;src:url(data:font/ttf;base64,{b(font)})}}@font-face{{font-family:S;font-weight:700;src:url(data:font/ttf;base64,{b(fb)})}}
body{{margin:0;padding:26px;background:#eef3f9;font-family:S;display:flex;gap:26px;width:max-content;color:#132a46}}h2{{font-size:20px;text-align:center;margin:0 0 14px}}
.ph{{position:relative;width:392px;height:870px;background-size:392px 870px;border-radius:30px;overflow:hidden;box-shadow:0 8px 26px #1a355a40;color:#24415f}}.n{{color:#cfe0f3}}
.bar{{position:absolute;left:31px;right:31px;height:34px}}.bar>*{{position:absolute;top:50%;transform:translateY(-50%)}}.rail{{left:0;right:0;height:8px;border-radius:8px;background:#23426330}}.n .rail{{background:#b6cbe455}}
.fill{{right:0;height:8px;border-radius:8px;background:linear-gradient(270deg,#57a6ff,#c6b6bb,#ff7526)}}.dot{{width:14px;height:14px;border-radius:50%;background:#fff;border:4px solid #ff622c;transform:translate(50%,-50%)}}
.part{{height:14px;background:linear-gradient(270deg,#ff9a3c,#ff5a1f);border-radius:4px}}.grip{{width:14px;height:32px;border-radius:7px;background:#fff;border:3px solid #ff622c;box-sizing:border-box;transform:translate(50%,-50%);box-shadow:0 2px 6px #0003}}.now{{width:3px;height:24px;border-radius:3px;background:#fff;transform:translate(50%,-50%);box-shadow:0 0 3px #0006}}
.times{{position:absolute;left:27px;right:27px;height:38px;display:flex;align-items:center;justify-content:space-between;font-size:13px;direction:rtl}}.times span{{width:44px}}.times span:last-child{{text-align:left}}
.say{{display:flex;align-items:center;gap:7px;font-size:15px;height:38px;padding:0 14px;border-radius:19px;background:#ffffff66;border:1px solid #ffffff99}}.n .say{{background:#ffffff1c;border-color:#ffffff38;color:#fff}}.say.lit{{color:#a93208}}.n .lit{{color:#ff9a55}}.say i{{font-style:normal;border-right:1px solid currentColor;padding-right:9px;margin-right:3px}}
.many{{position:absolute;left:21px;right:21px;height:46px;display:flex;align-items:center;gap:10px;font-size:14px}}.many em{{font-style:normal}}.seg{{flex:1;display:flex;height:44px;border-radius:22px;background:#ffffff80;border:1px solid #fff;padding:2px;box-sizing:border-box}}.n .seg{{background:#ffffff18;border-color:#ffffff40}}.seg b{{flex:1;display:flex;align-items:center;justify-content:center;font-weight:400;font-size:15px;border-radius:20px;color:#132a46}}.seg b:last-child{{flex:1.6}}.n .seg b{{color:#fff}}.seg .hot,.n .seg .hot{{background:linear-gradient(100deg,#ff9434,#ff4a00);color:#fff;font-weight:700}}
.ring{{position:absolute;width:42px;height:42px;border-radius:50%;background:#ffffff4d}}.tip{{position:absolute;transform:translateX(-50%);background:#fffffff2;color:#132a46;font-weight:700;font-size:15px;padding:9px 15px;border-radius:16px;box-shadow:0 5px 16px #0005;white-space:nowrap}}
</style>{''.join(page)}''')
