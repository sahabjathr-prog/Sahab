"""python3 docs/mockups/five_65.py SHOTS OUT_DIR: pause, playing a group, sleep in the film, chapters, the private folder: before and after, on the real screens
(night_jobs, lib_n_group, night_menu, play_page). Writes one page for each: pause, play, private."""
import sys,base64,io
from pathlib import Path
from PIL import Image
shots,out=Path(sys.argv[1]),Path(sys.argv[2]);root=Path(__file__).resolve().parents[2]
b=lambda p:base64.b64encode(p.read_bytes()).decode()
def pic(name,cut=None):
    """The real screen; between the rows of `cut` only the sky is left."""
    im=Image.open(shots/(name+'.png')).convert('RGB')
    if name=='night_jobs':im.paste(im.crop((20,0,24,1580)).resize((14,1580)),(4,0))
    if name=='night_done':im.paste(im.crop((20,890,24,1208)).resize((740,318)),(24,890))
    if cut:
        a,z=[2*v for v in cut];top,low=im.getpixel((4,a)),(26,46,84)
        for y in range(a,z):im.paste(tuple(round(p+(q-p)*(y-a)/(z-a)) for p,q in zip(top,low)),(0,y,784,y+1))
        for y in range(z,z+110):im.paste(Image.blend(Image.new('RGB',(784,1),low),im.crop((0,y,784,y+1)),(y-z)/110),(0,y))
    f=io.BytesIO();im.save(f,'PNG');return 'data:image/png;base64,'+base64.b64encode(f.getvalue()).decode()
P=dict(share='<circle cx="18" cy="5" r="2.600"/><circle cx="6" cy="12" r="2.600"/><circle cx="18" cy="19" r="2.600"/><path d="M8.300 10.800l7.400-4.400M8.300 13.200l7.400 4.400"/>',again='<path d="M16 4.500A8.500 8.500 0 1 0 20 10M16 1v4.500h4"/>',x='<path d="M7 7l10 10M17 7L7 17"/>',pause='<path d="M9 6v12M15 6v12" stroke-width="3.4"/>',play='<path d="M8 5.5v13l10-6.500z" fill="currentColor"/>',down='<path d="M6 5.500l6 6 6-6M6 12.500l6 6 6-6"/>',
 lock='<rect x="5" y="11" width="14" height="10" rx="2.500"/><path d="M8 11V8q0-4 4-4t4 4v3"/>',moon='<path d="M20 14.500A8.500 8.500 0 1 1 10 4a7 7 0 0 0 10 10.500Z"/>',find='<circle cx="10.500" cy="10.500" r="6.500"/><path d="M15.500 15.500L21 21"/>',
 finger='<path d="M6 17q1.500-3 1.500-6a4.500 4.500 0 0 1 9 0q0 5-2 9M12 11q0 6-3 9.500M4 13q.500-1 .500-3a7.500 7.500 0 0 1 13-5M19.500 9q.500 5-1 9"/>',out='<path d="M7 11V8q0-4 4-4 3 0 4 2.500M5 11h12v10H5z"/>')
I=lambda k,s=20:f'<svg width={s} height={s} viewBox="0 0 24 24" fill=none stroke=currentColor stroke-width=1.9 stroke-linecap=round stroke-linejoin=round>{P[k]}</svg>'
def phone(cap,img,body='',note=''):return f'<section><h2>{cap}</h2><div class=ph style="background-image:url({img})">{body}</div><p>{note}</p></section>'
def btn(t,k='',hot=False,w=''):return f'<div class="btn {"hot" if hot else "gl"}" style="{w}">{I(k) if k else ""}{t}</div>'
def job(line,pct,foot,off=False):
    return f'<div class=job><div class=jt><div class=th><i>4:32</i></div><div class=tx><b>رحلة الشتاء إلى وادي رم</b><span class="{"or" if off else ""}">{line}</span></div><div class=cr>{I("x",22)}</div></div><div class=rail><div class="fill {"off" if off else ""}" style="width:{pct}%"></div></div><div class=ft><strong>{pct}%</strong>{foot}</div></div>'
