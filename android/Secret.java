package app.sahab.video;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.biometrics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

/** The private folder: files that left the phone's gallery for Sahab's own room, opened by the finger or the lock of the phone.
 It closes by itself as soon as Sahab is left, and no picture of it can be taken. */
public class Secret extends Look{
 // ---- what is in it: pref "secret", each as the archive knew it, and `path`, `type`
 static JSONArray all(Context c){try{return new JSONArray(c.getSharedPreferences("local",0).getString("secret","[]"));}catch(JSONException e){return new JSONArray();}}
 static boolean any(Context c){return all(c).length()>0;}
 private static void keep(Context c,JSONArray a){c.getSharedPreferences("local",0).edit().putString("secret",a.toString()).commit();}
 static File file(JSONObject o){return new File(o.optString("path"));}
 static Uri uri(JSONObject o){return Uri.fromFile(file(o));}
 static JSONObject entry(Context c,Uri u){JSONArray a=all(c);for(int i=0;i<a.length();i++)if(uri(a.optJSONObject(i)).equals(u))return a.optJSONObject(i);return null;}
 private static void drop(Context c,JSONObject o){JSONArray a=all(c),b=new JSONArray();for(int i=0;i<a.length();i++)if(!a.optJSONObject(i).optString("path").equals(o.optString("path")))b.put(a.optJSONObject(i));keep(c,b);}
 static boolean takes(String type){return type!=null&&type.matches("(video|audio|image)/.*");}
 interface Step{void at(int percent);}
 private static void copy(InputStream in,OutputStream out,long size,Step s)throws IOException{
  byte[] b=new byte[1<<18];int n,was=-1;long done=0;while((n=in.read(b))>0){out.write(b,0,n);done+=n;int p=(int)(done*100/Math.max(1,size));if(p!=was){was=p;s.at(Math.min(100,p));}}
  if(size>0&&done!=size)throw new IOException("size");
 }
 /** Copies a file of the archive in, and writes it down; the one in the gallery is taken away only after that, by who called. */
 static JSONObject in(Context c,JSONObject o,Uri from,String type,Step s)throws Exception{
  File dir=new File(c.getFilesDir(),"secret");dir.mkdirs();String ext=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
  File f=new File(dir,UUID.randomUUID()+"."+(ext==null?"bin":ext)),part=new File(f.getPath()+".part");
  try{
   long size;try(ParcelFileDescriptor d=c.getContentResolver().openFileDescriptor(from,"r")){size=d.getStatSize();}
   try(InputStream i=c.getContentResolver().openInputStream(from);FileOutputStream w=new FileOutputStream(part)){copy(i,w,size,s);w.getFD().sync();}
   if(part.length()==0||!part.renameTo(f))throw new IOException();
   JSONObject x=new JSONObject(o.toString()).put("path",f.getPath()).put("type",type).put("was",from.toString()).put("size",f.length());
   if(o.optString("url").isEmpty())Words.part(c,from.toString(),o.optInt("item"),Uri.fromFile(f).toString(),0,0);
   synchronized(Secret.class){keep(c,all(c).put(x));}return x;
  }finally{part.delete();}
 }
 /** Forgets one and its file. */
 static void wipe(Context c,JSONObject o){synchronized(Secret.class){drop(c,o);}file(o).delete();}
 /** Back into the gallery and the archive. */
 static void out(Context c,JSONObject o,Step s)throws Exception{
  File f=file(o);String type=o.optString("type"),name=o.optString("name");int kind=type.startsWith("video")?0:type.startsWith("audio")?1:2;ContentResolver cr=c.getContentResolver();ContentValues v=new ContentValues();
  v.put("_display_name",Work.file(name)+f.getName().substring(f.getName().lastIndexOf('.')));v.put("mime_type",type);v.put("relative_path",new String[]{"Movies","Music","Pictures"}[kind]+"/Sahab");v.put("is_pending",1);
  Uri u=cr.insert(new Uri[]{MediaStore.Video.Media.EXTERNAL_CONTENT_URI,MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,MediaStore.Images.Media.EXTERNAL_CONTENT_URI}[kind],v);if(u==null)throw new IOException();
  try{try(InputStream i=new FileInputStream(f);OutputStream w=cr.openOutputStream(u)){copy(i,w,f.length(),s);}v.clear();v.put("is_pending",0);cr.update(u,v,null,null);}
  catch(Throwable e){try{cr.delete(u,null,null);}catch(Exception ignored){}throw e;}
  JSONObject x=new JSONObject(o.toString());for(String k:new String[]{"path","type","was"})x.remove(k);x.put("uri",u.toString());
  if(o.optString("url").isEmpty())Words.part(c,uri(o).toString(),o.optInt("item"),u.toString(),0,0);
  Work.record(c,x);wipe(c,o);
 }
 // ---- the lock
 /** Opened by its owner, until Sahab is left. */
 static boolean open;
 private boolean asking,own;private CancellationSignal end;
 static boolean locks(Context c){return c.getSystemService(KeyguardManager.class).isDeviceSecure();}
 public void startActivityForResult(Intent i,int code,Bundle b){own=true;super.startActivityForResult(i,code,b);}
 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);render();}
 protected void onStart(){super.onStart();own=false;if(!open&&!asking)unlock();render();}
 protected void onResume(){super.onResume();Work.visible=true;}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 protected void onStop(){super.onStop();if(!own&&!asking&&!isChangingConfigurations()){open=false;if(shown!=null){shown.dismiss();shown=null;}render();}}
 protected void onDestroy(){if(end!=null)end.cancel();if(isFinishing())open=false;super.onDestroy();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 void unlock(){
  if(!locks(this))return;asking=true;end=new CancellationSignal();
  BiometricPrompt.Builder p=new BiometricPrompt.Builder(this).setTitle("المجلد الخاص").setDescription("بصمتك، أو قفل جوالك");
  if(Build.VERSION.SDK_INT>=30)p.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK|BiometricManager.Authenticators.DEVICE_CREDENTIAL);else p.setDeviceCredentialAllowed(true);
  if(Build.VERSION.SDK_INT>=29)p.setConfirmationRequired(false);
  try{p.build().authenticate(end,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
   public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){asking=false;end=null;yes();}
   public void onAuthenticationError(int code,CharSequence why){asking=false;end=null;if(!open&&!isDestroyed())finish();}
  });}catch(RuntimeException e){asking=false;end=null;finish();}
 }
 void yes(){open=true;render();}
 // ---- the page
 LinearLayout page;
 void render(){
  hideSnack();look();FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());foot=16;
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout l=box(false);l.setPadding(dp(14),dp(8),dp(14),0);area.addView(l,-1,-1);l.addView(top("المجلد الخاص"),-1,-2);
  ScrollView roll=slim(new ScrollView(this));roll.setClipToPadding(false);roll.setPadding(0,0,0,dp(20));page=box(false);roll.addView(page);l.addView(roll,new LinearLayout.LayoutParams(-1,0,1));setContentView(stage);
  int white=night?0xffe4eefa:Color.WHITE;
  if(!locks(this)){
   LinearLayout c=box(false);panel(c);c.setPadding(dp(16),dp(18),dp(16),dp(14));c.setGravity(Gravity.CENTER_HORIZONTAL);ImageView i=new ImageView(this);i.setImageDrawable(symbol(LOCK,34,orange));c.addView(i,dp(48),dp(48));
   TextView t=label("ليس في جوالك قفل، فلا شيء يحمي هذا المجلد. ضع بصمة أو رقمًا سريًا، ثم ارجع.",16,ink);t.setGravity(Gravity.CENTER);c.addView(t,-1,-2);add(c,button("إعدادات القفل",true,()->guard(this)),0);add(page,c,0);return;
  }
  if(!open){ImageView i=new ImageView(this);i.setImageDrawable(symbol(LOCK,46,white));i.setScaleType(ImageView.ScaleType.CENTER);i.setContentDescription("المجلد مقفل، المس لفتحه");i.setOnClickListener(v->{if(!asking)unlock();});page.addView(i,-1,dp(260));return;}
  JSONArray a=all(this);long size=0;for(int i=0;i<a.length();i++)size+=a.optJSONObject(i).optLong("size");
  page.addView(label(a.length()==0?"لا شيء هنا":Archive.files(a.length())+"  ·  "+Engine.mb(size),14,white));
  for(int i=a.length()-1;i>=0;i--)add(page,card(a.optJSONObject(i)),0);
  TextView t=label(a.length()==0?"من الأرشيف: ⋯ ثم «إلى المجلد الخاص»":"لا يراها معرض الجوال ولا أي تطبيق آخر. إن حذفت سحاب حُذفت معه، فأخرجها قبل ذلك.",15,white);t.setGravity(Gravity.CENTER);t.setPadding(dp(14),dp(12),dp(14),0);t.setLineSpacing(dp(3),1);page.addView(t,-1,-2);
 }
 static void guard(Look a){try{a.startActivity(new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS));}catch(RuntimeException e){try{a.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}catch(RuntimeException ignored){}}}
 View card(JSONObject o){
  String type=o.optString("type"),name=o.optString("name");LinearLayout c=box(true);panel(c);c.setPadding(dp(2),dp(10),dp(10),dp(10));c.setMinimumHeight(dp(88));
  Thumb t=new Thumb(type.startsWith("video"));t.length(o.optLong("length"));if(type.startsWith("audio")){t.pic.setImageDrawable(symbol(NOTE,30,Color.WHITE));t.pic.setScaleType(ImageView.ScaleType.CENTER);}else picture(t,file(o),type);c.addView(t,dp(104),dp(66));
  LinearLayout w=box(false);TextView n=label(name,16,ink),d=label(when(o.optLong("time"))+"  ·  "+Engine.mb(o.optLong("size")),14,secondary());n.setTypeface(bold);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);
  for(TextView x:new TextView[]{n,d}){x.setPadding(dp(2),dp(2),dp(11),dp(2));w.addView(x,-1,-2);}c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
  c.addView(corner(DOTS,"خيارات "+name,()->menu(o)),dp(48),dp(48));c.setContentDescription((type.startsWith("image")?"عرض ":"تشغيل ")+name);c.setOnClickListener(v->view(o));return c;
 }
 private void picture(Thumb t,File f,String type){
  loader.execute(()->{try{Bitmap b=type.startsWith("video")?android.media.ThumbnailUtils.createVideoThumbnail(f,new Size(dp(120),dp(120)),null):android.media.ThumbnailUtils.createImageThumbnail(f,new Size(dp(120),dp(120)),null);t.post(()->t.pic.setImageBitmap(b));}catch(Exception|OutOfMemoryError ignored){}});
 }
 void menu(JSONObject o){
  boolean pic=o.optString("type").startsWith("image");
  new Sheet(o.optString("name")).line(pic?SHOT:PLAY,pic?"عرض":"تشغيل",ink,()->view(o)).line(BOX,"إخراج من المجلد",ink,()->take(o))
   .line(BIN,"حذف نهائي",red(),()->new Sheet("حذف «"+o.optString("name")+"»؟").view(label("لا يمكن إرجاعه.",15,secondary())).buttons("احذف",()->{if(Play.now!=null&&Play.now.uri.equals(uri(o)))Play.close();wipe(this,o);render();},"إلغاء").show()).show();
 }
 void take(JSONObject o){
  if(Archive.room()>=0&&Archive.room()<o.optLong("size")+(50L<<20)){snack("لا تكفي مساحة جوالك لإخراجه.",null,null,null);return;}
  if(Play.now!=null&&Play.now.uri.equals(uri(o)))Play.close();
  busy(this,"يعود إلى الأرشيف…",s->out(this,o,s),e->{render();snack(e==null?"عاد إلى الأرشيف ومعرض الجوال.":"تعذّر إخراجه، وبقي في المجلد.",null,null,null);});
 }
 interface Job{void run(Step s)throws Exception;}
 /** Something that must not be left in the middle: its progress lies over the page until it is done. */
 static void busy(Look a,String say,Job j,java.util.function.Consumer<Throwable> then){
  Look.Sheet s=a.new Sheet(say);ProgressBar b=a.bar();FrameLayout f=new FrameLayout(a);f.setPadding(a.dp(6),a.dp(14),a.dp(6),a.dp(16));f.addView(b,-1,a.dp(8));s.view(f);s.setCancelable(false);s.show();
  new Thread(()->{Throwable bad=null;try{j.run(p->a.runOnUiThread(()->b.setProgress(p)));}catch(Throwable e){bad=e;}Throwable e=bad;a.runOnUiThread(()->{if(a.isDestroyed())return;try{s.dismiss();}catch(RuntimeException ignored){}then.accept(e);});}).start();
 }
 void view(JSONObject o){
  String type=o.optString("type");
  if(!type.startsWith("image")){startActivity(new Intent(this,Watch.class).setData(uri(o)).putExtra("name",o.optString("name")).putExtra("type",type).putExtra("url",o.optString("url")).putExtra("item",o.optInt("item")).putExtra("length",o.optLong("length")).putExtra("secret",true));return;}
  Dialog d=new Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);ImageView v=new ImageView(this);v.setContentDescription(o.optString("name")+"، المس للإغلاق");v.setOnClickListener(x->d.dismiss());d.setContentView(v);
  try{v.setImageBitmap(ImageDecoder.decodeBitmap(ImageDecoder.createSource(file(o)),(x,i,s)->{x.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int m=Math.max(i.getSize().getWidth(),i.getSize().getHeight());if(m>2600)x.setTargetSampleSize((m+2599)/2600);}));shown=d;d.show();}catch(IOException|OutOfMemoryError e){snack("تعذّر فتح الصورة.",null,null,null);}
 }
 private Dialog shown;
}
