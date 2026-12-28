"""python3 docs/mockups/follow_64.py OUT.html night|day : following a channel or a list (drawn on top of send_52.py)."""
import sys
from pathlib import Path
s52=(Path(__file__).parent/'send_52.py').read_text();args=sys.argv[:]
exec(s52[:s52.index("share=phone(")].replace('Path(__file__).parent',f'Path({str(Path(__file__).parent)!r})'));out,mode=args[1:3]
keep=s52[s52.index("css=css;exec("):s52.index("rows=[(")]
pics['desert']=pics.get('desert') or next(v for k,v in pics.items() if k not in ('class','bread'))
ico.update(bell='<path d="M6 17V11q0-6 6-6t6 6v6l1.500 2h-15ZM10 21.500q2 1.500 4 0M12 5V3"/>',bon='<path d="M6 17V11q0-6 6-6t6 6v6l1.500 2h-15ZM10 21.500q2 1.500 4 0M12 5V3M2.500 10q0-4 3-6.500M21.500 10q0-4-3-6.500"/>')
def item(on,k,t,d,new=''):return f'<div class=it>{tick(on)}{ph(k,84,52,False,d)}<div class=tx><b>{t}</b>{f"<span class=st2>{new}</span>" if new else ""}</div></div>'
def who(k,t,s,n=0):return f'<div class="job g fw"><div class=jt><div class=av style="background:{k}">{t[0]}</div><div class=tx><b>{t}</b><span>{s}</span></div>{f"<i class=hot>{n}</i>" if n else ""}<b class=dots>•••</b></div></div>'
C1,C2,C3='#8a5a2f','#2f6b57','#3b5b9a'
found=phone(big+'<div class=body style="top:176px">'+field('')+f'<div class="job g"><div class=jt><div class=av style="background:{C1}">م</div><div class=tx><b>مطبخ أم خالد</b><span>قناة · أكثر من 100 مقطع</span></div></div>'
 +f'<div class="btn g fo">{I("bell",22)} تابِع القناة</div><div>'+item(1,'bread','وصفة خبز الطابون في البيت','2:47')+item(0,'class','أسرار العجين الطري','6:10')+item(0,'desert','شوربة العدس في عشر دقائق','4:32')+f'</div><div class="hot btn">{I("down",20)} تحميل المختار · 1</div></div></div>',0)
note=bare(f'<div class=lk><b>7:12</b><span>الاثنين 28 ديسمبر</span></div><div class=body style="top:300px"><div class="job g nt"><div class=jt><div class=logo2></div><div class=tx><b>جديد في متابعاتك</b><span>مطبخ أم خالد: مقطعان · تلاوات الحرم: مقطع</span></div></div></div><p class=q>إشعار واحد في اليوم، وفقط إن نزل جديد</p></div>')
home=phone(big+'<div class=body style="top:176px">'+field('')+q0+f'<div class="hot go">{I("down")} تحميل</div><p>أسرع طريقة: شارك من أي تطبيق إلى سحاب</p><div class="job g fw"><div class=jt>{I("bon",26)}<div class=tx><b>متابعاتي</b><span>3 مقاطع جديدة</span></div><i class=hot>3</i></div></div></div>',0) if 'q0' in globals() else ''
if not home:
 seg='<div class="sg g">'+''.join(f'<b class="{"hot" if i==0 else ""}">{t}</b>' for i,t in enumerate(('فيديو','صوت','نص','ملفات')))+'</div>'
 home=phone(big+'<div class=body style="top:176px">'+field('')+seg+f'<div class="hot go">{I("down")} تحميل</div><p>أسرع طريقة: شارك من أي تطبيق إلى سحاب</p><div class="job g fw"><div class=jt>{I("bon",26)}<div class=tx><b>متابعاتي</b><span>3 مقاطع جديدة</span></div><i class=hot>3</i></div></div></div>',0)
mine=bare(top('متابعاتي')+'<div class=body style="top:98px">'+who(C1,'مطبخ أم خالد','مقطعان جديدان',2)+who(C2,'تلاوات الحرم','مقطع جديد',1)+who(C3,'دروس الرياضيات للصف الرابع','لا جديد منذ 3 أيام')+f'<p class=q>يفحصها سحاب مرة في اليوم · آخر فحص 7:12 ص</p></div><div class="btn g ft">{I("find",22)} افحص الآن</div>')
new=bare(top('مطبخ أم خالد')+'<div class=body style="top:98px"><div class="job g"><div>'+item(1,'bread','كعك العيد بالسمسم','8:20','جديد · اليوم')+item(1,'desert','مربى المشمش بلا سكر','5:41','جديد · أمس')+item(0,'bread','وصفة خبز الطابون في البيت','2:47')+item(0,'class','أسرار العجين الطري','6:10')+f'</div></div><p class=q>الجديد مختار وحده، والباقي كما تختار</p></div><div class="hot ft">{I("down",22)} تحميل المختار · 2</div>')
sheet=bare(top('متابعاتي')+'<div class=body style="top:98px">'+who(C1,'مطبخ أم خالد','مقطعان جديدان',2)+who(C2,'تلاوات الحرم','مقطع جديد',1)+f'</div><div class=dim></div><div class="sheet"><b class=st>مطبخ أم خالد</b><small>عند نزول جديد</small><section class="two"><div class="hot tl">{I("bell",30)}<b>أخبرني</b><span>وأنا أختار</span></div><div class="g tl">{I("down",30)}<b>احفظه وحده</b><span>عبر Wi-Fi فقط</span></div></section><div>{I("x")}<span>إلغاء المتابعة</span></div></div>')
exec(keep)
css+='''.av{width:52px;height:52px;border-radius:18px;display:grid;place-items:center;color:#fff;font:700 24px T;flex:none}.it{display:flex;align-items:center;gap:10px;padding:8px 0}.it .tx b{font-size:15.5px}.fo{margin:2px 0 4px;width:100%}.fw .jt{align-items:center}.fw .jt .tx{flex:1}.fw .jt>i.hot{width:30px;height:30px;border-radius:11px;display:grid;place-items:center;font:700 16px T}
.lk{position:absolute;top:84px;left:0;right:0;text-align:center;color:#fff}.lk b{display:block;font:500 84px T;line-height:1.1}.lk span{font-size:19px}.logo2{width:52px;height:52px;border-radius:16px;background:linear-gradient(135deg,#ff9838,#ff4a05);flex:none;display:grid;place-items:center}.job .btn{width:auto}'''
css+='.dots{font-size:9px;letter-spacing:3px;opacity:.7;flex:none;margin-inline-start:4px}'
note=note.replace('<div class=logo2></div>',f'<div class=logo2 style="color:#fff">{I("down",28)}</div>')
rows=[('المتابعة',[('رابط قناة أو قائمة: زر «تابِع»',found),('إشعار واحد في اليوم',note),('الرئيسية: سطر واحد',home)]),('الجديد',[('كل ما تتابعه',mine),('تلمس القناة فتختار',new),('⋯ ماذا يفعل عند الجديد؟',sheet)])]
Path(out).write_text(('<!doctype html><meta charset=utf-8><style>'+css+'.mini{height:%.0fpx}</style>'%mh+''.join(f'<h2>{t}</h2><div class=r>'+''.join(f'<div><h3>{a}</h3>{p}</div>' for a,p in ps)+'</div>' for t,ps in rows)).replace('رابط الفيديو','الرابط'))
