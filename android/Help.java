package app.sahab.video;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** «المساعدة»: what Sahab does, the questions people ask, and what each sign means. A failed download opens it at its own answer. */
public class Help extends Look{
 /** Question, answer, and what may be opened from it: its words, its place. */
 static final String[][] ASKED={
  {"share","كيف أشارك الرابط إلى سحاب؟","في التطبيق الآخر المس «مشاركة»، ثم اختر «سحاب». إن لم تره في الصف الأول فالمس «المزيد». أو انسخ الرابط والصقه في الرئيسية."},
  {"where","أين تُحفظ الملفات؟","في الأرشيف داخل سحاب، وفي جوالك أيضًا: الفيديو في مجلد Movies ثم Sahab، والصوت في Music، والصور في Pictures، والباقي في Download.","افتح الأرشيف","page1"},
  {"fail","لماذا فشل التحميل؟","قد يكون الموقع مشغولًا أو غيّر طريقته، أو حُذف المقطع. أعد المحاولة بعد قليل، فإن تكرر فالمس «أبلغنا» في بطاقته لنصلحه."},
  {"login","لماذا يطلب الموقع تسجيل الدخول؟","لأن صاحب الفيديو جعله خاصًا أو للمشتركين. إن كان حسابك يراه في الموقع، فسجّل الدخول من الإعدادات ثم أعد المحاولة. أما يوتيوب فلا تسمح به جوجل داخل التطبيقات.","افتح الإعدادات","page3"},
  {"secret","هل يرى سحاب كلمة السر؟","لا. تكتبها في صفحة الموقع نفسه، ولا يقرؤها سحاب ولا يحفظها. ويبقى دخولك في جوالك وحده، وتستطيع الخروج منه متى شئت."},
  {"cannot","ما الذي لا يحمّله سحاب؟","المحذوف، والمدفوع والمحمي، وما منعه صاحبه في بلدك، والبث المباشر قبل أن ينتهي."},
  {"wait","الموقع يقول «يجهّز الرابط»، ماذا أفعل؟","افتح الصفحة في متصفحك وانتظر حتى يجهز الرابط، ثم اضغط زر التحميل مطولًا وشارك رابطه إلى سحاب."},
  {"files","لماذا لا تظهر ملفات الصفحة؟","بعض الصفحات لا تُظهر ملفاتها إلا بعد الدخول أو الضغط على زر. افتحها في متصفحك، واضغط على الملف مطولًا، ثم شارك رابطه إلى سحاب."},
  {"telegram","كيف أحمّل فيديو من تليجرام؟","من قناة عامة: انسخ رابط المنشور والصقه هنا. ومن غيرها، أو إن كان الفيديو كبيرًا: افتحه في تليجرام، ومن خياراته المس «مشاركة» واختر سحاب ثم «احفظه في سحاب». إن لم تجد المشاركة، فصاحب القناة منع حفظه، ولا يتجاوز سحاب ذلك."},
  {"words","لماذا لا أجد النص أو الترجمة؟","يأخذ سحاب النص الذي وضعه الموقع. وإن لم يضع شيئًا، فاكتبه من الصوت بزر تحت المشغّل، أو أضف ملف ترجمة من جوالك."},
  {"voice","كيف أكتب النص من الصوت؟","افتح الفيديو أو الصوت، والمس تحته «اكتب النص من الصوت». ينزّل ملف العربية مرة واحدة، ثم يعمل بلا إنترنت، ولا يخرج الصوت من جوالك. وتصحح السطر المضيء بلمس القلم بجانبه. يفهم الفصحى والأخبار جيدًا، ويخطئ أكثر في العامية والأغاني، ولا يكتب التلاوات."},
  {"small","كيف أحصل على نسخة أصغر؟","اختر 480 أو 720 قبل التحميل. وإن حمّلته، فالمس ⋯ بجانبه في الأرشيف واختر «تصغير للإرسال».","افتح الأرشيف","page1"},
  {"fast","كيف أجعل التحميل أسرع؟","اختر «سريعة» أو «أسرع» من الإعدادات. يظهر الفرق مع الملفات الكبيرة، ولا يتجاوز سرعة الإنترنت عندك.","افتح الإعدادات","page3"},
  {"net","هل يكمل التحميل إن خرجت أو انقطع الإنترنت؟","نعم، يكمل ولو خرجت أو أقفلت الشاشة. وإن انقطع الإنترنت ينتظر عودته نصف ساعة، ثم تعيد المحاولة أنت."},
  {"later","كيف أؤجل التحميل إلى الواي فاي أو الليل؟","المس الساعة في بطاقته واختر الوقت، أو «حمّله لاحقًا» في نافذة المشاركة، أو اضغط زر «تحميل» مطولًا. يبدأ وحده ولو أغلقت سحاب، وقد يؤخره الجوال قليلًا ليوفر البطارية."},
  {"tile","كيف أحمّل رابطًا نسخته دون فتح سحاب؟","أضف زر سحاب إلى الإعدادات السريعة التي تنزل من أعلى الشاشة. ثم انسخ الرابط من أي تطبيق والمس الزر.","افتح الإعدادات","page3"},
  {"move","كيف أنقل ملفاتي إلى جوال آخر؟","افتح «النقل» في الجوالين: «إرسال» في هذا و«استلام» في الآخر. يعمل بلا إنترنت، ويرسل أي شيء من جوالك.","افتح النقل","page2"},
  {"pause","كيف أوقف التحميل ثم أكمله؟","المس ⏸ في بطاقته، فيبقى ما نزل منه. والمس السهمين ليكمل من حيث توقف، ولو أغلقت سحاب بينهما."},
  {"hold","كيف أسرّع أو أرجع بإصبعي؟","على الفيديو أو على صورة الصوت: اضغط مطولًا يسارًا ليسرع، ويمينًا ليرجع، واسحب وأنت ضاغط لتزيد السرعة. ومرّر إصبعك لليسار أو اليمين لتقفز، أو المس مرتين لعشر ثوانٍ."},
  {"loud","الصوت خافت، كيف أرفعه أكثر؟","اسحب إصبعك إلى أعلى في يمين الفيديو أو صورة الصوت حتى 100%، ثم ارفعه واسحب ثانية حتى 300%. يعود إلى المعتاد حين تغلق المشغّل. ارفعه قليلًا قليلًا مع السماعات، وقد يتشوه صوت كان عاليًا من أصله."},
  {"row","كيف أشغّل ملفاتي واحدًا بعد الآخر؟","ضعها في مجموعة: في الأرشيف المس ⋯ ثم «إلى مجموعة». ثم افتح المجموعة والمس «شغّل الكل». تتتابع والشاشة مقفلة أيضًا، وترى دورها في «القائمة» داخل المشغّل.","افتح الأرشيف","page1"},
  {"chapters","أين فصول الفيديو؟","تحت المشغّل، إن قسّمه صاحبه إلى فصول. المس الفصل لتذهب إليه، والسهمين لتحفظه وحده. تظهر فيما تحمّله من الآن."},
  {"hide","كيف أخفي ملفًا؟","في الأرشيف المس ⋯ بجانبه ثم «إلى المجلد الخاص». يخرج من معرض الجوال، ولا يُفتح إلا ببصمتك أو قفل جوالك. وإن حذفت سحاب حُذف معه، فأخرجه قبل ذلك.","افتح الأرشيف","page1"},
  {"space","لا توجد مساحة كافية، ماذا أفعل؟","يعرض لك سحاب ما أنهيته وما أكبر ملفاتك، وأنت تختار ما يُحذف.","أفرغ مساحة","space"},
  {"store","لماذا يقول الجوال «مصدر غير معروف»؟","لأن سحاب لا يأتي من متجر Google Play. اسمح بالتثبيت، ولا تثبّته إلا من صفحته أو من داخل التطبيق."},
  {"new","كيف أحدّث سحاب؟","يخبرك بإشعار حين تصدر نسخة جديدة، وتثبّتها من الإعدادات. وتبقى ملفاتك كما هي.","افتح التحديثات","new"},
  {"know","ماذا يعرف سحاب عني؟","لا شيء عنك. بلا حساب ولا إعلانات، وروابطك وملفاتك تبقى في جوالك. يعدّ الجوالات التي تستعمله مرة في اليوم، دون اسم ولا رقم، وتستطيع إيقاف ذلك من الإعدادات."}};
 /** Which answer belongs to a failure; null where the card has said all there is. */
 static String of(String kind){
  switch(kind){case "login":case "files":case "words":case "space":return kind;case "tg":case "tgc":case "tgn":return "telegram";case "gone":case "geo":case "drm":case "live":return "cannot";case "net":return "net";case "other":case "link":return "fail";default:return null;}
 }
 static Intent at(Context c,String key){return new Intent(c,Help.class).putExtra("at",key);}
 static final Object[][] CAN={{SHARE,"شارك الرابط إلى سحاب","من أي تطبيق، بزر المشاركة","كيف؟","?share"},{DOWN,"فيديو أو صوت أو نص أو ملفات","تختار قبل التحميل","جرّبه","page0"},{BELL,"تابِع قناة أو قائمة","يخبرك بالجديد","جرّبه","follow"},{LOOP,"كرّر أو قص أو صغّر","في المشغّل، بعد التحميل","جرّبه","page1"},{PHONE,"أرسل إلى جوال آخر","بلا إنترنت","جرّبه","page2"}};
 /** The signs, where they are met: sign, name, what it does. They are drawn by the app's own hand, so they never differ from it. */
 static final Object[][] SIGNS={
  {"رموز المشغّل",CUT,"قص مقطع","تحفظ جزءًا وحده، أو تحذف جزءًا، أو تقسّمه لحالة واتساب",LOOP,"كرّر جزءًا","المس عند بدايته ثم عند نهايته",SHOT,"حفظ لقطة","الصورة الظاهرة الآن، في معرض جوالك",FLOAT,"نافذة صغيرة","يبقى الفيديو فوق التطبيقات الأخرى",EAR,"الصوت فقط","يكمل صوتًا وأنت خارج الصفحة",CAST,"شاشة خارجية","تلفاز أو شاشة متصلة بجوالك",FULL,"ملء الشاشة","تلمس الصورة فتظهر الأزرار",SIZE,"طريقة العرض","يملأ الشاشة أو يبقى كاملًا",LOCK,"قفل اللمس","لا يعمل شيء حتى تضغط القفل مطولًا",CC,"الترجمة","تظهر على الصورة أو تختفي"},
  {"رموز النص تحت الفيديو",WAVE,"اكتب النص من الصوت","يسمع الكلام العربي ويكتبه، حين لا نص للمقطع",PEN,"صحّح السطر","تكتب الصواب مكان الخطأ",FIND,"بحث في النص","تلمس الكلمة فيذهب إليها الفيديو",CC,"إضافة ترجمة وضبطها","من ملف في جوالك، وتقديمها أو تأخيرها",PAGE,"قراءة النص كاملًا","في صفحة وحده، للقراءة والنسخ",DOWN,"حفظ النص","ملفًا في جوالك"},
  {"رموز الأرشيف",DOTS,"خيارات الملف","كل ما يمكن فعله به",FIND,"بحث في الأرشيف","في الأسماء وفي الكلام داخل المقاطع",BOX,"مجموعة","تجمع ملفات تحت اسم واحد",SHARE,"مشاركة","إلى جوال قريب أو إلى تطبيق آخر",SMALL,"تصغير","نسخة أصغر، ويبقى الأصل",NOTE,"حفظ الصوت وحده","من فيديو محفوظ",PEN,"تغيير الاسم","ويتغير في جوالك أيضًا",BIN,"حذف","مع «تراجع» لثوانٍ"},
  {"رموز التحميل",LINK,"الرابط","تلصقه هنا",BELL,"متابعة","يخبرك بجديد القناة أو القائمة",BOLT,"السرعة","برق أو اثنان أو ثلاثة",AGAIN,"أعد المحاولة","يبدأ التحميل من جديد",FLAG,"أبلغنا","يرسل لنا الرابط الذي لم يعمل",PAUSE,"إيقاف مؤقت","يبقى ما نزل، ويكمل حين تريد",CLOCK,"تأجيل","يبدأ وحده عند الواي فاي أو في الليل",DOWN,"أكمل التحميل","من حيث توقف",CROSS,"إلغاء أو إزالة","يبقى الملف المحفوظ في الأرشيف"}};
 LinearLayout body;ScrollView roll;EditText find;String open="",word="";
 public void onCreate(Bundle b){super.onCreate(b);look();foot=16;open=b!=null?b.getString("open",""):String.valueOf(getIntent().getStringExtra("at"));word=b!=null?b.getString("word",""):"";render();go(open);}
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);open=String.valueOf(i.getStringExtra("at"));word="";render();go(open);}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("open",open);b.putString("word",word);}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 protected void onResume(){super.onResume();Work.visible=true;}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 public void onBackPressed(){if(!word.isEmpty()){find.setText("");return;}super.onBackPressed();}
 void render(){
  hideSnack();look();FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);all.setPadding(dp(14),dp(8),dp(14),0);area.addView(all,-1,-1);all.addView(top("المساعدة"),-1,-2);
  LinearLayout line=box(true);panel(line);line.setPadding(dp(8),dp(2),dp(4),dp(2));find=field("ابحث في المساعدة");find.setInputType(1);find.setCompoundDrawables(null,null,symbol(FIND,20,secondary()),null);find.setText(word);line.addView(find,new LinearLayout.LayoutParams(0,dp(50),1));add(all,line,0);
  roll=slim(new ScrollView(this));roll.setClipToPadding(false);roll.setPadding(0,0,0,dp(20));body=box(false);body.setFocusableInTouchMode(true);roll.addView(body);all.addView(roll,new LinearLayout.LayoutParams(-1,0,1));setContentView(stage);fill();
  find.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable e){String w=e.toString().trim();if(w.equals(word))return;word=w;open="";fill();roll.scrollTo(0,0);}
  });
 }
 /** The words of a search, wherever they stand in it. */
 static boolean has(String k,String... in){String all=Words.fold(String.join(" ",in),null);for(String w:k.split(" "))if(!all.contains(w.length()>4&&w.startsWith("ال")?w.substring(2):w))return false;return true;}
 CharSequence light(String s){
  String k=Words.fold(word,null);if(k.isEmpty())return s;int[] map=new int[s.length()+1];String low=Words.fold(s,map);SpannableString t=new SpannableString(s);
  for(String w:k.split(" ")){if(w.length()<2)continue;int i=low.indexOf(w);if(i<0)continue;t.setSpan(new android.text.style.BackgroundColorSpan(night?0x66ff7a1c:0x44ff7a1c),map[i],map[i+w.length()-1]+1,0);}
  return t;
 }
 LinearLayout card(String name){LinearLayout l=box(false);panel(l);l.setPadding(dp(12),dp(8),dp(12),dp(8));if(!name.isEmpty()){TextView t=label(name,17,orange);t.setTypeface(bold);l.addView(t);}add(body,l,0);return l;}
 void fill(){
  body.removeAllViews();String k=Words.fold(word,null).trim();
  if(k.isEmpty()){
   LinearLayout l=card("ماذا يفعل سحاب؟");
   for(Object[] c:CAN){rule(l);LinearLayout r=sign(l,(Integer)c[0],(String)c[1],(String)c[2]);TextView b=button((String)c[3],false,()->to((String)c[4]));b.setMinHeight(dp(48));b.setPadding(dp(14),0,dp(14),0);b.setContentDescription(c[3]+"، "+c[1]);r.addView(b,-2,-2);}
   l=card("أسئلة شائعة");for(String[] q:ASKED)ask(l,q);
   l=card("دليل الرموز");for(Object[] g:SIGNS)signs(l,g);
  }else{
   List<String[]> found=new ArrayList<>();for(String[] q:ASKED)if(has(k,q[1],q[2]))found.add(q);found.sort((x,y)->Boolean.compare(has(k,y[1]),has(k,x[1])));
   List<Object[]> marks=new ArrayList<>();for(Object[] g:SIGNS)for(int i=1;i<g.length;i+=3)if(has(k,(String)g[i+1],(String)g[i+2]))marks.add(new Object[]{g[i],g[i+1],g[i+2]});
   int n=found.size();if(n>0){if(open.isEmpty())open=found.get(0)[0];LinearLayout l=card(n==1?"جواب واحد":n==2?"جوابان":n<11?n+" أجوبة":n+" جوابًا");for(String[] q:found)ask(l,q);}
   if(!marks.isEmpty()){LinearLayout l=card("رموز");for(Object[] m:marks){rule(l);sign(l,(Integer)m[0],(String)m[1],(String)m[2]);}}
   if(n==0&&marks.isEmpty()){TextView t=label("لا جواب هنا عن «"+word+"».",16,ink);t.setGravity(Gravity.CENTER);t.setPadding(dp(8),dp(14),dp(8),dp(14));card("").addView(t,-1,-2);}
  }
  add(body,button(FLAG,"لم أجد جوابي",false,()->mail("سحاب: سؤال",word.isEmpty()?"":"بحثت عن: "+word+"\n")),0);
 }
 /** A sign, its name and what it does. */
 LinearLayout sign(LinearLayout l,int icon,String name,String what){
  LinearLayout r=box(true);r.setMinimumHeight(dp(58));r.setPadding(dp(4),dp(5),0,dp(5));ImageView v=new ImageView(this);v.setImageDrawable(symbol(icon,23,ink));v.setScaleType(ImageView.ScaleType.CENTER);r.addView(v,dp(30),dp(30));
  LinearLayout w=box(false);TextView a=label(name,16,ink),b=label(what,14,secondary());a.setText(light(name));b.setText(light(what));a.setTypeface(bold);for(TextView t:new TextView[]{a,b}){t.setPadding(dp(4),dp(1),dp(10),dp(1));w.addView(t,-1,-2);}r.addView(w,new LinearLayout.LayoutParams(0,-2,1));l.addView(r,-1,-2);return r;
 }
 /** One line that opens under a touch; another touch closes it. */
 LinearLayout fold(LinearLayout l,String key,CharSequence name){
  rule(l);boolean on=open.equals(key);LinearLayout f=box(false);f.setTag(key);TextView t=label("",16,on?orange:ink);t.setText(name);t.setTypeface(bold);t.setMinHeight(dp(52));t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(4),dp(6),dp(4),dp(6));t.setBackground(touch());
  RotateDrawable turned=new RotateDrawable();turned.setDrawable(symbol(BACK,16,secondary()));turned.setFromDegrees(0);turned.setToDegrees(on?-90:90);turned.setLevel(10000);turned.setBounds(0,0,dp(16),dp(16));t.setCompoundDrawables(turned,null,null,null);t.setCompoundDrawablePadding(dp(8));
  t.setContentDescription(name+(on?"، مفتوح":""));t.setOnClickListener(v->{open=on?"":key;int y=roll.getScrollY();fill();roll.post(()->{roll.scrollTo(0,y);if(!on)seen(key);});});f.addView(t,-1,-2);l.addView(f,-1,-2);return on?f:null;
 }
 void ask(LinearLayout l,String[] q){
  LinearLayout f=fold(l,q[0],light(q[1]));if(f==null)return;TextView t=label("",15,night?0xffd8e5f3:0xff2b415c);t.setText(light(q[2]));t.setLineSpacing(dp(3),1);t.setPadding(dp(4),0,dp(4),dp(10));f.addView(t,-1,-2);
  if(q.length>3){TextView b=button(q[3],false,()->to(q[4]));b.setPadding(dp(16),0,dp(16),0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(3),0,dp(3),dp(10));f.addView(b,p);}
 }
 void signs(LinearLayout l,Object[] g){LinearLayout f=fold(l,(String)g[0],(String)g[0]);if(f!=null)for(int i=1;i<g.length;i+=3)sign(f,(Integer)g[i],(String)g[i+1],(String)g[i+2]);}
 void go(String key){if(key.isEmpty()||key.equals("null")){open="";return;}roll.post(()->seen(key));}
 /** Brings it whole into sight, its question at the top when it is long. */
 void seen(String key){
  View v=body.findViewWithTag(key);if(v==null)return;Rect r=new Rect();v.getDrawingRect(r);roll.offsetDescendantRectToMyCoords(v,r);int y=roll.getScrollY(),h=roll.getHeight()-dp(24);
  int to=r.top<y||r.height()>h?r.top-dp(8):r.bottom>y+h?r.bottom-h:y;if(to!=y){if(fx)roll.smoothScrollTo(0,to);else roll.scrollTo(0,to);}
 }
 void to(String place){
  if(place.startsWith("?")){open=place.substring(1);fill();go(open);return;}
  if(place.equals("follow"))startActivity(new Intent(this,Mine.class));else if(place.equals("space"))startActivity(new Intent(this,Space.class));else if(place.equals("send"))startActivity(Send.of(this,null));
  else{startActivity(new Intent(this,Main.class).setAction(place).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();}
 }
}