home=pic('night_jobs')
done=pic('night_done')
saved=f'<div class="job sv"><div class=jt style="align-items:center"><div class="th"><em>{I("play",18)}</em><i>4:32</i></div><div class=tx><b>رحلة الشتاء إلى وادي رم</b><span style="color:#7fe0a0">✓ حُفظ  ·  48 م.ب</span></div><div class=ic>{I("share",22)}{I("x",22)}</div></div></div>'
pause=[phone('الآن',home,'','لا يوجد إلا «إلغاء»، ومن ألغى بدأ من الصفر.'),
 phone('بعد: يحمّل',home,job('22 من 48 م.ب',46,btn('شاهد الآن','play',True,'flex:1')+btn('','pause',False,'width:58px')),'الإيقاف والإلغاء رمزان. «شاهد الآن» بقي اسمه، فليس واضحًا دونه.'),
 phone('بعد: متوقف',home,job('متوقف  ·  22 من 48 م.ب',46,'<span style=flex:1></span>'+btn('','down',True,'width:58px'),True),'السهمان يكملان من 46%، ولو أغلقت سحاب أو أطفأت الجوال.'),
 phone('الآن: بعد الحفظ',done),phone('بعد: بلا أزرار مكتوبة',done,saved,'لمس الصورة يشغّل كما في الأرشيف، والمشاركة رمز.')]
def clip(n,t,s,at=0,d='13:40'):return f'<div class=cl><div class="th big"><em>{I("play",20)}</em><i>{d}</i>{f"<u style=width:{at}%></u>" if at else ""}</div><div class=tx><b>{t}</b><span>{s}</span></div><s>•••</s></div>'
def chips(on,lock=False):
    c=['الكل','دورة الكسور','تلاوات'];return '<div class=chs>'+f'<b class=gl>{I("find")}</b>'+''.join(f'<b class="{"hot" if t==on else "gl"}">{t}</b>' for t in c)+(f'<b class="{"hot" if on=="lock" else "gl"}">{I("lock")}</b>' if lock else '')+'</div>'
tl=[clip(1,'سورة الملك','وصلت 8:28  ·  9 م.ب',62),clip(2,'سورة الكهف','21 م.ب',0,'31:10'),clip(3,'سورة يس','12 م.ب',0,'16:52')]
sky=pic('lib_n_group',(76,650))
count=lambda t:f'<div class=cnt><span>{t}</span><s>•••</s></div>'
g0=chips('تلاوات')+count('3 مقاطع  ·  42 م.ب')+''.join(tl)
g1=chips('تلاوات')+count('3 مقاطع  ·  42 م.ب')+btn('أكمل: سورة الملك','play',True,'height:50px;margin:0 0 10px')+''.join(tl)
film=pic('play_page')
moon=f'<div class=moon>{I("moon",21)}</div>'
def tabs(on):return '<div class=tabs>'+''.join(f'<b class="{"on" if t==on else ""}">{t}</b>' for t in ('النص','الفصول','القائمة'))+f'<span>{I("down",19)}</span></div>'
CH=[('0:00','مقدمة الدرس'),('1:12','ما الكسر؟'),('3:40','نصف وربع بالرغيف'),('6:05','جمع كسرين'),('8:50','تدريب من الكتاب'),('11:02','ملخص')]
chap='<div class=panel>'+tabs('الفصول')+''.join(f'<div class="ln {"now" if i==2 else ""}"><small>{t}</small><b>{n}</b>{I("down",19)}</div>' for i,(t,n) in enumerate(CH))+'<p>المس الفصل لتذهب إليه، و'+I('down',15)+' تحفظه وحده</p></div>'
marks=''.join(f'<i class=mk style="right:{v}%"></i>' for v in (10,30,50.300,73,91));marks=f'<div class=mkb>{marks}</div>'
QU=[('ما الكسر؟','شاهدته','12:05'),('الكسور المتساوية','شاهدته','12:05'),('جمع الكسور','يُعرض الآن','12:05'),('طرح الكسور','التالي','12:05')]
que='<div class=panel>'+tabs('القائمة')+''.join(f'<div class="ln q {"now" if i==2 else ""}"><small>{i+1}</small><b>{n}<em>{s}</em></b><small>{d}</small></div>' for i,(n,s,d) in enumerate(QU))+'<p>بعد المقطع يبدأ التالي وحده، والشاشة مقفلة أيضًا</p></div>'
opts='<div class=seg>'+''.join(f'<b class="{"hot" if t=="30 د" else ""}">{t}</b>' for t in ('لا','15 د','30 د','ساعة','آخره'))+'</div>'
sleep=f'<div class=dim></div><div class=sheet><h3>يتوقف بعد</h3>{opts}<p>يخفت الصوت قليلًا قليلًا ثم يتوقف</p></div>'
play=[phone('الآن: مجموعة صنعتها أنت',sky,f'<div class=body>{g0}</div>','القوائم المحمّلة تتتابع اليوم، أما مجموعاتك فلا.'),
 phone('بعد: زر يشغّلها كلها',sky,f'<div class=body>{g1}</div>','نفس زر «أكمل المقطع 3» الموجود في القوائم.'),
 phone('بعد: القائمة في المشغّل',film,moon+que,'تبويب جديد بجانب النص، يظهر حين تكون هناك قائمة.'),
 phone('بعد: الفصول',film,moon+marks+chap,'فصول صاحب الفيديو بأسمائها، وعلامات رفيعة على الشريط.'),
 phone('بعد: مؤقت النوم للفيديو',film,moon+sleep,'موجود اليوم للصوت فقط. الهلال يفتحه فوق الفيديو.')]
