"""python3 docs/mockups/library_53.py OUT.html night|day : the library (drawn on top of pages_51.py, with the pages of 5.2)."""
import sys
from pathlib import Path
out,mode=sys.argv[1:3];src=(Path(__file__).parent/'pages_51.py').read_text()
exec(src[:src.index("video=bare(")]);css0=src[src.index("css=css.replace('width:1732px'"):src.index("Path(out).write_text")]
ico.update(get='<path d="M12 4v11M7 10.5l5 5 5-5M4 20h16"/>',near='<path d="M12 19.2v.1M8.5 15.7q3.5-3.2 7 0M5.4 12.4q6.6-6 13.2 0M2.5 9q9.500-8.500 19 0"/>')
pics.update(l1='linear-gradient(135deg,#2f6b57,#1d4a3c)',l2='linear-gradient(135deg,#3a5f8f,#1f3860)',l3='linear-gradient(135deg,#8a5a34,#4c2e18)',l4='linear-gradient(135deg,#6b4a86,#3b2550)',snd='linear-gradient(135deg,#8fbfe4,#4b86b8)')
tick=lambda on:f'<i class="tk {"hot" if on else ""}">{I("ok",16) if on else ""}</i>'
def seen(c,p,line=''):
 c=c.replace('</s></div>',f'</s><i class=pg style="width:{p}%"></i></div>',1)
 return c.replace('<span>',f'<span class=st2>{line}</span><span>',1) if line else c
