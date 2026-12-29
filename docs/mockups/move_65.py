"""python3 docs/mockups/move_65.py SHOTS MOVE.png OUT.html: the transfer as a section of the bar, before (real screens) and after."""
import sys
from pathlib import Path
from PIL import Image
here=Path(__file__).parent;args=sys.argv[:];src=(here/'five_65.py').read_text().replace('Path(__file__)',f'Path({str(here/"five_65.py")!r})')
sys.argv=['x',args[1],'.'];exec(src[:src.index("for n,l in (")])
real=pic
def pic2(path):
    import io as o;f=o.BytesIO();Image.open(path).convert('RGB').resize((784,1740)).save(f,'PNG');return 'data:image/png;base64,'+base64.b64encode(f.getvalue()).decode()
P.update(home='<path d="M4 11q0-1.500 1.200-2.400L12 3.500l6.800 5.100Q20 9.500 20 11v6q0 3.500-3.500 3.500h-9Q4 20.500 4 17ZM10 16.500h4"/>',arc='<rect x="2.500" y="4" width="19" height="5" rx="1.800"/><path d="M4.500 9v8q0 3 3 3h9q3 0 3-3V9M10 13h4"/>',near='<path d="M12 18.500v.1M8.700 15.300q3.300-3 6.600 0M5.700 12.200q6.300-5.800 12.600 0M2.800 9q9.200-8.200 18.400 0"/>',set='<path d="M2.500 7H5M11 7h10.500M2.500 17H13M19 17h2.500"/><circle cx="8" cy="7" r="3"/><circle cx="16" cy="17" r="3"/>',get='<path d="M12 4v11M7 10.500l5 5 5-5M4 20h16"/>',put='<path d="M12 15.500V4M7 9l5-5 5 5M4 20h16"/>',phone='<rect x="6.500" y="2.500" width="11" height="19" rx="2.800"/><path d="M11 18.500h2"/>',up='<path d="M12 20V6M6.500 11L12 5.500l5.500 5.500"/>',dn='<path d="M12 4v14M6.500 13l5.500 5.500 5.500-5.500"/>')
def bar4(on):return '<div class=cover></div><div class=nav>'+''.join(f'<b class="{"hot" if k==on else ""}">{I(k,24)}{t if k==on else ""}</b>' for k,t in (('home','الرئيسية'),('arc','الأرشيف'),('near','النقل'),('set','الإعدادات')))+'</div>'
big='<div class=two><div class="hot tl">'+I('put',36)+'<b>إرسال</b><span>أي شيء من جوالك</span></div><div class="gl tl">'+I('get',36)+'<b>استلام</b><span>من جوال قريب</span></div></div>'
def past(k,who,what,when):return f'<div class="cl ps"><div class="av {k}">{I(k,22)}</div><div class=tx><b>{who}</b><span>{what}</span></div><small>{when}</small></div>'
title='<div class=ttl>النقل</div>'
empty=real('lib_n_group',(76,650))
page='<div class=body>'+big+'<div class=lbl>آخر ما نُقل</div>'+past('up','إلى جوال خالد','ملفان  ·  144 م.ب','اليوم')+past('dn','من جوال أبي','12 صورة  ·  61 م.ب','أمس')+past('up','إلى Galaxy Tab A9','سورة الملك  ·  9 م.ب','23 ديسمبر')+'</div>'
first='<div class=body>'+big+'<div class=warn style="padding:34px 18px">بلا إنترنت، مباشرة بين الجوالين.<br>في الجوال الآخر افتح سحاب والمس «النقل».</div></div>'
arch='<div class=body>'+chips('الكل')+count('9 ملفات  ·  875 م.ب')+clip(1,'رحلة الشتاء إلى وادي رم','أمس 4:56 م  ·  54 م.ب',0,'4:32')+clip(2,'وصفة خبز الطابون','25 ديسمبر  ·  72 م.ب',0,'12:05')+clip(3,'سورة الملك','23 ديسمبر  ·  9 م.ب',62)+clip(4,'الكسور المتساوية','22 ديسمبر  ·  89 م.ب',100,'12:05')+'</div>'
l=[phone('الآن: زر في الأرشيف ثم نافذة',pic2(args[2]),'','من يستلم يفتح الأرشيف، ثم «نقل»، ثم «استلام».'),
 phone('بعد: قسم النقل',empty,title+page+bar4('near'),'لمسة واحدة تصل بك، وتحتها آخر ما نُقل ومع من.'),
 phone('بعد: أول مرة',empty,title+first+bar4('near'),'قبل أي نقل: سطران يشرحان الطريقة.'),
 phone('بعد: الأرشيف أهدأ',empty,arch+bar4('arc'),'ذهب زر «نقل»، ويبقى الإرسال في قائمة كل ملف.')]
css+='''.cover{position:absolute;left:0;right:0;bottom:0;height:84px;background:linear-gradient(#0f1e3e00,#0f1e3e 30%)}.nav{position:absolute;left:14px;right:14px;bottom:13px;height:61px;border-radius:30px;background:linear-gradient(#3b4f70,#22365a);border:1px solid #6d82a3;padding:3px;display:flex}.nav b{flex:1;display:flex;align-items:center;justify-content:center;gap:9px;font-size:16px;border-radius:27px;color:#cfdcec}.nav .hot{flex:2;color:#fff}
.ttl{position:absolute;right:14px;top:22px;width:130px;height:44px;background:#050f22;font-weight:700;font-size:25px;padding:6px 6px}.two{display:flex;gap:10px;margin-top:6px}.tl{flex:1;height:150px;border-radius:26px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:9px}.tl b{font-size:19px}.tl span{font-size:14px}.lbl{color:#ff9a55;font-weight:700;font-size:16px;margin:24px 4px 12px}.ps{height:76px;padding:10px 14px}.ps small{font-size:13px;color:#cfdcec}.av{width:46px;height:46px;border-radius:17px;display:grid;place-items:center;background:#ffffff1c}.av.dn{color:#7fc0ff}.av.up{color:#ff9a55}'''
Path(args[3]).write_text(f'<!doctype html><html dir=rtl><meta charset=utf-8><style>{css}</style>{"".join(l)}')