menu=pic('night_menu')
entry=f'<div class=patch><div>{I("lock",22)}<b>إلى المجلد الخاص</b></div><section>{I("again",22)}<b>تحميله من جديد</b></section></div>'
gate=f'<div class=dim></div><div class="sheet gate"><h3>المجلد الخاص</h3><p>بصمتك، أو رمز قفل جوالك</p><div class=fp>{I("finger",62)}</div><div class=gx>{I("x",24)}</div></div>'
pv=chips('lock',True)+count('ملفان  ·  102 م.ب')+clip(1,'حفل تخرّج ليلى','21 ديسمبر  ·  88 م.ب',0,'6:40')+clip(2,'رسالة صوتية من الوالد','18 ديسمبر  ·  14 م.ب',0,'2:05')+'<div class=warn>هذه الملفات لا يراها معرض الجوال ولا أي تطبيق آخر. وإن حذفت سحاب حُذفت معه، فأخرجها قبل ذلك.</div>'
secret=[phone('بعد: في قائمة الملف',menu,entry,'سطر واحد تحت «إلى مجموعة»، والحذف آخرها بعده.'),
 phone('بعد: قفل في آخر المجموعات',sky,f'<div class=body>{chips("الكل",True)}{count("9 ملفات  ·  875 م.ب")}{"".join(tl)}</div>{gate}','يظهر القفل بعد أول ملف تخفيه.'),
 phone('بعد: المجلد مفتوح',sky,f'<div class=body>{pv}</div>','يُقفل وحده عند خروجك من سحاب، ولا تُلتقط صورته.')]
