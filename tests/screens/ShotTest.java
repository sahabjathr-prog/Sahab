
import android.app.*;import android.content.*;import android.graphics.*;import android.view.*;import android.os.*;import java.io.*;import java.util.*;
import org.junit.*;import org.junit.runner.*;import org.robolectric.*;import org.robolectric.annotation.*;import app.sahab.video.Main;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="ar-ldrtl-w392dp-h870dp-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShotTest{
 static void idle(){Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1500));}
 static void small(View v,StringBuilder b){
  if(v.getVisibility()!=0)return;float d=v.getResources().getDisplayMetrics().density;
  String t=v instanceof android.widget.TextView?((android.widget.TextView)v).getText().toString():String.valueOf(v.getContentDescription());
  if(v.isClickable()&&(v.getHeight()/d<47.5||v.getWidth()/d<47.5))b.append("SMALL "+Math.round(v.getWidth()/d)+"x"+Math.round(v.getHeight()/d)+" "+v.getClass().getSimpleName()+" "+t+"\n");
  if(v.isClickable()&&!(v instanceof android.widget.TextView)&&v.getContentDescription()==null)if(v.isImportantForAccessibility())b.append("UNNAMED "+v.getClass().getSimpleName()+"\n");
  if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getLayout()!=null){android.text.Layout l=((android.widget.TextView)v).getLayout();if(l.getHeight()>v.getHeight()-v.getPaddingTop()-v.getPaddingBottom()+4)b.append("CUT "+t+"\n");}
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)small(((ViewGroup)v).getChildAt(i),b);
 }
 static Object get(Object o,String n)throws Exception{java.lang.reflect.Field f=Class.forName(n.contains(".")?"app.sahab.video."+n.substring(0,n.indexOf(".")):"app.sahab.video.Main").getDeclaredField(n.substring(n.indexOf(".")+1));f.setAccessible(true);return f.get(o);}
 static void set(String n,Object v)throws Exception{java.lang.reflect.Field f=Class.forName("app.sahab.video.Work").getDeclaredField(n);f.setAccessible(true);f.set(null,v);}
 static void call(Object a,String n,Class c,Object v)throws Exception{java.lang.reflect.Method m=c==null?Main.class.getDeclaredMethod(n):Main.class.getDeclaredMethod(n,c);m.setAccessible(true);if(c==null)m.invoke(a);else m.invoke(a,v);}
 static View find(View v,String t){if(v.getVisibility()!=0)return null;if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getText().toString().startsWith(t))return v;if(String.valueOf(v.getContentDescription()).startsWith(t))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View x=find(((ViewGroup)v).getChildAt(i),t);if(x!=null)return x;}return null;}
 static void shot(Activity a,String name,boolean dlg)throws Exception{
  View v=a.getWindow().getDecorView();Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);v.draw(c);
  if(dlg){c.drawColor(0x50000000);View d=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();System.out.println("== dlg "+name+" "+d.getWidth()+"x"+d.getHeight());c.translate(0,v.getHeight()-d.getHeight());d.draw(c);}
  try(OutputStream o=new FileOutputStream(System.getProperty("out")+"/"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);}
  StringBuilder s=new StringBuilder();small(v,s);System.out.println("== "+name+"\n"+s);
 }
 Activity open(int mode,float font){
  Application app=RuntimeEnvironment.getApplication();RuntimeEnvironment.setFontScale(font);
  app.getSharedPreferences("local",0).edit().putInt("mode",mode).putInt("auto",0).commit();
  Activity a=Robolectric.buildActivity(Main.class).setup().get();idle();return a;
 }
 static Object job(String state,String title,int percent,String line,String why)throws Exception{
  Class<?> c=Class.forName("app.sahab.video.Work$Job");java.lang.reflect.Constructor<?> k=c.getDeclaredConstructor();k.setAccessible(true);Object j=k.newInstance();
  String[][] v={{"id",state+title.hashCode()},{"url","https://example.com/"+title.hashCode()},{"q","best"},{"title",title},{"line",line},{"why",why},{"kind","login"}};
  for(String[] x:v){java.lang.reflect.Field f=c.getDeclaredField(x[0]);f.setAccessible(true);f.set(j,x[1]);}
  java.lang.reflect.Field f=c.getDeclaredField("state");f.setAccessible(true);f.set(j,get(null,"Work."+state));
  f=c.getDeclaredField("percent");f.setAccessible(true);f.set(j,percent);f=c.getDeclaredField("size");f.setAccessible(true);f.set(j,50331648L);f=c.getDeclaredField("length");f.setAccessible(true);f.set(j,272L);
  return j;
 }
 static List<Object> jobs()throws Exception{return (List<Object>)get(null,"Work.jobs");}
 void all(String n,int mode,float font)throws Exception{
  jobs().clear();Robolectric.setupContentProvider(Fake.class,"fake");
  long t=System.currentTimeMillis();
  RuntimeEnvironment.getApplication().getSharedPreferences("local",0).edit().putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"وصفة خبز الطابون في البيت\",\"size\":32000000,\"length\":167,\"time\":"+(t-5*86400000L)+"},{\"uri\":\"content://fake/2\",\"name\":\"شرح درس الكسور للصف الرابع\",\"size\":100000000,\"length\":725,\"time\":"+(t-86400000L)+"},{\"uri\":\"content://fake/3\",\"name\":\"رحلة الشتاء إلى وادي رم\",\"url\":\"https://e.com/1\",\"size\":50000000,\"length\":272,\"time\":"+t+"}]").putBoolean("asked",true).commit();
  Activity a=open(mode,font);View root=a.getWindow().getDecorView();
  find(root,"تحميل").performClick();idle();shot(a,n+"_home",false);
  jobs().add(job("RUN","رحلة الشتاء إلى وادي رم",46,"22 من 48 م.ب",""));jobs().add(job("FAIL","مقطع خاص",0,"","الفيديو خاص أو يتطلب تسجيل الدخول."));jobs().add(job("WAIT","شرح درس الكسور للصف الرابع",0,"",""));
  call(a,"sync",null,null);idle();shot(a,n+"_jobs",false);
  jobs().clear();jobs().add(job("DONE","رحلة الشتاء إلى وادي رم",100,"",""));call(a,"sync",null,null);idle();shot(a,n+"_done",false);
  Assert.assertTrue(android.net.Uri.parse("x")!=null);
  jobs().clear();jobs().add(job("RUN","رحلة الشتاء إلى وادي رم",46,"22 من 48 م.ب",""));call(a,"sync",null,null);
  call(a,"select",int.class,1);wait(a,"شرح درس");shot(a,n+"_archive",false);
  find(root,"خيارات رحلة").performClick();idle();shot(a,n+"_menu",true);org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
  // pull the second card to the left
  View card=(View)find(root,"تشغيل شرح").getParent();float y=card.getHeight()/2f,w=card.getWidth();
  touch(card,0,w*.8f,y);for(int i=1;i<=8;i++)touch(card,2,w*(.8f-.06f*i),y);shot(a,n+"_pull",false);touch(card,1,w*.32f,y);
  for(int i=0;i<40&&find(root,"شرح درس")!=null;i++){Thread.sleep(50);Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100));}
  Assert.assertNull(find(root,"شرح درس"));View undo=find(root,"تراجع");Assert.assertNotNull(undo);shot(a,n+"_gone",false);
  undo.performClick();wait(a,"شرح درس");Assert.assertNotNull(find(root,"شرح درس"));Assert.assertEquals(0,Fake.deleted);
  call(a,"select",int.class,2);idle();shot(a,n+"_set",false);
  android.widget.ScrollView sc=(android.widget.ScrollView)get(a,"scroll");sc.scrollTo(0,200);
  ((View)find(root,"حركة السحب").getParent()).performClick();idle();Assert.assertEquals(200,sc.getScrollY());
  find(root,"أسرع").performClick();Assert.assertEquals(2,a.getSharedPreferences("local",0).getInt("speed",9));
  sc.scrollTo(0,99999);idle();shot(a,n+"_set2",false);sc.scrollTo(0,200);
  find(root,mode==1?"مسائي":"صباحي").performClick();idle();idle();
  Assert.assertEquals(200,((android.widget.ScrollView)get(a,"scroll")).getScrollY());
  // the bar half way between two pages
  Object nav=get(a,"nav");java.lang.reflect.Field f=nav.getClass().getDeclaredField("at");f.setAccessible(true);f.set(nav,.5f);((View)nav).invalidate();shot(a,n+"_bar",false);
 }
 static void touch(View v,int act,float x,float y){long t=SystemClock.uptimeMillis();int[] p=new int[2];v.getLocationOnScreen(p);MotionEvent e=MotionEvent.obtain(t,t,act,p[0]+x,p[1]+y,0);View r=v.getRootView();r.dispatchTouchEvent(e);e.recycle();}
 static void wait(Activity a,String s)throws Exception{for(int i=0;i<60&&find(a.getWindow().getDecorView(),s)==null;i++){Thread.sleep(50);idle();}idle();}
 @Test public void day()throws Exception{all("day",1,1f);}
 @Test public void night()throws Exception{all("night",2,1f);}
 @Test public void big()throws Exception{all("big",1,2f);}
 @Test public void theme()throws Exception{ // the phone is in day mode here
  Activity a=open(0,1f);SharedPreferences p=a.getSharedPreferences("local",0);
  find(a.getWindow().getDecorView(),"تفعيل الوضع الداكن").performClick();idle();Assert.assertEquals(2,p.getInt("mode",9));
  find(a.getWindow().getDecorView(),"تفعيل الوضع النهاري").performClick();idle();Assert.assertEquals(0,p.getInt("mode",9));
 }
 @Test public void queue()throws Exception{ // no engine here: the download must end with a reason, a notification, and stay to be tried again
  jobs().clear();Application app=RuntimeEnvironment.getApplication();set("visible",false);set("running",false);
  app.getSharedPreferences("local",0).edit().putBoolean("asked",true).commit();
  Intent in=new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT,"شاهد هذا https://example.com/v/1، رائع");
  Activity sh=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Share"),in).create().get();
  Assert.assertTrue(sh.isFinishing());Assert.assertEquals(1,jobs().size());Assert.assertNotNull(Shadows.shadowOf(app).getNextStartedService());
  System.out.println("== toast "+org.robolectric.shadows.ShadowToast.getTextOfLatestToast());
  Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Share"),in).create();Assert.assertEquals(1,jobs().size());
  Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Work"),new Intent("go")).create().startCommand(0,1);
  for(int i=0;i<150&&(Boolean)get(null,"Work.running");i++){Thread.sleep(100);idle();}
  Object j=jobs().get(0);java.lang.reflect.Field f=j.getClass().getDeclaredField("state");f.setAccessible(true);
  NotificationManager nm=app.getSystemService(NotificationManager.class);
  System.out.println("== queue "+f.get(j)+" saved="+app.getSharedPreferences("local",0).getString("queue","")+" notes="+nm.getActiveNotifications().length);
  Assert.assertEquals("fail",f.get(j));Assert.assertFalse((Boolean)get(null,"Work.running"));Assert.assertTrue(nm.getActiveNotifications().length>0);
 }
 @Test public void update()throws Exception{
  jobs().clear();Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().putBoolean("asked",true).putString("update","{\"versionCode\":99,\"versionName\":\"9.9\",\"notes\":\"تحسينات في السرعة.\",\"url\":\"https://e.com/a.apk\",\"sha256\":\"00\"}").commit();
  Activity a=open(1,1f);View root=a.getWindow().getDecorView();
  shot(a,"up_dot",false);call(a,"select",int.class,2);idle();
  Assert.assertNotNull(find(root,"سحاب 9.9 متاح"));shot(a,"up_found",false);
  find(root,"حدّث الآن").performClick();idle();Assert.assertEquals(1,jobs().size());Assert.assertNotNull(find(root,"إلغاء"));
  Object j=jobs().get(0);java.lang.reflect.Field f=j.getClass().getDeclaredField("state");f.setAccessible(true);f.set(j,get(null,"Work.RUN"));
  f=j.getClass().getDeclaredField("percent");f.setAccessible(true);f.set(j,38);f=j.getClass().getDeclaredField("line");f.setAccessible(true);f.set(j,"22 من 58 م.ب");
  call(a,"sync",null,null);idle();shot(a,"up_run",false);
  Assert.assertNotNull(find(root,"38%"));
  call(a,"select",int.class,0);idle();find(root,"صوت فقط").performClick();idle();Assert.assertNotNull(find(root,"سيُحفظ الصوت"));shot(a,"up_sound",false);call(a,"select",int.class,2);
  jobs().clear();java.io.File x=new java.io.File(app.getFilesDir(),"update/Sahab.apk");x.getParentFile().mkdirs();x.createNewFile();p.edit().putLong("ready",99).commit();
  call(a,"sync",null,null);idle();Assert.assertNotNull(find(root,"ثبّت الآن"));shot(a,"up_ready",false);
 }
 @Test public void resume()throws Exception{ // the second half comes after an interruption, and the file is the same
  byte[] all=new byte[900000];new Random(1).nextBytes(all);int[] served={0};
  java.net.ServerSocket s=new java.net.ServerSocket(0);
  new Thread(()->{try{while(true)try(java.net.Socket x=s.accept()){
   BufferedReader in=new BufferedReader(new InputStreamReader(x.getInputStream()));int from=0;String l;
   while((l=in.readLine())!=null&&!l.isEmpty())if(l.startsWith("Range"))from=Integer.parseInt(l.replaceAll("\\D",""));
   int n=served[0]++;OutputStream o=x.getOutputStream();boolean end=from>=all.length;
   o.write(("HTTP/1.1 "+(end?"416 End":from>0?"206 Part":"200 OK")+"\r\nConnection: close\r\nContent-Length: "+(end?0:all.length-from)+"\r\n\r\n").getBytes());
   if(!end)o.write(all,from,n==0?400000:all.length-from);o.flush();x.shutdownOutput();
  }}catch(IOException e){}}).start();
  java.net.URL u=new java.net.URL("http://127.0.0.1:"+s.getLocalPort()+"/");
  File f=File.createTempFile("upd","apk");f.delete();Object j=job("RUN","x",0,"","");
  java.lang.reflect.Method m=Class.forName("app.sahab.video.Engine").getDeclaredMethod("receive",java.net.HttpURLConnection.class,File.class,j.getClass());m.setAccessible(true);
  try{m.invoke(null,u.openConnection(),f,j);Assert.fail();}catch(java.lang.reflect.InvocationTargetException e){System.out.println("== cut at "+f.length()+" "+e.getCause());}
  Assert.assertTrue(f.length()>0&&f.length()<all.length);
  for(int i=0;i<2;i++){java.net.HttpURLConnection h=(java.net.HttpURLConnection)u.openConnection();h.setRequestProperty("Range","bytes="+f.length()+"-");m.invoke(null,h,f,j);Assert.assertArrayEquals(all,java.nio.file.Files.readAllBytes(f.toPath()));}
  s.close();
 }
 @Test public void lightning()throws Exception{ // only while a download runs
  jobs().clear();Activity a=open(2,1f);Object m=get(a,"mark");java.lang.reflect.Field f=m.getClass().getDeclaredField("power");f.setAccessible(true);
  java.lang.reflect.Field pu=m.getClass().getDeclaredField("pulse");pu.setAccessible(true);
  // how many flashes in 30 seconds
  java.util.concurrent.Callable<Integer> flashes=()->{Set<Object> x=new HashSet<>();Object was=pu.get(m);for(int i=0;i<300;i++){Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100));Object o=pu.get(m);if(o!=was)x.add(o);}return x.size();};
  Assert.assertEquals(0,(int)flashes.call());
  jobs().add(job("RUN","رحلة",46,"22 من 48 م.ب",""));call(a,"sync",null,null);int seen=flashes.call();System.out.println("== flashes "+seen);Assert.assertTrue(seen>=4&&seen<=12);
  f.set(m,1f);((View)m).invalidate();shot(a,"up_bolt",false);f.set(m,0f);
  jobs().clear();call(a,"sync",null,null);idle();Assert.assertEquals(0,(int)flashes.call());
 }
 /** The logo's lightning as a row of pictures, when FILM names a folder. */
 @Test public void film()throws Exception{
  String to=System.getenv("FILM");if(to==null)return;new File(to).mkdirs();
  for(int mode=2;mode>0;mode--){
   jobs().clear();Activity a=open(mode,1f);View m=(View)get(a,"mark");m.measure(View.MeasureSpec.makeMeasureSpec(760,1<<30),View.MeasureSpec.makeMeasureSpec(510,1<<30));m.layout(0,0,760,510);
   Class<?> c=m.getClass();Map<String,java.lang.reflect.Field> f=new HashMap<>();for(String k:new String[]{"power","life","pulse","progress","saved","all","coils","ring","began"}){f.put(k,c.getDeclaredField(k));f.get(k).setAccessible(true);}
   java.lang.reflect.Method fl=c.getDeclaredMethod("flash",boolean.class),dot=c.getDeclaredMethod("dot",android.graphics.Canvas.class,long.class);fl.setAccessible(true);
   ((Random)get(a,"random")).setSeed(11+mode);
   int[] at={20,75,150,200,255};float[] st={},soft={0,.35f,.6f,.7f,.6f,.35f,.12f,0};int from=-999;long ms=1;
   for(int n=0;n<390;n++){
    SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis()+33);
    for(int k=0;k<at.length;k++)if(at[k]==n){fl.invoke(m,k%3==1);android.animation.ValueAnimator v=(android.animation.ValueAnimator)f.get("pulse").get(m);ms=v.getDuration();v.cancel();from=n;st=k%3==1?new float[]{0,1,.35f,.12f,.05f,.85f,.4f,.15f,0}:new float[]{0,1,.5f,.7f,.3f,.1f,0};}
    if(n==45)f.get("began").setLong(m,SystemClock.uptimeMillis());
    if(n>=45&&n<300)f.get("progress").setInt(m,(n-45)*100/254);
    if(n==300){f.get("progress").setInt(m,-1);f.get("saved").setLong(m,SystemClock.uptimeMillis());from=n;ms=1300;st=soft;f.get("all").setBoolean(m,true);((List<?>)f.get("coils").get(m)).clear();}
    float x=Math.min(1,(n-from)*33f/ms);float y=0;if(from>=0&&x<1){float q=x*(st.length-1);int i=Math.min(st.length-2,(int)q);y=st[i]+(st[i+1]-st[i])*(q-i);}
    f.get("power").setFloat(m,y);f.get("life").setFloat(m,from<0?1:x);
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(760,510,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas cv=new android.graphics.Canvas(b);cv.drawColor(mode==2?0xff102143:0xff4691cd);m.draw(cv);
    try(OutputStream o=new FileOutputStream(String.format(Locale.ROOT,"%s/%d_%04d.png",to,mode,n))){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,o);}
   }
  }
 }
 @Test public void lists()throws Exception{
  Class<?> e=Class.forName("app.sahab.video.Engine");java.lang.reflect.Method l=e.getDeclaredMethod("list",String.class),n=e.getDeclaredMethod("links",CharSequence.class),q=e.getDeclaredMethod("same",String.class);l.setAccessible(true);n.setAccessible(true);q.setAccessible(true);
  Assert.assertEquals("https://www.youtube.com/playlist?list=PLabc_-1",l.invoke(null,"https://youtu.be/abcdefghijk?list=PLabc_-1&si=x"));
  Assert.assertEquals("https://www.youtube.com/playlist?list=PLabc",l.invoke(null,"https://www.youtube.com/watch?v=abcdefghijk&list=PLabc&index=2"));
  for(String s:new String[]{"https://www.youtube.com/watch?v=abcdefghijk&list=RDabc","https://www.youtube.com/playlist?list=PLabc","https://youtu.be/abcdefghijk","https://soundcloud.com/a/b","mailto:x"})Assert.assertNull(l.invoke(null,s));
  Assert.assertEquals("https://soundcloud.com/me/sets/one",l.invoke(null,"https://soundcloud.com/me/song?in=me/sets/one&si=1"));
  Assert.assertEquals(q.invoke(null,"https://youtu.be/abcdefghijk?si=1"),q.invoke(null,"https://www.youtube.com/watch?v=abcdefghijk&list=PL1"));
  Assert.assertEquals(Arrays.asList("https://a.com/1","https://b.com/2"),n.invoke(null,"https://a.com/1\nhttps://b.com/2، https://a.com/1"));
  jobs().clear();Object j=job("RUN","الدرس الأول",46,"22 من 48 م.ب","");java.lang.reflect.Field f=j.getClass().getDeclaredField("url");f.setAccessible(true);f.set(j,"https://youtu.be/abcdefghijk?list=PLabc");jobs().add(j);
  Activity a=open(1,1f);View root=a.getWindow().getDecorView();shot(a,"up_from",false);find(root,"القائمة كلها").performClick();idle();Assert.assertEquals(2,jobs().size());Assert.assertNull(find(root,"القائمة كلها"));jobs().clear();
 }
 @Test public void choose()throws Exception{
  jobs().clear();Application app=RuntimeEnvironment.getApplication();app.getSharedPreferences("local",0).edit().putBoolean("asked",true).putString("archive","[{\"uri\":\"content://none/1\",\"url\":\"https://e.com/2\"}]").commit();
  Object j=job("ASK","دروس الرياضيات للصف الرابع",0,"","");org.json.JSONArray a=new org.json.JSONArray();
  for(int i=1;i<=12;i++)a.put(new org.json.JSONObject().put("url","https://e.com/"+i).put("title","الدرس "+i+": الكسور والأعداد").put("length",300+i*7));
  java.lang.reflect.Field f=j.getClass().getDeclaredField("choice");f.setAccessible(true);f.set(j,a);jobs().add(j);
  Activity v=open(1,1f);View root=v.getWindow().getDecorView();shot(v,"up_list",false);Assert.assertNotNull(find(root,"الجديد  ·  11"));
  find(root,"اختر").performClick();idle();shot(v,"up_choose",true);
  View box=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();
  Assert.assertNotNull(find(box,"حمّل 11 مقطعًا"));find(box,"1.  ").performClick();idle();find(box,"حمّل 10 مقاطع").performClick();idle();
  Assert.assertEquals(10,jobs().size());Assert.assertNotNull(find(root,"و8 مقاطع في الانتظار"));shot(v,"up_long",false);
  set("loaded",false);jobs().clear();Object ctx=v;java.lang.reflect.Method m=Class.forName("app.sahab.video.Work").getDeclaredMethod("load",android.content.Context.class);m.setAccessible(true);m.invoke(null,ctx);Assert.assertEquals(10,jobs().size());
  jobs().clear();
 }
 @Test public void signature()throws Exception{
  java.lang.reflect.Method m=Class.forName("app.sahab.video.Engine").getDeclaredMethod("signed",byte[].class,byte[].class,java.security.PublicKey.class);m.setAccessible(true);
  for(String k:new String[]{"RSA","EC"}){
   java.security.KeyPairGenerator g=java.security.KeyPairGenerator.getInstance(k);g.initialize(k.equals("EC")?256:2048);java.security.KeyPair p=g.generateKeyPair();byte[] d="data".getBytes();
   java.security.Signature s=java.security.Signature.getInstance(k.equals("EC")?"SHA256withECDSA":"SHA256withRSA");s.initSign(p.getPrivate());s.update(d);byte[] x=s.sign();
   Assert.assertTrue((Boolean)m.invoke(null,d,x,p.getPublic()));Assert.assertFalse((Boolean)m.invoke(null,"datb".getBytes(),x,p.getPublic()));
  }
 }
 public static class Fake extends ContentProvider{
  public boolean onCreate(){return true;}public String getType(android.net.Uri u){return u.toString().endsWith("2")?"audio/mp4":"video/mp4";}
  public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){return null;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){return null;}static int deleted;public int delete(android.net.Uri u,String a,String[] b){deleted++;return 1;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 0;}
 }
}
