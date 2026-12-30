"""python3 docs/mockups/write_words.py SHOTS OUT_DIR: writing the words from the sound, on the real player screens (play_nowords, play_page)."""
import sys,types
from pathlib import Path
here=Path(__file__).resolve().parent;out=Path(sys.argv[2])
m=types.ModuleType('five');m.__file__=str(here/'five_65.py');keep=sys.argv
exec(compile((here/'five_65.py').read_text().rsplit('\nfor n,l in',1)[0],m.__file__,'exec'),m.__dict__)
m.P.update(wave='<path d="M4 10v4M8 7v10M12 4v16M16 8v8M20 10.500v3"/>',cap='<rect x="3" y="5" width="18" height="14" rx="3"/><path d="M7 11.500h3M12 11.500h5M7 15h6M15 15h2"/>',doc='<path d="M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6"/>',pen='<path d="M4 20l1-4.500L16 4.500l3.500 3.500L8.500 19zM14 6.500l3.500 3.500"/>')
phone,btn,I=m.phone,m.btn,m.I
bare,full=m.pic('play_nowords'),m.pic('play_page')
new=f'<div style="position:absolute;left:20px;right:20px;top:528px">{btn("اكتب النص من الصوت","wave",True)}</div>'
ask=f'<div class=dim></div><div class=sheet><h3>اكتب النص من الصوت</h3><p class=q>يسمع سحاب الكلام ويكتبه على جوالك.<br>في أول مرة ينزّل ملف العربية: 30 م.ب.</p><p class=q>هذا المقطع يحتاج نحو دقيقة.</p><div style="display:flex;gap:9px;margin-top:16px">{btn("نزّله واكتب","wave",True,"flex:2")}{btn("إلغاء","",False,"flex:1")}</div></div>'
L=[('0:12','أهلًا بكم في درس الكسور'),('0:16','اليوم نتعلم كيف نجمع نصفًا وربعًا'),('0:21','تخيلوا رغيفًا كاملًا على المائدة'),('0:26','إذا قسمناه من منتصفه صار نصفين'),('0:31','وكل نصف منهما يساوي ربعين')]
def head(icons):return '<div class=tabs><b style="color:#a93208;font-weight:700">النص</b><span class=ics>'+''.join(I(i,21) for i in icons)+'</span></div>'
def lines(l,now=-1):return ''.join(f'<div class="ln {"now" if i==now else ""}"><small>{t}</small><b>{s}</b></div>' for i,(t,s) in enumerate(l))
run='<div class=panel>'+head(['x'])+lines(L[:4])+'<div class="ln faint"><small></small><b>يسمع الآن…</b></div><div class=wr><div class=rail2><i style="width:38%"></i></div><p>كتب 4:35 من 12:05  ·  بقي نحو 40 ثانية</p></div></div>'
note='<div class=by>كتبه سحاب من الصوت، وقد يخطئ. لا تعتمد عليه في القرآن والحديث.</div>'
end='<div class=panel>'+head(['find','cap','doc','down'])+note+lines([('4:54','ثم نجمع النصف مع الربع'),('4:57','فيصير الناتج ثلاثة أرباع'),('5:01','وهذا ما سنتدرّب عليه الآن'),('5:04','افتحوا الكتاب على الصفحة العشرين'),('5:08','نبدأ درس اليوم بالكسور المتساوية'),('5:11','إذا قسّمنا الرغيف إلى نصفين')],3)+'</div>'
fix=f'<div class=dim></div><div class=sheet><h3>صحّح السطر</h3><div class=fld>افتحوا الكتاب على الصفحة العشرين<u></u></div><div style="display:flex;gap:9px;margin-top:14px">{btn("احفظ","",True,"flex:2")}{btn("اسمعه","play",False,"flex:1")}</div></div>'
page=[phone('الآن: مقطع بلا نص',bare,'','يحضر النص من الموقع إن وُجد فيه، وإلا فلا شيء.'),
 phone('بعد: زر جديد',bare,new,'يظهر حين لا يكون للمقطع نص، فيديو كان أو صوتًا.'),
 phone('بعد: أول مرة فقط',bare,ask,'يعرف حجم الملف والوقت قبل أن يبدأ. وبعدها تبدأ الكتابة من لمسة.'),
 phone('بعد: يكتب',bare,run,'تشاهد وهو يكتب، ويكمل ولو خرجت من سحاب.'),
 phone('بعد: انتهى',full,end,'نص كامل: بحث، وترجمة على الشاشة، وملف، ولمس السطر ينقلك إليه.'),
 phone('بعد: تصحيح سطر',full,end+fix,'بضغطة مطولة على السطر. ويبقى تصحيحك في كل مكان.')]
css=m.css+'''.sheet .q{line-height:1.7;margin:6px 0}.ics{display:flex;gap:20px;padding:0 10px!important}.faint b{color:#7f95ad}.wr{position:absolute;left:18px;right:18px;bottom:10px}.rail2{height:8px;border-radius:8px;background:#9fb6cf55}.rail2 i{display:block;height:8px;border-radius:8px;background:linear-gradient(270deg,#57a6ff,#c6b6bb,#ff7526)}.panel .wr p{font-size:15px;margin:10px 0 4px}
.by{font-size:13.5px;line-height:1.5;text-align:center;color:#4a6482;background:#dfeaf5;border-radius:14px;padding:7px 8px;margin:0 6px 6px}.fld{background:#ffffff1c;border:1px solid #ff9a55;border-radius:16px;padding:15px 14px;font-size:17px}.fld u{display:inline-block;width:2px;height:19px;background:#ff9a55;margin-right:3px;vertical-align:middle}'''
(out/'write_words.html').write_text(f'<!doctype html><html dir=rtl><meta charset=utf-8><style>{css}</style>{"".join(page)}')