css=f'''@font-face{{font-family:S;src:url(data:font/ttf;base64,{b(root/'android/assets/Tajawal-Medium.ttf')})}}@font-face{{font-family:S;font-weight:700;src:url(data:font/ttf;base64,{b(root/'android/assets/Tajawal-Bold.ttf')})}}
'''+'''*{box-sizing:border-box}body{margin:0;padding:26px;background:#eef3f9;font-family:S;display:flex;gap:26px;width:max-content;color:#132a46}h2{font-size:20px;text-align:center;margin:0 0 14px}section{width:392px}section>p{font-size:17px;text-align:center;line-height:1.5;margin:14px 6px 0;color:#38506e}
.ph{position:relative;width:392px;height:870px;background-size:392px 870px;border-radius:30px;overflow:hidden;box-shadow:0 8px 26px #1a355a40;color:#fff}svg{flex:none}
.gl{background:linear-gradient(#40557866,#263a5c80);background-color:#2b3f61;border:1px solid #6d82a3}.hot{background:linear-gradient(100deg,#ff9434,#ff4a00);color:#fff;border:1px solid #ffb27a55}
.btn{display:flex;align-items:center;justify-content:center;gap:8px;height:50px;border-radius:24px;font-weight:700;font-size:16px}
.job{position:absolute;left:20px;width:352px;top:454px;height:166px;border-radius:25px;background:linear-gradient(#3b4f70,#22365a);border:1px solid #6d82a3;padding:12px}.jt{display:flex}.th{position:relative;width:88px;height:58px;border-radius:14px;background:linear-gradient(135deg,#4b6890,#2d4468);flex:none}.th i{position:absolute;font-style:normal;font-size:13px;background:#0b1526d9;border-radius:6px;padding:1px 5px;left:5px;bottom:4px}
.tx{flex:1;padding:5px 11px 0 0}.tx b{display:block;font-size:16px}.tx span{display:block;font-size:14px;color:#cfdcec;margin-top:7px}.tx .or{color:#ff9a55}.cr{width:34px;padding-top:8px}
.rail{height:8px;border-radius:8px;background:#b6cbe455;margin:12px 2px 9px}.fill{height:8px;border-radius:8px;background:linear-gradient(270deg,#57a6ff,#c6b6bb,#ff7526)}.off{background:#9fb2cb}.ft{display:flex;gap:8px;align-items:center}.ft strong{font-size:21px;width:58px;padding-right:4px}
.body{position:absolute;top:81px;left:20px;right:20px}.chs{display:flex;gap:7px}.chs b{white-space:nowrap;height:47px;border-radius:23px;padding:0 13px;display:flex;align-items:center;font-size:15px}.cnt{display:flex;justify-content:space-between;font-size:14px;color:#cfdcec;padding:0 4px;height:63px;align-items:center}s{text-decoration:none;font-size:9px;letter-spacing:3px}
.cl{display:flex;align-items:center;border-radius:25px;background:linear-gradient(#3b4f70,#22365a);border:1px solid #6d82a3;padding:10px;margin-bottom:10px;padding-left:18px}.big{width:104px;height:66px;overflow:hidden}.big em{position:absolute;inset:0;margin:auto;width:32px;height:32px;border-radius:50%;background:#0b1526c0;display:grid;place-items:center}.big u{position:absolute;right:0;bottom:0;height:4px;background:#ff622c}
.moon{position:absolute;left:300px;top:75px}.panel{position:absolute;left:17px;right:17px;top:433px;height:420px;border-radius:28px;background:#f3f8fd;color:#24415f;padding:8px}.tabs{display:flex;gap:4px;align-items:center;height:44px;padding:0 6px;margin-bottom:4px}.tabs b{font-size:16px;font-weight:400;height:38px;padding:0 14px;border-radius:19px;display:flex;align-items:center}.tabs .on{background:#ffe1cf;color:#a93208;font-weight:700}.tabs span{margin-right:auto;padding:0 8px}
.ln{display:flex;align-items:center;gap:12px;height:50px;border-radius:16px;padding:0 10px}.ln small{font-size:13px;width:36px}.ln b{flex:1;font-weight:400;font-size:16px}.ln em{font-style:normal;font-size:13px;color:#5d7693;display:block;margin-top:3px}.ln.q{height:62px}.now{background:#fbdcc8}.now b{font-weight:700;color:#132a46}.now em{color:#a93208}.panel p{font-size:14px;text-align:center;margin:9px 0;color:#4a6482}.panel p svg{vertical-align:middle}
.mkb{position:absolute;left:31px;right:31px;top:285px;height:8px}.mk{position:absolute;width:3px;height:8px;background:#fff}
.dim{position:absolute;inset:0;background:#040a16a8}.sheet{position:absolute;left:12px;right:12px;bottom:12px;border-radius:26px;background:linear-gradient(#34496c,#1f3253);border:1px solid #6d82a3;padding:18px 16px}.sheet h3{margin:0 4px 14px;color:#ff9a55;font-size:19px}.sheet p{font-size:15px;text-align:center;color:#cfdcec;margin:14px 0 2px}
.seg{display:flex;height:48px;border-radius:24px;background:#ffffff18;border:1px solid #ffffff40;padding:2px}.seg b{flex:1;display:flex;align-items:center;justify-content:center;font-weight:400;font-size:16px;border-radius:22px}.seg .hot{font-weight:700}
.sv{height:84px}.sv .th em{position:absolute;inset:0;margin:auto;width:30px;height:30px;border-radius:50%;background:#0b1526c0;display:grid;place-items:center}.sv .tx{padding:0 9px 0 0;white-space:nowrap}.sv .tx b{font-size:15.5px}.ic{display:flex;gap:13px}.gx{position:absolute;left:18px;top:18px}.gate{text-align:center}.fp{color:#ff9a55;margin:20px 0}.patch{position:absolute;left:12px;right:12px;top:738px;height:114px;background:#22365a;border-radius:0 0 25px 25px;font-size:17px}.patch div{display:flex;gap:14px;align-items:center;padding:0 13px;height:54px;background:#ff7a2c30;border-radius:18px;margin:0 6px}.patch b{font-weight:400}.patch section{width:auto;display:flex;gap:14px;align-items:center;padding:10px 19px}
.warn{font-size:15px;line-height:1.6;color:#dbe6f3;text-align:center;padding:12px}'''
for n,l in (('pause',pause),('play',play),('private',secret)):(out/f'five_65_{n}.html').write_text(f'<!doctype html><html dir=rtl><meta charset=utf-8><style>{css}</style>{"".join(l)}')
