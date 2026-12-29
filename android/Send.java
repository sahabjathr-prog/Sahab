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
 LinearLayout page;String drawn="";TextView way;boolean picking,asked,apps,brief;/** From elsewhere in the phone. */final List<Near.Thing> out=new ArrayList<>();List<Near.Thing> own;List<Near.Thing> all;final Set<String> on=new LinkedHashSet<>();
 final Runnable ear=this::draw;
 public void onCreate(Bundle b){super.onCreate(b);look();foot=16;first(b==null);Near.ears.add(ear);render();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i.getAction()==null)return;setIntent(i);first(true);drawn="";draw();}
 boolean sending(){String a=getIntent().getAction();return a==null?Near.sends:!a.equals("get");}
 void first(boolean fresh){
  if(getIntent().getAction()==null||Near.busy())return;
  if(sending()){picking=fresh||Near.state!=Near.FIND;String f=getIntent().getStringExtra("first");if(fresh){on.clear();out.clear();apps=brief=false;Apps.wipe(this);letGo();if(f!=null)on.add(f);String[] more=getIntent().getStringArrayExtra("all");if(more!=null)on.addAll(Arrays.asList(more));shared();}load();}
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
 protected void onDestroy(){Near.ears.remove(ear);if(isFinishing()&&!Near.busy()){Near.end();Apps.wipe(this);}super.onDestroy();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){
  if(picking&&apps){apps=false;drawn="";draw();return;}
  // what another app lent stays ours only while this page lives
  if(brief&&sending()&&Near.busy()){moveTaskToBack(true);return;}
  if(sending()&&!picking&&!Near.busy()&&Near.state!=Near.DONE){Near.end();picking=true;drawn="";draw();}else super.onBackPressed();}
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
   runOnUiThread(()->{if(isDestroyed())return;all=l;Set<String> have=new HashSet<>();for(Near.Thing t:l)have.add(t.uri.toString());for(Near.Thing t:out)have.add(key(t));on.retainAll(have);drawn="";draw();});
  }).start();
 }
 List<Near.Thing> chosen(){List<Near.Thing> l=new ArrayList<>();for(Near.Thing t:out)if(on.contains(key(t)))l.add(t);if(all!=null)for(Near.Thing t:all)if(on.contains(key(t)))l.add(t);return l;}
 static String key(Near.Thing t){return t.pack.isEmpty()?t.uri.toString():"app:"+t.pack;}
 static String files(int n){return n==1?"ملف واحد":n==2?"ملفان":n<=10?n+" ملفات":n+" ملفًا";}

 void render(){
  look();FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  page=box(false);page.setPadding(dp(14),dp(8),dp(14),dp(12));area.addView(page,-1,-1);setContentView(stage);drawn="";draw();
 }
 /** Builds the page when it changes; while files move only the numbers change. */
 void draw(){
  if(page==null)return;
  String k=picking?"pick"+on+(all==null)+out.size()+apps+(own==null):Near.state+Near.why+Near.code+Near.peers.keySet()+Near.own+Near.wifi(this)+Near.tooth(this)+Near.place(this);if(!picking)for(Near.Peer p:Near.peers.values())k+=p.name;
  if(k.equals(drawn)){numbers();return;}
  drawn=k;foot=picking?84:16;page.removeAllViews();whole=null;rows.clear();
  if(picking&&apps)apps();else if(picking)pick();
  else switch(Near.state){
   case Near.FIND:find();break;case Near.WAIT:waiting();break;case Near.LINK:link();break;case Near.ASKED:ask();break;case Near.RUN:run();break;case Near.DONE:done();break;case Near.FAIL:fail();break;
   default:page.addView(top(sending()?"إلى من؟":"استلام"),-1,-2);
  }
  numbers();
 }
 LinearLayout scroll(){ScrollView v=slim(new ScrollView(this));v.setClipToPadding(false);LinearLayout l=box(false);v.addView(l,-1,-2);page.addView(v,new LinearLayout.LayoutParams(-1,0,1));return l;}
 TextView quiet(String s){TextView t=label(s,15,secondary());t.setLineSpacing(0,1.25f);t.setGravity(Gravity.CENTER);return t;}
 TextView big(String s,int size){TextView t=label(s,size,ink);t.setLineSpacing(0,1.2f);t.setTypeface(bold);t.setGravity(Gravity.CENTER);return t;}
 View sign(Near.Thing t,int w,int h){if(!t.pack.isEmpty())return icon(t,w,h);return thumb(t.uri,t.type,t.length,w,h);}
 View thumb(Uri u,String type,long length,int w,int h){
  boolean v=type.startsWith("video"),a=type.startsWith("audio"),i=type.startsWith("image");Thumb x=new Thumb(false);if(w>80)x.length(length);
  if(u==null||!v&&!i){x.pic.setImageDrawable(symbol(a?NOTE:v?PLAY:i?SHOT:type.equals("text/plain")||type.equals("application/x-subrip")?TEXT:PAGE,24,Color.WHITE));x.pic.setScaleType(ImageView.ScaleType.CENTER);}else x.load(u);
  x.setLayoutParams(new LinearLayout.LayoutParams(dp(w),dp(h)));return x;
 }
 /** The app's own picture. */
 View icon(Near.Thing t,int w,int h){
  FrameLayout f=new FrameLayout(this);ImageView i=new ImageView(this);f.addView(i,new FrameLayout.LayoutParams(dp(h-8),dp(h-8),Gravity.CENTER));f.setLayoutParams(new LinearLayout.LayoutParams(dp(w),dp(h)));
  loader.execute(()->{if(isDestroyed())return;try{Drawable d=getPackageManager().getApplicationIcon(t.pack);f.post(()->i.setImageDrawable(d));}catch(Exception e){}});return f;
 }
 void row(LinearLayout l,Near.Thing t,Runnable say){
  LinearLayout c=box(true);panel(c);c.setPadding(dp(8),dp(9),dp(12),dp(9));c.setMinimumHeight(dp(76));ImageView tick=new ImageView(this);tick.setScaleType(ImageView.ScaleType.CENTER);c.addView(tick,dp(30),dp(48));
  View s=sign(t,t.pack.isEmpty()?92:58,58);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(t.pack.isEmpty()?92:58),dp(58));sp.setMargins(dp(8),0,dp(8),0);c.addView(s,sp);
  String name=t.name.replaceFirst("\\.apks$","");LinearLayout w=box(false);TextView n=label(name,16,ink);n.setTypeface(bold);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);w.addView(n,-1,-2);w.addView(label(Engine.mb(t.size),14,secondary()),-1,-2);c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
  String key=key(t);Runnable paint=()->{boolean x=on.contains(key);tick.setImageDrawable(tick(x));c.setSelected(x);c.setContentDescription(name+(x?"، مختار":"، غير مختار"));};paint.run();
  c.setOnClickListener(v->{if(!on.remove(key))on.add(key);paint.run();say.run();});add(l,c,0);
 }
 void pick(){
  page.addView(top("ماذا ترسل؟"),-1,-2);LinearLayout l=scroll();
  LinearLayout more=box(true);int[] icon={SHOT,GRID,PAGE};String[] name={"صور وفيديو","تطبيقات","ملفات"};
  for(int i=0;i<3;i++){int k=i;TextView t=label(name[i],16,ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setBackground(metal(false));t.setElevation(dp(3));t.setCompoundDrawables(null,symbol(icon[i],28,orange),null,null);t.setCompoundDrawablePadding(dp(6));t.setPadding(dp(4),dp(16),dp(4),dp(10));t.setMinHeight(dp(92));t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,2);t.setContentDescription("إضافة "+name[i]);
   t.setOnClickListener(v->{if(k==1){apps=true;drawn="";own();draw();}else choose(k==0);});add(more,t,1);}
  l.addView(more,-1,-2);
  TextView go=button("",true,()->{if(on.isEmpty())return;picking=false;drawn="";if(rights())Near.seek(this);draw();});
  Runnable say=()->{List<Near.Thing> c=chosen();long n=0;for(Near.Thing t:c)n+=t.size;String s=c.isEmpty()?"اختر ما ترسله":"أرسل "+(c.size()==1?"ملفًا واحدًا":c.size()==2?"ملفين":files(c.size()))+"  ·  "+Engine.mb(n);go.setText(s);go.setContentDescription(s);go.setAlpha(c.isEmpty()?.5f:1);drawn="pick"+on+(all==null)+out.size()+apps+(own==null);};
  int shown=0;for(Near.Thing t:out)if(shown++<60)row(l,t,say);if(out.size()>60)l.addView(quiet("و"+files(out.size()-60)+" أخرى"),-1,-2);
  if(all!=null&&!all.isEmpty()){
   TextView h=label("من أرشيف سحاب",15,secondary());h.setTypeface(bold);h.setPadding(dp(6),dp(10),dp(6),dp(2));l.addView(h,-1,-2);
   // the one it began from stands first
   List<Near.Thing> order=new ArrayList<>(all);String f=getIntent().getStringExtra("first");order.sort((x,y)->Boolean.compare(y.uri.toString().equals(f),x.uri.toString().equals(f)));for(Near.Thing t:order)row(l,t,say);
  }
  add(page,go,0);say.run();
 }
 // ---- from elsewhere in the phone; Android's own pages show it, so Sahab needs no right to look into it
 void choose(boolean pictures){
  Intent i=null;if(pictures&&Build.VERSION.SDK_INT>=33)i=new Intent("android.provider.action.PICK_IMAGES").putExtra("android.provider.extra.PICK_IMAGES_MAX",android.provider.MediaStore.getPickImagesMaxLimit());
  Intent files=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);if(pictures)files.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
  for(Intent x:new Intent[]{i,files})if(x!=null)try{startActivityForResult(x,21);return;}catch(RuntimeException e){}
  snack("لا يوجد في الجوال ما يعرض الملفات.",null,null,null);
 }
 protected void onActivityResult(int q,int r,Intent d){super.onActivityResult(q,r,d);if(q==21&&r==RESULT_OK&&d!=null)take(uris(d),true);}
 static List<Uri> uris(Intent d){
  Set<Uri> l=new LinkedHashSet<>();if(d.getData()!=null)l.add(d.getData());ClipData c=d.getClipData();if(c!=null)for(int i=0;i<c.getItemCount();i++)if(c.getItemAt(i).getUri()!=null)l.add(c.getItemAt(i).getUri());return new ArrayList<>(l);
 }
 /** Another app's «share». */
 @SuppressWarnings("deprecation") void shared(){
  if(!String.valueOf(getIntent().getAction()).startsWith("android.intent.action.SEND"))return;brief=true;take(given(getIntent()),false);
 }
 @SuppressWarnings("deprecation") static List<Uri> given(Intent i){
  String a=String.valueOf(i.getAction());Set<Uri> l=new LinkedHashSet<>();
  try{if(a.endsWith("MULTIPLE")){ArrayList<Uri> m=i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);if(m!=null)l.addAll(m);}else{Uri u=i.getParcelableExtra(Intent.EXTRA_STREAM);if(u!=null)l.add(u);}}catch(RuntimeException e){}
  l.addAll(uris(i));l.remove(null);return new ArrayList<>(l);
 }
 /** Gives back what was lent for the last time. */
 void letGo(){for(UriPermission p:new ArrayList<>(getContentResolver().getPersistedUriPermissions()))try{getContentResolver().releasePersistableUriPermission(p.getUri(),1);}catch(RuntimeException e){}}
 void take(List<Uri> l,boolean keep){
  new Thread(()->{
   List<Near.Thing> found=new ArrayList<>();int lost=0;
   for(Uri u:l){Near.Thing t=null;try{if(keep)try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException e){}t=thing(this,u);}catch(Exception e){}if(t==null)lost++;else found.add(t);}
   int n=lost;runOnUiThread(()->{if(isDestroyed())return;Set<String> have=new HashSet<>();for(Near.Thing t:out)have.add(key(t));for(Near.Thing t:found){if(have.add(key(t)))out.add(t);on.add(key(t));}drawn="";draw();if(n>0)snack(n==1?"تعذّر فتح أحد الملفات.":"تعذّر فتح "+files(n)+".",null,null,null);});
  }).start();
 }
 static Near.Thing thing(Context c0,Uri u)throws java.io.IOException{
  // never a file of Sahab's own, whoever asks
  if(!"content".equals(u.getScheme())||String.valueOf(u.getAuthority()).startsWith(c0.getPackageName()))return null;
  Near.Thing t=new Near.Thing();t.uri=u;t.type=c0.getContentResolver().getType(u);
  try(android.database.Cursor c=c0.getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int n=c.getColumnIndex("_display_name"),d=c.getColumnIndex("duration");if(n>=0&&c.getString(n)!=null)t.name=c.getString(n);if(d>=0)t.length=c.getLong(d)/1000;}}catch(RuntimeException e){}
  named(t);
  try(ParcelFileDescriptor f=c0.getContentResolver().openFileDescriptor(u,"r")){if(f==null)return null;t.size=f.getStatSize();}
  if(t.size<=0){ // it comes as a stream: kept here for the way
   java.io.File dir=Apps.shelf(c0);dir.mkdirs();java.io.File f=java.io.File.createTempFile("in","",dir);
   try(java.io.InputStream i=c0.getContentResolver().openInputStream(u);java.io.OutputStream o=new java.io.FileOutputStream(f)){Apps.copy(i,o);}t.size=f.length();t.uri=Uri.fromFile(f);if(t.size==0){f.delete();return null;}
  }
  return t;
 }
 /** The name without its ending when the kind says it already; what Android does not know keeps it. */
 static void named(Near.Thing t){
  android.webkit.MimeTypeMap m=android.webkit.MimeTypeMap.getSingleton();int d=t.name.lastIndexOf('.');String ext=d>0?t.name.substring(d+1).toLowerCase(Locale.ROOT):"";if(!ext.matches("[a-z0-9]{1,8}"))ext="";
  String by=ext.equals("apk")?Apps.APK:ext.isEmpty()?null:m.getMimeTypeFromExtension(ext),plain="application/octet-stream";
  if(t.type==null||t.type.isEmpty()||t.type.equals(plain)||t.type.endsWith("/*"))t.type=by==null?plain:by;
  if(t.name.isEmpty())t.name=t.type.startsWith("image")?"صورة":t.type.startsWith("video")?"فيديو":"ملف";
  if(t.type.equals(plain))return;
  if(t.type.equals(by))t.name=t.name.substring(0,d);
  else if(!ext.isEmpty()&&(m.getExtensionFromMimeType(t.type)==null||by==null))t.type=plain;
 }
 // ---- the apps
 void own(){if(own==null)new Thread(()->{List<Near.Thing> l=Apps.all(this);runOnUiThread(()->{if(isDestroyed())return;own=l;drawn="";draw();});}).start();}
 void apps(){
  page.addView(top("تطبيقات جوالك"),-1,-2);
  if(own==null){ProgressBar b=new ProgressBar(this);b.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));page.addView(b,-1,dp(120));return;}
  EditText find=field("ابحث عن تطبيق");find.setInputType(1);find.setCompoundDrawables(null,null,symbol(FIND,21,secondary()),null);LinearLayout f=box(true);panel(f);f.addView(find,-1,dp(50));add(page,f,0);
  LinearLayout l=scroll();TextView go=button("",true,()->{for(Near.Thing t:own){boolean in=out.contains(t);if(on.contains(key(t))&&!in)out.add(t);if(!on.contains(key(t))&&in)out.remove(t);}apps=false;drawn="";draw();});
  Runnable say=()->{int n=0;long m=0;for(Near.Thing t:own)if(on.contains(key(t))){n++;m+=t.size;}String s=n==0?"عودة":(n==1?"أضف تطبيقًا واحدًا":n==2?"أضف تطبيقين":"أضف "+n+(n<=10?" تطبيقات":" تطبيقًا"))+"  ·  "+Engine.mb(m);go.setText(s);go.setContentDescription(s);drawn="pick"+on+(all==null)+out.size()+apps+(own==null);};
  Runnable fill=()->{l.removeAllViews();String q=find.getText().toString().trim().toLowerCase(Locale.ROOT);int n=0;for(Near.Thing t:own)if(q.isEmpty()||t.name.toLowerCase(Locale.ROOT).contains(q)){row(l,t,say);n++;}if(n==0)l.addView(quiet(own.isEmpty()?"لا توجد تطبيقات أضفتها.":"لا يوجد تطبيق بهذا الاسم."),-1,-2);};
  find.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(android.text.Editable e){fill.run();}});
  fill.run();add(page,go,0);say.run();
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
  page.addView(quiet("في الجوال الآخر: افتح سحاب، ثم «النقل» ثم «استلام»"),-1,-2);needs(page);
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
  boolean parts=false;for(Near.Thing t:l)parts|=t.parts.size()>1;if(!parts){Near.send(p,new ArrayList<>(l));return;}
  Sheet s=new Sheet("يجهّز التطبيقات…");ProgressBar b=new ProgressBar(this);b.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));s.view(b);s.setCancelable(false);s.show();
  new Thread(()->{String no=null;try{for(Near.Thing t:l)Apps.join(this,t);}catch(java.io.IOException e){no=String.valueOf(e).contains("ENOSPC")?"لا تكفي ذاكرة جوالك لتجهيز هذه التطبيقات.":"تعذّر تجهيز أحد التطبيقات.";}
   String w=no;runOnUiThread(()->{if(isDestroyed())return;s.dismiss();if(w!=null)snack(w,null,null,null);else if(!Near.busy())Near.send(p,new ArrayList<>(l));});}).start();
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
  alone(tap(CROSS,"إيقاف",false,()->{Near.end();picking=true;drawn="";draw();}));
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
  add(l,c,0);way=quiet("");add(l,way,0);way.setLineSpacing(dp(4),1);numbers();
  alone(tap(CROSS,"إيقاف",false,()->new Sheet("إيقاف النقل؟").buttons("أوقف",()->{Near.end();finish();},"أكمل").show()));
 }
 /** One round sign in the middle of the foot. */
 void alone(View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(72),dp(54));p.gravity=Gravity.CENTER_HORIZONTAL;p.setMargins(0,dp(6),0,dp(6));page.addView(v,p);}
 void numbers(){
  if(whole==null||Near.state!=Near.RUN)return;long all=Carry.total(Near.items),m=Carry.moved(Near.items);int pm=(int)(m*100/Math.max(1,all));
  whole.setProgress(pm);double mb=Near.speed/1048576.0;speed.setText(mb<10?String.format(Locale.ROOT,"%.1f",mb):Math.round(mb)+"");some.setText(Engine.mb(m)+" من "+Engine.mb(all));
  long s=Near.speed>0?(all-m)/Near.speed:-1;left.setText(s<0?"ينتظر الجوال الآخر…":s<2?"بقيت لحظات":s<60?"بقي "+s+" ث":"بقي "+(s+59)/60+" د");
  if(way!=null){String[] w=Near.way(Near.freq,Near.home,Near.slow);String t=w[0]+"\n"+(w[1].isEmpty()?"إن ابتعد الجوالان يقف، ويكمل من مكانه حين يقتربان":w[1]);if(!t.contentEquals(way.getText()))way.setText(t);}
  for(Object[] r:rows){Carry.Item i=(Carry.Item)r[0];int p=(int)(i.done.get()*100/Math.max(1,i.size));((ProgressBar)r[1]).setProgress(p);((TextView)r[2]).setText(i.done.get()==i.size?"وصل":p+"%");}
  if(mark!=null)mark.now(pm);
 }
 /** What arrived, as it is seen. */
 void done(){
  boolean s=Near.sends;page.addView(top(s?"إرسال":"استلام"),-1,-2);mark=new Mark();mark.setOnClickListener(null);mark.setClickable(false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(210),dp(140));p.gravity=Gravity.CENTER_HORIZONTAL;page.addView(mark,p);
  int n=Near.items.size();LinearLayout l=scroll();add(l,big(n==1?"وصل الملف":n==2?"وصل الملفان":"وصلت الملفات كلها",22),0);
  long sec=Math.max(1,Math.round(Near.took/1000.0));add(l,quiet((s?"إلى ":"من ")+Near.other+"  ·  "+Engine.mb(Carry.total(Near.items))+" في "+(sec<60?sec+" ث":sec/60+":"+String.format(Locale.ROOT,"%02d",sec%60)+" د")),0);
  int i=0;for(Carry.Item it:Near.items){if(i==40){l.addView(quiet("و"+files(Near.items.size()-40)+" أخرى"),-1,-2);break;}
   int k=i++;Near.Thing t=s?(Near.Thing)it:Near.came.get(k);LinearLayout c=box(true);panel(c);c.setPadding(dp(10),dp(8),dp(10),dp(8));c.addView(thumb(t==null?null:t.uri,it.type,it.length,92,58));LinearLayout w=box(false);TextView a=label(it.name,16,ink);a.setTypeface(bold);a.setMaxLines(2);a.setEllipsize(android.text.TextUtils.TruncateAt.END);w.addView(a,-1,-2);w.addView(label(Engine.mb(it.size)+(!s&&Apps.is(it.name,it.type)?"  ·  المس لتثبيته":""),14,secondary()),-1,-2);c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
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