GR=['الكل','دورة الكسور','تلاوات','أناشيد']
def chips(on):return '<div class=ch><b class=g>'+I('find',20)+'</b>'+''.join(f'<b class="{"hot" if i==on else "g"}">{t}</b>' for i,t in enumerate(GR))+'</div>'
def line(t,b=''):return f'<div class=lh><small>{t}</small>{b}</div>'
get=f'<div class="btn g rc">{I("get",20)} استلام</div>'
snd=card('snd','13:40','سورة الملك','أمس · 9 م.ب').replace('<div class=th','<div class="th mus"',1)
FL=[card(*A[0]),seen(card(*A[1]),35,'وقفت عند 4:26'),snd,card(*A[2])]
home=phone(small('الأرشيف')+'<div class=body style="top:96px">'+chips(0)+line('18 ملفًا · 1.4 ج.ب',get)+''.join(FL)+'</div>',1)
LS=[('l1','12:05','1 · ما الكسر؟','شاهدته · 96 م.ب'),('l2','10:40','2 · الكسور المتساوية','شاهدته · 88 م.ب'),('l3','14:12','3 · جمع الكسور','110 م.ب'),('l4','9:58','4 · طرح الكسور','80 م.ب')]
lc=[seen(card(*LS[0]),100),seen(card(*LS[1]),100),seen(card(*LS[2]),45,'وقفت عند 6:23'),card(*LS[3])]
group=phone(small('الأرشيف')+'<div class=body style="top:96px">'+chips(1)+line('4 دروس · 374 م.ب',f'<i class=rb>{I("dots",22)}</i>')+f'<div class="hot go">{I("play",22)} أكمل الدرس 3</div>'+''.join(lc)+'</div>',1)
find=phone(small('الأرشيف')+f'<div class=body style="top:100px"><div class="field g">{I("find",20)}<span class=u style="direction:rtl">نصف</span><i class=rb>{I("x",20)}</i></div><small>في الأسماء</small>'+card('l2','6:30','قراءة نصف جزء','تلاوات · 14 م.ب')+f'<small>داخل الكلام</small><div class="card g">{th("l1","12:05")}<div class=tx><b>ما الكسر؟</b><span>…الرغيف إلى <mark>نصفين</mark> فكل…</span><span class=st2>{I("play",14)} 4:16</span></div></div><div class="card g">{th("l3","14:12")}<div class=tx><b>جمع الكسور</b><span>…ثم نجمع <mark>النصف</mark> مع الربع…</span><span class=st2>{I("play",14)} 2:08 · وفي 3 مواضع أخرى</span></div></div></div>',1)
def pk(c,on):return f'<div class="sel {"on" if on else ""}">{c.replace("<div class=more>"+I("dots",20)+"</div>",tick(on))}</div>'
select=f'<div class=p>{sky()}<div class=bar1 style="right:16px;left:16px"><i class=rb>{I("x",22)}</i><b>اخترت 2 · 57 م.ب</b><u class=allb>الكل</u></div><div class=body style="top:96px">'+pk(FL[0],1)+pk(FL[1],0)+pk(FL[2],1)+pk(FL[3],0)+f'</div><div class="nb g act">'+''.join(f'<div class="{c}">{I(k,22)}<b>{t}</b></div>' for k,t,c in (('share','مشاركة',''),('dir','مجموعة',''),('small','تصغير',''),('bin','حذف','red')))+'</div></div>'
OLD=[('rum','42:10','محاضرة الشتاء','شاهدته قبل 12 يومًا · 310 م.ب'),('l2','31:05','صيانة الدراجة','شاهدته قبل 20 يومًا · 210 م.ب'),('bread','18:22','خبز التنور','شاهدته قبل شهر · 130 م.ب')]
store=bare(top('المساحة')+f'<div class=body style="top:98px"><div class="job g"><div class=dsk><b>1.4 ج.ب</b><span>لسحاب من جوالك</span></div><div class=stk><i style="width:47%;background:#ff720d"></i><i style="width:13%;background:#ffb27a"></i><i style="width:40%;background:#57a6ff"></i></div><div class=lg><span><i style="background:#ff720d"></i>شاهدته</span><span><i style="background:#ffb27a"></i>صوت</span><span><i style="background:#57a6ff"></i>لم تكمله</span></div></div><small>شاهدته كاملًا ولم تعد إليه</small>'+''.join(pk(card(*w),i!=2) for i,w in enumerate(OLD))+f'</div><div class="ft hot">{I("bin",22)} احذف 2 · 520 م.ب</div>')
shrink=phone(small('الأرشيف')+'<div class=body style="top:96px">'+chips(0)+line('18 ملفًا · 1.4 ج.ب',get)+''.join(FL)+f'</div><div class=dim></div><div class="sheet"><b class=st>تصغير للإرسال</b><small>شرح درس الكسور · 96 م.ب</small><section class="sg g"><b class=hot>16 م.ب</b><b>50 م.ب</b><b>نصفه</b></section><p class=q>الصورة أقل وضوحًا، والصوت كما هو.<br>يأخذ نحو 4 دقائق، والأصل يبقى.</p><section class=jb style="margin:14px 0 8px"><b class="hot btn" style="flex:2">{I("small",20)} صغّره ثم شاركه</b><b class="btn g">إلغاء</b></section></div>',1)
exec(css0)
css+='''.lh{display:flex;justify-content:space-between;align-items:center;min-height:44px}.rc{height:44px;padding:0 16px;border-radius:17px;flex:none}.lh .rb{color:INK}.mus u{display:none}.mus:before{content:"♪";position:absolute;inset:0;display:grid;place-items:center;font-size:30px;color:#fff}.th{position:relative}
.sel .card{border:2px solid transparent}.sel.on .card{border-color:#ff720d;background:SELBG}.sel .tk{flex:none;margin-left:6px}.allb{text-decoration:none;font-size:15px;padding:9px 16px;border-radius:15px;background:#ffffff33;margin-right:auto}.act div{flex-direction:column;gap:3px!important;font-size:13px}.act b{font-size:13px;font-weight:500}.nb.act{height:68px;border-radius:26px}
.dsk{display:flex;align-items:baseline;gap:10px;color:INK}.dsk b{font:700 30px T}.dsk span{font-size:15px;color:SEC}.stk{display:flex;gap:3px;height:12px;border-radius:8px;overflow:hidden}.lg{display:flex;gap:18px;font-size:14px;color:SEC}.lg span{display:flex;gap:7px;align-items:center}.lg i{width:10px;height:10px;border-radius:4px}.go{display:flex;align-items:center;justify-content:center;gap:9px}'''.replace('SELBG','#ff720d33' if night else 'linear-gradient(#fffffff2,#ffe6d5f2)').replace('INK',V['ink']).replace('SEC',V['sec'])
rows=[('المجموعات والبحث',[('الأرشيف ومجموعاته',home),('القائمة المحمّلة مجموعة وحدها',group),('البحث، حتى داخل الكلام',find)]),('الترتيب والمساحة',[('ضغط مطوّل يختار أكثر من ملف',select),('ما يمكن حذفه',store),('تصغير للإرسال',shrink)])]
Path(out).write_text('<!doctype html><meta charset=utf-8><style>'+css+'.mini{height:%.0fpx}</style>'%mh+''.join(f'<h2>{t}</h2><div class=r>'+''.join(f'<div><h3>{a}</h3>{p}</div>' for a,p in ps)+'</div>' for t,ps in rows))
