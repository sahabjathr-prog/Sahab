package app.sahab.video;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

/** The page of `Near`: what goes, to whom, and how it goes. Leaving it while files move does not stop them. */
public class Send extends Look{
 static Intent of(Context c,Uri first){return new Intent(c,Send.class).setAction("send").putExtra("first",first==null?null:first.toString());}
 static Intent get(Context c){return new Intent(c,Send.class).setAction("get");}
 LinearLayout page;String drawn="";boolean picking,asked;List<Near.Thing> all;final Set<String> on=new LinkedHashSet<>();
 final Runnable ear=this::draw;
 public void onCreate(Bundle b){super.onCreate(b);look();foot=16;first(b==null);Near.ears.add(ear);render();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i.getAction()==null)return;setIntent(i);first(true);drawn="";draw();}
 boolean sending(){return "send".equals(getIntent().getAction());}
 void first(boolean fresh){
  if(getIntent().getAction()==null||Near.busy())return;
  if(sending()){picking=fresh||Near.state!=Near.FIND;String f=getIntent().getStringExtra("first");if(fresh){on.clear();if(f!=null)on.add(f);String[] more=getIntent().getStringArrayExtra("all");if(more!=null)on.addAll(Arrays.asList(more));}load();}
  else{picking=false;if(rights())Near.receive(this);}
 }
 /** True when nothing has to be asked first. */
 boolean rights(){
  if(asked)return true;List<String> no=new ArrayList<>();for(String r:Near.rights())if(!Near.may(this,r))no.add(r);if(no.isEmpty())return true;
  asked=true;requestPermissions(no.toArray(new String[0]),3);return false;
 }
 public void onRequestPermissionsResult(int q,String[] p,int[] r){super.onRequestPermissionsResult(q,p,r);if(q==3){go();}}
 void go(){if(sending())Near.seek(this);else Near.receive(this);}
 protected void onResume(){super.onResume();Work.visible=true;
  // back from the phone's switches
  boolean now=Near.wifi(this)&&Near.tooth(this)&&Near.place(this);if(now!=ready){ready=now;if(asked||Near.state==Near.WAIT||Near.state==Near.FIND)if(!Near.busy()&&Near.state!=Near.DONE&&!picking){Near.end();go();}}
  tick.run();draw();}
 boolean ready=true;
 protected void onPause(){super.onPause();Work.visible=false;clock.removeCallbacks(tick);}
 protected void onDestroy(){Near.ears.remove(ear);if(isFinishing()&&!Near.busy())Near.end();super.onDestroy();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){if(sending()&&!picking&&!Near.busy()&&Near.state!=Near.DONE){Near.end();picking=true;drawn="";draw();}else super.onBackPressed();}
 final Runnable tick=new Runnable(){public void run(){if(Near.state==Near.FIND)Near.forget();clock.removeCallbacks(this);clock.postDelayed(this,3000);}};
 void load(){
  new Thread(()->{
   List<Near.Thing> l=new ArrayList<>();
   try{
    JSONArray a=new JSONArray(getSharedPreferences("local",0).getString("archive","[]"));
    for(int i=a.length()-1;i>=0;i--){
     JSONObject o=a.getJSONObject(i);Near.Thing t=new Near.Thing();t.uri=Uri.parse(o.optString("uri"));t.name=o.optString("name");t.url=o.optString("url");t.item=o.optInt("item");t.length=o.optLong("length");
     try{t.type=getContentResolver().getType(t.uri);}catch(Exception e){continue;}if(t.type==null)continue;
     try(ParcelFileDescriptor f=getContentResolver().openFileDescriptor(t.uri,"r")){t.size=f==null?0:f.getStatSize();}catch(Exception e){continue;}
     if(t.size>0)l.add(t);
    }
   }catch(JSONException ignored){}
   runOnUiThread(()->{if(isDestroyed())return;all=l;Set<String> have=new HashSet<>();for(Near.Thing t:l)have.add(t.uri.toString());on.retainAll(have);drawn="";draw();});
  }).start();
 }
 List<Near.Thing> chosen(){List<Near.Thing> l=new ArrayList<>();if(all!=null)for(Near.Thing t:all)if(on.contains(t.uri.toString()))l.add(t);return l;}
 static String files(int n){return n==1?"ملف واحد":n==2?"ملفان":n<=10?n+" ملفات":n+" ملفًا";}

 void render(){
  look();FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  page=box(false);page.setPadding(dp(14),dp(8),dp(14),dp(12));area.addView(page,-1,-1);setContentView(stage);drawn="";draw();
 }
 /** Builds the page when it changes; while files move only the numbers change. */
 void draw(){
  if(page==null)return;
  String k=picking?"pick"+on+(all==null):Near.state+Near.why+Near.code+Near.peers.keySet()+Near.own+Near.wifi(this)+Near.tooth(this)+Near.place(this);if(!picking)for(Near.Peer p:Near.peers.values())k+=p.name;
  if(k.equals(drawn)){numbers();return;}
  drawn=k;page.removeAllViews();whole=null;rows.clear();
  if(picking)pick();
  else switch(Near.state){
   case Near.FIND:find();break;case Near.WAIT:waiting();break;case Near.LINK:link();break;case Near.ASKED:ask();break;case Near.RUN:run();break;case Near.DONE:done();break;case Near.FAIL:fail();break;
   default:page.addView(top(sending()?"إلى من؟":"استلام"),-1,-2);
  }
  numbers();
 }
 LinearLayout scroll(){ScrollView v=new ScrollView(this);v.setClipToPadding(false);LinearLayout l=box(false);v.addView(l,-1,-2);page.addView(v,new LinearLayout.LayoutParams(-1,0,1));return l;}
 TextView quiet(String s){TextView t=label(s,15,secondary());t.setLineSpacing(0,1.25f);t.setGravity(Gravity.CENTER);return t;}
 TextView big(String s,int size){TextView t=label(s,size,ink);t.setLineSpacing(0,1.2f);t.setTypeface(bold);t.setGravity(Gravity.CENTER);return t;}
 View sign(Near.Thing t,int w,int h){return thumb(t.uri,t.type,t.length,w,h);}
 View thumb(Uri u,String type,long length,int w,int h){
  boolean v=type.startsWith("video"),a=type.startsWith("audio"),i=type.startsWith("image");Thumb x=new Thumb(false);if(w>80)x.length(length);
  if(u==null||!v&&!i){x.pic.setImageDrawable(symbol(a?NOTE:v?PLAY:i?SHOT:type.equals("text/plain")||type.equals("application/x-subrip")?TEXT:PAGE,24,Color.WHITE));x.pic.setScaleType(ImageView.ScaleType.CENTER);}else x.load(u);
  x.setLayoutParams(new LinearLayout.LayoutParams(dp(w),dp(h)));return x;
 }
 void pick(){
  page.addView(top("ماذا ترسل؟"),-1,-2);LinearLayout l=scroll();if(all==null)return;
  if(all.isEmpty()){TextView t=quiet("لا يوجد شيء في الأرشيف بعد.");t.setMinHeight(dp(92));t.setBackground(metal(false));add(l,t,0);return;}
  TextView go=button("",true,()->{if(on.isEmpty())return;picking=false;drawn="";if(rights())Near.seek(this);draw();});
  Runnable say=()->{List<Near.Thing> c=chosen();long n=0;for(Near.Thing t:c)n+=t.size;String s=c.isEmpty()?"اختر ما ترسله":"أرسل "+(c.size()==1?"ملفًا واحدًا":c.size()==2?"ملفين":files(c.size()))+"  ·  "+Engine.mb(n);go.setText(s);go.setContentDescription(s);go.setAlpha(c.isEmpty()?.5f:1);drawn="pick"+on+false;};
  // the one it began from stands first
  List<Near.Thing> order=new ArrayList<>(all);String f=getIntent().getStringExtra("first");order.sort((x,y)->Boolean.compare(y.uri.toString().equals(f),x.uri.toString().equals(f)));
  for(Near.Thing t:order){
   LinearLayout c=box(true);panel(c);c.setPadding(dp(8),dp(9),dp(12),dp(9));c.setMinimumHeight(dp(76));ImageView tick=new ImageView(this);tick.setScaleType(ImageView.ScaleType.CENTER);c.addView(tick,dp(30),dp(48));
   View s=sign(t,92,58);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(92),dp(58));sp.setMargins(dp(8),0,dp(8),0);c.addView(s,sp);
   LinearLayout w=box(false);TextView n=label(t.name,16,ink);n.setTypeface(bold);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);w.addView(n,-1,-2);w.addView(label(Engine.mb(t.size),14,secondary()),-1,-2);c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   String key=t.uri.toString();Runnable paint=()->{boolean x=on.contains(key);tick.setImageDrawable(tick(x));c.setSelected(x);c.setContentDescription(t.name+(x?"، مختار":"، غير مختار"));};paint.run();
   c.setOnClickListener(v->{if(!on.remove(key))on.add(key);paint.run();say.run();});add(l,c,0);
  }
  add(page,go,0);say.run();
 }
 /** What the phone still has to switch on. */
 void needs(LinearLayout l){
  if(!Near.wifi(this)){add(l,button(NEAR,"شغّل الواي فاي",true,()->open(new Intent(Build.VERSION.SDK_INT>=29?android.provider.Settings.Panel.ACTION_WIFI:android.provider.Settings.ACTION_WIFI_SETTINGS))),0);return;}
  if(!Near.direct(this)){add(l,quiet("اسمح لسحاب بالأجهزة القريبة ليصل الجوالان مباشرة. دون ذلك يعمل النقل على شبكة البيت فقط."),0);add(l,button(OK,"اسمح",true,()->{List<String> no=new ArrayList<>();for(String r:Near.rights())if(!Near.may(this,r))no.add(r);boolean again=false;for(String r:no)again|=shouldShowRequestPermissionRationale(r);if(again)requestPermissions(no.toArray(new String[0]),3);else{ready=false;open(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",getPackageName(),null)));}}),0);return;}
  if(!Near.place(this)){add(l,button("شغّل «الموقع» ليجد الجوالان بعضهما",true,()->open(new Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))),0);return;}
  if(!Near.tooth(this))add(l,button("شغّل البلوتوث ليظهر الجوال وحده",false,()->open(new Intent("android.bluetooth.adapter.action.REQUEST_ENABLE"))),0);
 }
 void open(Intent i){ready=false;try{startActivity(i);}catch(RuntimeException e){try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}catch(RuntimeException x){}}}
 void find(){
  page.addView(top("إلى من؟"),-1,-2);Air a=new Air();page.addView(a,new LinearLayout.LayoutParams(-1,0,1));
  page.addView(quiet("في الجوال الآخر: الأرشيف ثم «استلام»"),-1,-2);needs(page);
  add(page,button(PHONE,"أو اكتب رقمه",false,this::type),0);
 }
 void type(){
  EditText e=field("الرقم في الجوال الآخر");e.setInputType(2);e.setCompoundDrawables(null,null,null,null);e.setGravity(Gravity.CENTER);e.setTextSize(24);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(7)});e.setMinHeight(dp(58));
  Sheet s=new Sheet("رقم الجوال الآخر").view(e);
  s.buttons("أرسل",()->{String c=e.getText().toString().replaceAll("\\D","");StringBuilder b=new StringBuilder();for(char x:c.toCharArray())b.append(Character.digit(x,10));
   if(b.length()!=6){snack("الرقم ستة أرقام.",null,null,null);return;}Near.Peer p=Near.peers.get(b.toString());if(p==null){p=new Near.Peer();p.code=b.toString();}send(p);},"إلغاء");s.show();e.requestFocus();s.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
 }
 void send(Near.Peer p){
  List<Near.Thing> l=chosen();if(l.isEmpty()){picking=true;drawn="";draw();return;}
  for(Near.Thing t:l){java.io.File f=Words.file(this,t.url.isEmpty()?t.uri.toString():t.url,t.item);t.words="";if((t.type.startsWith("video")||t.type.startsWith("audio"))&&f.length()>0&&f.length()<3000000)try{t.words=new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8");}catch(java.io.IOException e){}}
  Near.send(p,new ArrayList<>(l));
 }
 /** The cloud with the phones around it. */
 class Air extends FrameLayout{
  final Paint line=new Paint(1);final long born=SystemClock.uptimeMillis();
  Air(){
   super(Send.this);setWillNotDraw(false);line.setStyle(Paint.Style.STROKE);line.setStrokeWidth(dp(1)*1.4f);
   mark=new Mark();mark.setOnClickListener(null);mark.setClickable(false);addView(mark,new LayoutParams(dp(170),dp(116),Gravity.CENTER));
   int[][] at={{80,16},{12,22},{74,82},{16,80},{47,4},{47,95}};int i=0;
   for(Near.Peer p:Near.peers.values()){
    if(i==at.length)break;int[] w=at[i++];LinearLayout l=box(false);l.setGravity(Gravity.CENTER_HORIZONTAL);ImageView v=new ImageView(Send.this);v.setImageDrawable(symbol(PHONE,28,Color.WHITE));v.setScaleType(ImageView.ScaleType.CENTER);v.setBackground(metal(true));v.setElevation(dp(5));l.addView(v,dp(66),dp(66));
    String n=p.name.isEmpty()?"جوال قريب":p.name;TextView t=big(n,15);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);l.addView(t,-2,-2);l.setContentDescription("أرسل إلى "+n);l.setOnClickListener(x->send(p));
    LayoutParams q=new LayoutParams(dp(118),-2,Gravity.TOP|Gravity.LEFT);addView(l,q);l.setTag(w);if(fx){l.setAlpha(0);l.setScaleX(.7f);l.setScaleY(.7f);l.animate().alpha(1).scaleX(1).scaleY(1).setDuration(260).start();}
   }
  }
  protected void onLayout(boolean c,int l,int t,int r,int b){super.onLayout(c,l,t,r,b);for(int i=1;i<getChildCount();i++){View v=getChildAt(i);int[] w=(int[])v.getTag();v.setTranslationX((r-l-v.getWidth())*w[0]/100f);v.setTranslationY((b-t-v.getHeight())*w[1]/100f);}}
  protected void onDraw(Canvas c){
   float far=Math.max(getWidth(),getHeight())*.62f,t=fx?(SystemClock.uptimeMillis()-born)%3600/3600f:.2f;
   for(int k=0;k<3;k++){float x=(t+k/3f)%1;line.setColor((int)(150*(1-x))<<24|(night?0xcfe2ff:0xffffff));c.drawCircle(getWidth()/2f,getHeight()/2f,dp(70)+far*x,line);}
   if(fx)postInvalidateDelayed(33);
  }
 }
 void waiting(){
  page.addView(top("استلام"),-1,-2);LinearLayout l=scroll();
  LinearLayout c=box(false);panel(c);c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(dp(14),dp(18),dp(14),dp(20));
  mark=new Mark();mark.setOnClickListener(null);mark.setClickable(false);c.addView(mark,dp(180),dp(122));
  c.addView(big(Near.name(this),21),-1,-2);c.addView(quiet("هكذا يراك الجوال الآخر"),-1,-2);
  TextView n=big(Near.code.isEmpty()?"":Near.code.substring(0,3)+" "+Near.code.substring(3),40);n.setTextDirection(View.TEXT_DIRECTION_LTR);n.setMaxLines(1);n.setAutoSizeTextTypeUniformWithConfiguration(24,44,1,2);n.setPadding(0,dp(14),0,0);n.setContentDescription("رقمك "+Near.code.replace(""," "));c.addView(n,-1,dp(74));c.addView(quiet("أو يكتب هذا الرقم"),-1,-2);add(l,c,0);
  add(l,quiet("بانتظار الجوال الآخر…\nيصل كل شيء إلى أرشيفك مباشرة"),0);needs(page);
 }
 void link(){
  page.addView(top("يرسل إلى "+Near.other),-1,-2);clouds();LinearLayout l=scroll();
  add(l,big("يصل إلى الجوال الآخر…",19),0);add(l,quiet("قد يطلب منه الموافقة"),0);ProgressBar b=new ProgressBar(this);b.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));l.addView(b,-1,dp(40));
  add(page,button(CROSS,"إيقاف",false,()->{Near.end();picking=true;drawn="";draw();}),0);
 }
 void ask(){
  page.addView(top("استلام"),-1,-2);LinearLayout l=scroll();LinearLayout c=box(false);panel(c);c.setPadding(dp(14),dp(16),dp(14),dp(14));
  c.addView(big(Near.other+" يريد أن يرسل لك",19),-1,-2);c.addView(quiet(files(Near.items.size())+"  ·  "+Engine.mb(Carry.total(Near.items))),-1,-2);
  int n=0;for(Carry.Item i:Near.items){if(n++==5){c.addView(quiet("و"+files(Near.items.size()-5)+" أخرى"),-1,-2);break;}
   LinearLayout r=box(true);r.setPadding(0,dp(5),0,dp(5));r.addView(thumb(null,i.type,0,58,38));TextView t=label(i.name,15,ink);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));c.addView(r,-1,-2);}
  LinearLayout b=box(true);add(b,button(OK,"استلم",true,()->Near.answer(true)),1);add(b,button("لا",false,()->Near.answer(false)),1);c.addView(b,-1,-2);add(l,c,0);
 }
 // ---- while it moves
 ProgressBar whole;TextView speed,left,some;final List<Object[]> rows=new ArrayList<>();
 void clouds(){
  FrameLayout f=new FrameLayout(this);boolean s=Near.sends;View way=new View(this){final Paint p=new Paint(1);
   protected void onDraw(Canvas c){
    p.setStyle(Paint.Style.FILL);float w=getWidth(),h=getHeight(),a=w*.69f,z=w*.31f;boolean run=fx&&(Near.state==Near.RUN);float t=run?(SystemClock.uptimeMillis()%900)/900f:0;int[] col={0xffff720d,0xff57a6ff,0xffffb27a};
    for(int k=0;k<3;k++)for(int i=0;i<9;i++){float x=(i+t)/9f;float px=s?a+(z-a)*x:a+(z-a)*(1-x),u=(px-z)/(a-z),py=h*(.5f+.10f*(k-1))-4*u*(1-u)*h*(.34f-.13f*k);p.setColor(col[k]);p.setAlpha((int)(255*Math.min(1,Math.min(x,1-x)*6)));c.drawCircle(px,py,dp(1)*2.6f,p);}
    if(run)postInvalidateOnAnimation();
   }};f.addView(way,-1,-1);
  for(int k=0;k<2;k++){LinearLayout l=box(false);l.setGravity(Gravity.CENTER_HORIZONTAL);Mark m=new Mark();m.setOnClickListener(null);m.setClickable(false);if(k==0)mark=m;l.addView(m,dp(122),dp(82));TextView t=big(k==0?"أنت":Near.other,15);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);l.addView(t,-1,-2);f.addView(l,new FrameLayout.LayoutParams(dp(126),-2,Gravity.CENTER_VERTICAL|(k==0?Gravity.RIGHT:Gravity.LEFT)));}
  page.addView(f,-1,dp(170));
 }
 void run(){
  page.addView(top((Near.sends?"يرسل إلى ":"يستلم من ")+Near.other),-1,-2);clouds();LinearLayout l=scroll();
  LinearLayout s=box(true);s.setGravity(Gravity.CENTER);speed=big("",50);s.addView(speed,-2,-2);s.addView(label("ميغابايت\nفي الثانية",14,ink),-2,-2);l.addView(s,-1,-2);
  LinearLayout c=box(false);panel(c);c.setPadding(dp(12),dp(14),dp(12),dp(10));whole=bar();c.addView(whole,-1,dp(9));LinearLayout t=box(true);some=label("",14,secondary());left=label("",14,secondary());left.setGravity(Gravity.LEFT);for(TextView x:new TextView[]{some,left})t.addView(x,new LinearLayout.LayoutParams(0,-2,1));c.addView(t,-1,-2);
  for(Carry.Item i:Near.items){
   if(rows.size()==40)break;LinearLayout r=box(true);r.setPadding(0,dp(6),0,dp(6));r.addView(thumb(i instanceof Near.Thing?((Near.Thing)i).uri:null,i.type,0,72,46));LinearLayout w=box(false);TextView n=label(i.name,15,ink);n.setMaxLines(1);n.setEllipsize(android.text.TextUtils.TruncateAt.END);w.addView(n,-1,-2);ProgressBar b=bar();LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(6));bp.setMargins(dp(4),0,dp(8),0);w.addView(b,bp);r.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   TextView p=label("",13,secondary());p.setGravity(Gravity.CENTER);r.addView(p,dp(54),-2);c.addView(r,-1,-2);rows.add(new Object[]{i,b,p});
  }
  add(l,c,0);add(l,quiet("إن ابتعد الجوالان يقف، ويكمل من مكانه حين يقتربان"),0);
  add(page,button(CROSS,"إيقاف",false,()->new Sheet("إيقاف النقل؟").buttons("أوقف",()->{Near.end();finish();},"أكمل").show()),0);
 }
 void numbers(){
  if(whole==null||Near.state!=Near.RUN)return;long all=Carry.total(Near.items),m=Carry.moved(Near.items);int pm=(int)(m*100/Math.max(1,all));
  whole.setProgress(pm);double mb=Near.speed/1048576.0;speed.setText(mb<10?String.format(Locale.ROOT,"%.1f",mb):Math.round(mb)+"");some.setText(Engine.mb(m)+" من "+Engine.mb(all));
  long s=Near.speed>0?(all-m)/Near.speed:-1;left.setText(s<0?"ينتظر الجوال الآخر…":s<2?"بقيت لحظات":s<60?"بقي "+s+" ث":"بقي "+(s+59)/60+" د");
  for(Object[] r:rows){Carry.Item i=(Carry.Item)r[0];int p=(int)(i.done.get()*100/Math.max(1,i.size));((ProgressBar)r[1]).setProgress(p);((TextView)r[2]).setText(i.done.get()==i.size?"وصل":p+"%");}
  if(mark!=null)mark.now(pm);
 }
 void done(){
  boolean s=Near.sends;page.addView(top(s?"إرسال":"استلام"),-1,-2);mark=new Mark();mark.setOnClickListener(null);mark.setClickable(false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(210),dp(140));p.gravity=Gravity.CENTER_HORIZONTAL;page.addView(mark,p);
  int n=Near.items.size();LinearLayout l=scroll();add(l,big(n==1?"وصل الملف":n==2?"وصل الملفان":"وصلت الملفات كلها",22),0);
  long sec=Math.max(1,Math.round(Near.took/1000.0));add(l,quiet((s?"إلى ":"من ")+Near.other+"  ·  "+Engine.mb(Carry.total(Near.items))+" في "+(sec<60?sec+" ث":sec/60+":"+String.format(Locale.ROOT,"%02d",sec%60)+" د")),0);
  int i=0;for(Carry.Item it:Near.items){
   int k=i++;Near.Thing t=s?(Near.Thing)it:Near.came.get(k);LinearLayout c=box(true);panel(c);c.setPadding(dp(10),dp(8),dp(10),dp(8));c.addView(thumb(t==null?null:t.uri,it.type,it.length,92,58));LinearLayout w=box(false);TextView a=label(it.name,16,ink);a.setTypeface(bold);a.setMaxLines(2);a.setEllipsize(android.text.TextUtils.TruncateAt.END);w.addView(a,-1,-2);w.addView(label(Engine.mb(it.size),14,secondary()),-1,-2);c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   if(!s&&t!=null)c.setOnClickListener(v->{try{startActivity(Main.show(this,t.uri,it.name,it.type,it.url.isEmpty()?"":it.url,it.item,it.length));}catch(RuntimeException e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}});add(l,c,0);
  }
  if(s)add(page,button(OK,"تم",true,this::finish),0);
  else add(page,button(BOX,"افتح الأرشيف",true,()->{startActivity(new Intent(this,Main.class).setAction("page1").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();}),0);
 }
 void fail(){
  page.addView(top(Near.sends?"إرسال":"استلام"),-1,-2);LinearLayout l=scroll();LinearLayout c=box(false);panel(c);c.setPadding(dp(16),dp(22),dp(16),dp(16));c.addView(big(Near.why,17),-1,-2);
  add(c,button(AGAIN,"أعد المحاولة",true,()->{boolean s=Near.sends;Near.end();if(s&&!chosen().isEmpty())Near.seek(this);else if(s){picking=true;drawn="";load();draw();}else Near.receive(this);}),0);add(l,c,0);
 }
}
