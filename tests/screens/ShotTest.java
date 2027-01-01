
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
 static java.lang.reflect.Field field(Class<?> c,String n)throws Exception{for(;c!=null;c=c.getSuperclass())try{return c.getDeclaredField(n);}catch(NoSuchFieldException e){}throw new NoSuchFieldException(n);}
 static Object get(Object o,String n)throws Exception{java.lang.reflect.Field f=field(o!=null?o.getClass():Class.forName("app.sahab.video."+n.substring(0,n.indexOf("."))),n.substring(n.indexOf(".")+1));f.setAccessible(true);return f.get(o);}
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
  int away=Fake.deleted;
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
  undo.performClick();wait(a,"شرح درس");Assert.assertNotNull(find(root,"شرح درس"));Assert.assertEquals(away,Fake.deleted);
  call(a,"select",int.class,3);idle();shot(a,n+"_set",false);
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
 @Test public void signing()throws Exception{ // a site that wants an account: its own page, then the download again, and out of it
  Activity a=open(1,1f);jobs().clear();Class<?> sites=Class.forName("app.sahab.video.Sites");android.webkit.CookieManager m=android.webkit.CookieManager.getInstance();m.removeAllCookies(null);
  Object j=job("FAIL","مقطع خاص",0,"","الفيديو خاص أو يتطلب تسجيل الدخول.");java.lang.reflect.Field u=j.getClass().getDeclaredField("url");u.setAccessible(true);u.set(j,"https://vimeo.com/123");jobs().add(j);
  Object y=job("FAIL","من يوتيوب",0,"","");u.set(y,"https://youtu.be/abc");jobs().add(y);call(a,"sync",null,null);idle();
  View root=a.getWindow().getDecorView();shot(a,"sign_card",false);Assert.assertNotNull(find(root,"يطلب يوتيوب"));
  find(root,"سجّل الدخول").performClick();idle();shot(a,"sign_ask",true);Assert.assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  find(org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView(),"افتح الصفحة").performClick();idle();
  Intent i=Shadows.shadowOf(a).getNextStartedActivity();Assert.assertEquals("vimeo.com",i.getStringExtra("site"));
  Activity s=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Sign"),i).setup().get();idle();shot(s,"sign_page",false);
  Assert.assertEquals("https://vimeo.com/log_in",Shadows.shadowOf((android.webkit.WebView)get(s,"web")).getLastLoadedUrl());Assert.assertFalse(s.isFinishing());
  m.setCookie("https://vimeo.com/","vimeo=secret; Domain=vimeo.com; Path=/; Secure");m.setCookie("https://other.com/","x=1");
  for(int k=0;k<4;k++)idle();Assert.assertTrue(s.isFinishing());
  java.lang.reflect.Field f=j.getClass().getDeclaredField("state");f.setAccessible(true);Assert.assertNotEquals("fail",f.get(j));
  java.lang.reflect.Method json=sites.getDeclaredMethod("json",Context.class);json.setAccessible(true);String said=String.valueOf(json.invoke(null,a));Assert.assertTrue(said,said.contains("secret")&&!said.contains("other.com"));
  jobs().clear();call(a,"count",null,null);call(a,"accounts",null,null);idle();shot(a,"sign_list",true);
  find(org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView(),"الخروج من vimeo").performClick();idle();
  Assert.assertNull(json.invoke(null,a));Assert.assertFalse(String.valueOf(m.getCookie("https://vimeo.com/")).contains("secret"));
 }
 @Test public void gone()throws Exception{ // a saved film leaves the home page once it was seen there; the clipboard does not offer a link twice
  jobs().clear();Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().clear().putBoolean("asked",true).putInt("mode",1).putInt("auto",0).commit();
  org.robolectric.android.controller.ActivityController<Main> k=Robolectric.buildActivity(Main.class).setup();Activity a=k.get();idle();View root=a.getWindow().getDecorView();
  k.pause().stop();jobs().add(job("DONE","أغنية",100,"",""));k.restart().start().resume();idle();Assert.assertNotNull("came while away",find(root,"أغنية"));shot(a,"gone_card",false);
  k.pause().resume();idle();Assert.assertNotNull(find(root,"أغنية"));k.pause().stop().restart().start().resume();idle();Assert.assertNull(find(root,"أغنية"));Assert.assertEquals(0,jobs().size());
  jobs().add(job("DONE","أغنية",100,"",""));call(a,"sync",null,null);idle();find(root,"إخفاء البطاقة").performClick();idle();Assert.assertNull(find(root,"أغنية"));
  ClipboardManager c=app.getSystemService(ClipboardManager.class);android.widget.TextView in=(android.widget.TextView)get(a,"input");c.setPrimaryClip(ClipData.newPlainText("","https://a.bandcamp.com/album/x"));
  call(a,"clip",boolean.class,false);Assert.assertEquals("https://a.bandcamp.com/album/x",in.getText().toString());
  method("Work","add").invoke(null,app,"https://a.bandcamp.com/album/x","audio");jobs().clear();in.setText("");Activity b=Robolectric.buildActivity(Main.class).setup().get();in=(android.widget.TextView)get(b,"input");
  call(b,"clip",boolean.class,false);Assert.assertEquals("",in.getText().toString());call(b,"clip",boolean.class,true);Assert.assertEquals("https://a.bandcamp.com/album/x",in.getText().toString());jobs().clear();
 }
 @Test public void asking()throws Exception{ // the window of a link: at once, then what is in it; nothing moves
  jobs().clear();Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().clear().putBoolean("asked",true).putInt("mode",2).commit();
  Class<? extends Activity> c=(Class<? extends Activity>)Class.forName("app.sahab.video.Ask");Class<?> json=org.json.JSONObject.class;int[] tall={0};
  String[][] all={{"https://rawppl.bandcamp.com/album/x","","1","0101","يفحص الرابط"},{"https://rawppl.bandcamp.com/album/x","{\"type\":\"list\",\"title\":\"Where There's Hope EP\",\"count\":5,\"heard\":true,\"no\":[\"video\",\"text\"]}","1","0101","صوت  ·  5 مقاطع"},
   {"https://youtu.be/abcdefghijk","{\"type\":\"video\",\"title\":\"رحلة الشتاء إلى وادي رم\",\"length\":272,\"high\":1080,\"no\":[]}","0","1111","فيديو  ·  4:32  ·  حتى 1080"},{"https://e.com/a/guide.pdf","{\"type\":\"file\",\"title\":\"دليل الطالب.pdf\",\"size\":3145728,\"no\":[\"video\",\"audio\",\"text\"]}","3","0001","ملف  ·  3 م.ب"},
   {"https://vimeo.com/1","{\"fail\":\"login\"}","0","1111","الفيديو خاص"},{"https://e.com/x","{\"type\":\"page\",\"title\":\"Nothing\",\"count\":0}","0","1111","اختر ما تريد"}};
  for(int i=0;i<all.length;i++){String[] x=all[i];Activity q=Robolectric.buildActivity(c,new Intent().putExtra("link",x[0])).setup().get();
   java.lang.reflect.Method told=c.getDeclaredMethod("told",json);told.setAccessible(true);if(i>0)told.invoke(q,new org.json.JSONObject(x[1]));else{java.lang.reflect.Field f=field(c,"wait");}
   if(i==0){told.invoke(q,new org.json.JSONObject("{\"type\":\"name\",\"title\":\"Winter\"}"));Assert.assertEquals("Winter",((android.widget.TextView)get(q,"name")).getText().toString());((android.widget.TextView)get(q,"line")).setText("يفحص الرابط…");((View)get(q,"wait")).setVisibility(0);}idle();shot(q,"ask"+i,true);
   Assert.assertEquals(x[2],String.valueOf(get(q,"lit")));Assert.assertTrue(x[4],((android.widget.TextView)get(q,"line")).getText().toString().startsWith(x[4]));View[] t=(View[])get(q,"tile");String on="";for(View v:t)on+=v.isEnabled()?"1":"0";Assert.assertEquals(x[3],on);
   int h=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView().getHeight();if(tall[0]==0)tall[0]=h;Assert.assertEquals(tall[0],h);
   if(i==1){t[1].performClick();idle();Assert.assertEquals(1,jobs().size());Assert.assertTrue(q.isFinishing());}else q.finish();}
  // what was read goes with the download of the same link
  Class<?> pk=Class.forName("app.sahab.video.Peek");java.lang.reflect.Constructor<?> n=pk.getDeclaredConstructor(Context.class,String.class);n.setAccessible(true);Object k=n.newInstance(app,"https://rawppl.bandcamp.com/album/x");File d=(File)get(k,"dir");d.mkdirs();new FileOutputStream(new File(d,"look.json")).close();
  java.lang.reflect.Field f=field(pk,"done");f.setAccessible(true);f.set(k,true);java.lang.reflect.Method g=pk.getDeclaredMethod("give",Context.class);g.setAccessible(true);g.invoke(k,app);
  Assert.assertTrue(new File(app.getFilesDir(),"jobs/"+get(jobs().get(0),"id")+"/look.json").exists());jobs().clear();
 }
 @Test public void twice()throws Exception{ // Android may open the app a second time over itself: the one that stays still hears of its list
  Object[] keep={open(1,1f)};Activity a=(Activity)keep[0];jobs().clear();jobs().add(job("FAIL","مقطع خاص",0,"","لم أجد في هذا الرابط شيئًا يُحمَّل."));call(a,"sync",null,null);idle();
  org.robolectric.android.controller.ActivityController<Main> b=Robolectric.buildActivity(Main.class).setup();idle();b.pause().stop().destroy();idle();
  java.lang.reflect.Method r=Activity.class.getDeclaredMethod("onResume");r.setAccessible(true);r.invoke(a);idle();
  View root=a.getWindow().getDecorView();Assert.assertNotNull(find(root,"مقطع خاص"));find(root,"إزالة من القائمة").performClick();idle();
  Assert.assertEquals(0,jobs().size());Assert.assertNull("the card stays",find(root,"مقطع خاص"));
  // the same for songs chosen out of an album
  set("running",true);Object l=job("ASK","Where There's Hope",0,"","");java.lang.reflect.Field f=l.getClass().getDeclaredField("choice");f.setAccessible(true);f.set(l,new org.json.JSONArray("[{\"url\":\"https://a.bandcamp.com/track/1\",\"title\":\"One\"},{\"url\":\"https://a.bandcamp.com/track/2\",\"title\":\"Two\"}]"));f=l.getClass().getDeclaredField("q");f.setAccessible(true);f.set(l,"audio");
  jobs().add(l);call(a,"sync",null,null);idle();find(root,"حمّل الكل").performClick();idle();Assert.assertEquals(2,jobs().size());Assert.assertNotNull(find(root,"One"));Assert.assertNull(find(root,"حمّل الكل"));set("running",false);jobs().clear();
 }
 @Test public void queue()throws Exception{ // no engine here: the download must end with a reason, a notification, and stay to be tried again
  jobs().clear();Application app=RuntimeEnvironment.getApplication();set("visible",false);set("running",false);
  app.getSharedPreferences("local",0).edit().putBoolean("asked",true).putInt("now",1).commit();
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
  shot(a,"up_dot",false);call(a,"select",int.class,3);idle();
  Assert.assertNotNull(find(root,"سحاب 9.9 متاح"));shot(a,"up_found",false);
  find(root,"حدّث الآن").performClick();idle();Assert.assertEquals(1,jobs().size());Assert.assertNotNull(find(root,"إلغاء"));
  Object j=jobs().get(0);java.lang.reflect.Field f=j.getClass().getDeclaredField("state");f.setAccessible(true);f.set(j,get(null,"Work.RUN"));
  f=j.getClass().getDeclaredField("percent");f.setAccessible(true);f.set(j,38);f=j.getClass().getDeclaredField("line");f.setAccessible(true);f.set(j,"22 من 58 م.ب");
  call(a,"sync",null,null);idle();shot(a,"up_run",false);
  Assert.assertNotNull(find(root,"38%"));
  call(a,"select",int.class,0);idle();find(root,"الصوت فقط").performClick();idle();Assert.assertNotNull(find(root,"الصوت وحده"));shot(a,"up_sound",false);call(a,"select",int.class,3);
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
  // a link that comes while the app's update is coming goes first, and the update goes on from where it was
  jobs().clear();java.lang.reflect.Field q=j.getClass().getDeclaredField("q");q.setAccessible(true);q.set(j,"app");Object w=job("WAIT","رابط",0,"","");jobs().add(j);jobs().add(w);
  try(FileOutputStream o=new FileOutputStream(f)){o.write(all,0,300000);}java.net.HttpURLConnection h=(java.net.HttpURLConnection)u.openConnection();h.setRequestProperty("Range","bytes=300000-");
  try{m.invoke(null,h,f,j);Assert.fail();}catch(java.lang.reflect.InvocationTargetException e){Assert.assertEquals("Aside",e.getCause().getClass().getSimpleName());}Assert.assertTrue(f.length()>=300000&&f.length()<all.length);
  jobs().remove(w);h=(java.net.HttpURLConnection)u.openConnection();h.setRequestProperty("Range","bytes="+f.length()+"-");m.invoke(null,h,f,j);Assert.assertArrayEquals(all,java.nio.file.Files.readAllBytes(f.toPath()));jobs().clear();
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
 static Intent watch(Application app,int id,String type,String name,int ms)throws Exception{
  org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(org.robolectric.shadows.util.DataSource.toDataSource(app,android.net.Uri.parse("content://fake/"+id)),new org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(ms,0));
  java.lang.reflect.Method m=Class.forName("app.sahab.video.Archive").getDeclaredMethod("show",android.content.Context.class,android.net.Uri.class,String.class,String.class,String.class,int.class,long.class);m.setAccessible(true);
  return (Intent)m.invoke(null,app,android.net.Uri.parse("content://fake/"+id),name,type,"https://youtu.be/abcdefghijk",0,ms/1000L);
 }
 static void words(Application app)throws Exception{
  String[] t={"نبدأ درس اليوم بالكسور المتساوية","إذا قسّمنا الرغيف إلى نصفين","فكل نصف يساوي ربعين","انظروا إلى الرسم على اللوح","ثم نجمع النصف مع الربع","فيصير الناتج ثلاثة أرباع","وهذا ما سنتدرّب عليه الآن","افتحوا الكتاب على الصفحة العشرين"};
  org.json.JSONArray l=new org.json.JSONArray();for(int i=0;i<200;i++)l.put(new org.json.JSONArray().put(i*3500).put(i*3500+3000).put(t[i%t.length]));
  File f=File.createTempFile("wrd","json");try(FileWriter w=new FileWriter(f)){w.write(new org.json.JSONObject().put("title","x").put("lang","ar").put("lines",l).toString());}
  java.lang.reflect.Method m=Class.forName("app.sahab.video.Words").getDeclaredMethod("put",android.content.Context.class,String.class,int.class,File.class);m.setAccessible(true);m.invoke(null,app,"https://www.youtube.com/watch?v=abcdefghijk",0,f);
 }
 static void idleFor(int ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms));}
 static Object play(String n,Class<?>[] c,Object... v)throws Exception{java.lang.reflect.Method m=Class.forName("app.sahab.video.Play").getDeclaredMethod(n,c);m.setAccessible(true);return m.invoke(null,v);}
 static void m0(Activity a)throws Exception{java.lang.reflect.Method m=a.getClass().getDeclaredMethod("show",boolean.class);m.setAccessible(true);m.invoke(a,true);idleFor(100);}
 @Test public void player()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.picture_in_picture",true);Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();play("close",new Class[0]);app.getSharedPreferences("local",0).edit().remove("places").putBoolean("named",true).putInt("mode",1).putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"شرح درس الكسور للصف الرابع\",\"url\":\"https://youtu.be/abcdefghijk\",\"size\":45678901,\"length\":725},{\"uri\":\"content://fake/2\",\"name\":\"سورة الملك\",\"url\":\"\",\"size\":9678901,\"length\":820}]").commit();
  Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");
  org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,watch(app,1,"video/mp4","شرح درس الكسور للصف الرابع",725000)).setup();Activity a=c.get();idleFor(600);
  View root=a.getWindow().getDecorView();shot(a,"play_nowords",false);Assert.assertNotNull(find(root,"أحضر النص"));Assert.assertEquals(true,play("playing",new Class[0]));
  find(root,"أحضر النص").performClick();idle();Assert.assertEquals(1,jobs().size());words(app);jobs().clear();idleFor(1500);Assert.assertNull(find(root,"أحضر النص"));
  play("go",new Class[]{int.class},266500);idleFor(900);idle();shot(a,"play_video",false);
  {android.widget.ListView li=(android.widget.ListView)get(a,"list");java.lang.reflect.Method tp=li.getClass().getDeclaredMethod("top"),sz=li.getClass().getDeclaredMethod("size");tp.setAccessible(true);sz.setAccessible(true);
   li.scrollListBy(30);idleFor(100);li.scrollListBy(1);float y=(Float)tp.invoke(li)+(Float)sz.invoke(li)/2;int first=li.getFirstVisiblePosition();touch(li,0,10,y);Assert.assertEquals(true,get(li,"held"));int lh=li.getHeight();touch(li,2,10,lh*.6f);idleFor(50);shot(a,"words_pull",false);int mid=li.getFirstVisiblePosition();Assert.assertTrue(first+" "+mid,mid>100&&mid<150);
   touch(li,2,10,lh+50);idleFor(50);Assert.assertEquals(199,li.getLastVisiblePosition());touch(li,2,10,-50);idleFor(50);Assert.assertEquals(0,li.getFirstVisiblePosition());touch(li,1,10,-50);Assert.assertEquals(false,get(li,"held"));Assert.assertEquals(true,play("playing",new Class[0]));
   idleFor(6000);touch(li,0,li.getWidth()-40,60);Assert.assertEquals(false,get(li,"held"));touch(li,3,li.getWidth()-40,60);}
  play("go",new Class[]{int.class},266500);idleFor(5000);
  find(root,"إضافة ترجمة وضبطها").performClick();idle();for(int i=0;i<3;i++)find(root,"الترجمة أبعد").performClick();idle();Assert.assertNotNull(find(root,"تتأخر 1.5"));Assert.assertEquals(1500,get(get(a,"words"),"shift"));shot(a,"play_tune",false);for(int i=0;i<3;i++)find(root,"الترجمة أبكر").performClick();idle();Assert.assertNotNull(find(root,"في وقتها"));find(root,"إضافة ترجمة وضبطها").performClick();idle();
  // the finger: across (to the left = forward), up at the right, up at the left, twice at the left side
  View v=(View)get(a,"screen");int w=v.getWidth(),h=v.getHeight();int at=(Integer)play("at",new Class[0]);
  drag(v,w*.7f,h*.5f,w*.4f,h*.5f);idleFor(400);int then=(Integer)play("at",new Class[0]);System.out.println("== drag "+at+" "+then);Assert.assertTrue(then>at+5000);
  android.media.AudioManager am=app.getSystemService(android.media.AudioManager.class);am.setStreamVolume(3,3,0);drag(v,w*.8f,h*.8f,w*.8f,h*.3f);idleFor(100);Assert.assertTrue(am.getStreamVolume(3)>5);shot(a,"play_vol",false);
  {int top=am.getStreamMaxVolume(3);am.setStreamVolume(3,top-3,0);touch(v,0,w*.8f,h*.9f);for(int i=1;i<9;i++)touch(v,2,w*.8f,h*(.9f-i*.1f));idleFor(50);Assert.assertEquals("never past it in one pull",100,get(null,"Play.boost"));Assert.assertEquals(top,am.getStreamVolume(3));Assert.assertNotNull(find(root,"100%"));shot(a,"loud_end",false);touch(v,1,w*.8f,h*.1f);idleFor(900);
   touch(v,0,w*.8f,h*.8f);for(int i=1;i<5;i++)touch(v,2,w*.8f,h*(.8f-i*.1f));int half=(Integer)get(null,"Play.boost");System.out.println("== loud "+half);Assert.assertTrue(half>110&&half<260);for(int i=5;i<9;i++)touch(v,2,w*.8f,h*(.8f-i*.1f));touch(v,2,w*.8f,-h*.9f);Assert.assertEquals(300,get(null,"Play.boost"));idleFor(50);shot(a,"loud_300",false);touch(v,1,w*.8f,-h);idleFor(900);
   Assert.assertEquals(954,method("Play","gain").invoke(null,300));Assert.assertEquals(0,method("Play","gain").invoke(null,100));
   drag(v,w*.8f,h*.4f,w*.8f,h*.8f);int less=(Integer)get(null,"Play.boost");Assert.assertTrue(""+less,less<300&&less>100);Assert.assertEquals(top,am.getStreamVolume(3));idleFor(900);drag(v,w*.8f,h*.4f,w*.8f,h*2.2f);Assert.assertEquals(100,get(null,"Play.boost"));Assert.assertTrue(am.getStreamVolume(3)<top);idleFor(900);method("Play","boost",1).invoke(null,200);}
  float l=a.getWindow().getAttributes().screenBrightness;drag(v,w*.2f,h*.3f,w*.2f,h*.8f);float l2=a.getWindow().getAttributes().screenBrightness;System.out.println("== light "+l+" "+l2);Assert.assertTrue(l2>0&&l2<1);
  idleFor(900);at=(Integer)play("at",new Class[0]);touch(v,0,w*.1f,h*.5f);touch(v,1,w*.1f,h*.5f);idleFor(60);touch(v,0,w*.1f,h*.5f);touch(v,1,w*.1f,h*.5f);idleFor(300);then=(Integer)play("at",new Class[0]);Assert.assertTrue(at+" "+then,then>=at+9900&&then<at+12000);
  // held down: forward at the left, backwards at the right; drawn along it goes faster, against it slower; up again it plays as before
  {float px=a.getResources().getDisplayMetrics().density;for(int side=0;side<2;side++){
   float x0=w*(side==0?.3f:.7f),s0=side==0?-1:1,way=-s0;play("go",new Class[]{int.class},350000);idleFor(500);touch(v,0,x0,h*.5f);idleFor(500);
   if(side==0)Assert.assertEquals(2f,get(null,"Play.speed"));else Assert.assertEquals(-2f,pace(500),.3f);{View tp=(View)get(a,"tip");Assert.assertTrue("at the edge, not over the film's middle",tp.isShown()&&tp.getBottom()<v.getHeight()/4+20&&tp.getTop()<40);}shot(a,"play_hold"+side,false);
   View pl=(View)get(((List)get(a,"panels")).get(0),"ride");Assert.assertTrue("the speed is on the line",pl.isShown());Assert.assertEquals("2×",get(pl,"say"));
   touch(v,2,x0+s0*px*80,h*.5f);if(side==0)Assert.assertEquals(4f,get(null,"Play.speed"));else Assert.assertEquals(-4f,pace(500),.3f);
   touch(v,2,x0+s0*px*150,h*.5f);Assert.assertEquals(16*way,pace(500),1f);
   touch(v,2,x0-s0*px*40,h*.5f);if(side==0)Assert.assertEquals(1f,get(null,"Play.speed"));else Assert.assertEquals(-1f,pace(500),.3f);
   touch(v,1,x0-s0*px*40,h*.5f);idleFor(300);Assert.assertEquals(1f,get(null,"Play.speed"));Assert.assertEquals(0f,get(null,"Play.run"));Assert.assertEquals(true,play("playing",new Class[0]));Assert.assertEquals(1f,pace(1000),.2f);}
   Assert.assertFalse(((View)get(((List)get(a,"panels")).get(0),"ride")).isShown());Assert.assertEquals("the signs over the film are back",1f,((View)get(a,"over")).getAlpha(),0);
   // in a paused film too, which then stays paused; and not past the beginning
   play("pause",new Class[0]);play("go",new Class[]{int.class},1500);idleFor(300);touch(v,0,w*.8f,h*.5f);idleFor(2500);Assert.assertEquals(0,((Integer)play("at",new Class[0])).intValue());touch(v,1,w*.8f,h*.5f);idleFor(300);Assert.assertEquals(false,play("playing",new Class[0]));play("go",new Class[]{int.class},300000);play("play",new Class[0]);idleFor(300);}
  find(root,"سرعة التشغيل").performClick();idle();Assert.assertNotNull(find(root,"سرعة التشغيل 1.25"));
  find(root,"ملء الشاشة").performClick();idle();RuntimeEnvironment.setQualifiers("+land");c.configurationChange();idleFor(500);shot(a,"play_full",false);Assert.assertNotNull(find(root,"قفل اللمس"));
  {View s=(View)get(a,"screen"),rd=(View)get(a,"ride"),ov=(View)get(a,"over");int fw=s.getWidth(),fh=s.getHeight();float px=a.getResources().getDisplayMetrics().density;play("go",new Class[]{int.class},350000);idleFor(300);
   touch(s,0,fw*.3f,fh*.5f);idleFor(600);Assert.assertTrue(rd.isShown());Assert.assertEquals(0f,ov.getAlpha(),0);shot(a,"ride_hold",false);touch(s,2,fw*.3f-px*120,fh*.5f);idleFor(300);Assert.assertEquals("8×",get(rd,"say"));shot(a,"ride_fast",false);touch(s,1,fw*.3f-px*120,fh*.5f);idleFor(300);Assert.assertFalse(rd.isShown());Assert.assertEquals(1f,ov.getAlpha(),0);
   app.getSharedPreferences("local",0).edit().putInt("rush",9).commit();touch(s,0,fw*.95f,fh*.5f);idleFor(900);shot(a,"ride_back",false);Assert.assertEquals(-1,get(rd,"way"));touch(s,1,fw*.95f,fh*.5f);idleFor(300);
   touch(s,0,fw*.7f,fh*.5f);for(int i=1;i<8;i++)touch(s,2,fw*(.7f-i*.05f),fh*.5f);idle();Assert.assertTrue(((String)get(rd,"say")).startsWith("+"));shot(a,"ride_swipe",false);touch(s,1,fw*.35f,fh*.5f);idleFor(200);Assert.assertFalse(rd.isShown());
   touch(s,0,fw*.05f,fh*.5f);touch(s,1,fw*.05f,fh*.5f);idleFor(60);touch(s,0,fw*.05f,fh*.5f);touch(s,1,fw*.05f,fh*.5f);idleFor(100);Assert.assertEquals("+10",get(rd,"say"));Assert.assertTrue(rd.isShown());shot(a,"ride_ten",false);idleFor(900);Assert.assertFalse(rd.isShown());Assert.assertEquals(1f,ov.getAlpha(),0);
   play("go",new Class[]{int.class},266500);idleFor(300);m0(a);}
  find(root,"طريقة العرض").performClick();idleFor(100);find(root,"يتمدد في").performClick();idleFor(200);v=(View)get(a,"screen");View pic=(View)get(a,"video");Assert.assertEquals(v.getWidth(),pic.getLayoutParams().width);Assert.assertEquals(v.getHeight(),pic.getLayoutParams().height);shot(a,"play_shape",false);
  find(root,"الأبعاد الأصلية").performClick();idleFor(200);Assert.assertTrue(pic.getLayoutParams().height<v.getHeight()||pic.getLayoutParams().width<v.getWidth());
  pinch(v,200,400);idleFor(50);Assert.assertEquals(2f,pic.getScaleX(),.05f);pinch(v,400,150);idleFor(50);Assert.assertNull(find(root,"قفل اللمس"));find(root,"ملء الشاشة").performClick();idleFor(100);
  find(root,"قفل اللمس").performClick();idle();Assert.assertNotNull(find(root,"المس مطوّلًا"));find(root,"المس مطوّلًا").performLongClick();idle();Assert.assertNotNull(find(root,"قفل اللمس"));
  c.pause().stop();Assert.assertEquals("heard with the screen locked",true,play("playing",new Class[0]));c.restart().start().resume();
  app.getSharedPreferences("local",0).edit().putInt("behind",0).commit();c.pause().stop();Assert.assertEquals(false,play("playing",new Class[0]));app.getSharedPreferences("local",0).edit().remove("behind").commit();c.restart().start().resume();
  RuntimeEnvironment.setQualifiers("+port");a.onBackPressed();idleFor(100);shot(a,"play_page",false);{int id=org.robolectric.shadows.ShadowDisplayManager.addDisplay("w1280dp-h720dp-land-xhdpi");Display d=app.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(id);java.lang.reflect.Method m=W.getDeclaredMethod("show",Display.class);m.setAccessible(true);m.invoke(a,d);idleFor(300);}
  Assert.assertNotNull(find(root,"يُعرض على"));Assert.assertNull(find(root,"متابعة الصوت فقط"));shot(a,"play_tv",false);c.pause().stop();idleFor(50);c.restart().start().resume();find(root,"إيقاف العرض").performClick();idle();Assert.assertNull(find(root,"يُعرض على"));
  {org.robolectric.shadows.ShadowMediaMetadataRetriever.addException(org.robolectric.shadows.util.DataSource.toDataSource("none"),new RuntimeException());View bar=find(root,"مكان التشغيل");int was=(Integer)play("at",new Class[0]);touch(bar,0,bar.getWidth()*.45f,30);for(int i=0;i<8;i++){touch(bar,2,bar.getWidth()*(.4f-i*.03f),30);Thread.sleep(40);idle();}
   View b=(View)get(get(a,"peek"),"box");Assert.assertEquals(0,b.getVisibility());Assert.assertEquals("the film waits for the finger",was,((Integer)play("at",new Class[0])).intValue(),400);shot(a,"play_peek",false);Assert.assertNotNull(find(b,((android.widget.TextView)get(get(a,"panels")instanceof List?((List)get(a,"panels")).get(0):null,"from")).getText().toString()));touch(bar,1,bar.getWidth()*.19f,30);idleFor(100);Assert.assertEquals(8,b.getVisibility());Assert.assertTrue((Integer)play("at",new Class[0])>was+60000);}
  find(root,"متابعة الصوت فقط").performClick();idle();Assert.assertTrue(a.isFinishing());c.pause().stop().destroy();Assert.assertEquals(true,play("playing",new Class[0]));
  {Activity m=open(1,1f);Assert.assertNotNull(find(m.getWindow().getDecorView(),"إغلاق المشغّل"));m.finish();}play("pause",new Class[0]);play("close",new Class[0]);
  Activity big;{android.provider.Settings.System.putFloat(app.getContentResolver(),"font_scale",2f);RuntimeEnvironment.setFontScale(2f);big=Robolectric.buildActivity(W,watch(app,1,"video/mp4","شرح درس الكسور للصف الرابع",725000)).setup().get();idleFor(600);shot(big,"play_big",false);RuntimeEnvironment.setFontScale(1f);big.finish();}
  // the place is remembered, and shown in the archive
  Activity b=open(1,1f);call(b,"select",int.class,1);wait(b,"وقفت عند");shot(b,"play_place",false);Assert.assertNotNull(find(b.getWindow().getDecorView(),"وقفت عند"));
 }
 static void pinch(View v,float from,float to){
  float y=v.getHeight()/2f,x=v.getWidth()/2f;long t=SystemClock.uptimeMillis();MotionEvent.PointerProperties[] p={new MotionEvent.PointerProperties(),new MotionEvent.PointerProperties()};p[1].id=1;
  float[][] steps={{0,1,from},{5|1<<8,2,from},{2,2,(from+to)/2},{2,2,to},{6|1<<8,2,to},{1,1,to}};
  for(float[] s:steps){MotionEvent.PointerCoords[] c={new MotionEvent.PointerCoords(),new MotionEvent.PointerCoords()};c[0].x=x-s[2]/2;c[1].x=x+s[2]/2;c[0].y=c[1].y=y;v.dispatchTouchEvent(MotionEvent.obtain(t,t,(int)s[0],(int)s[1],p,c,0,0,1,1,0,0,0,0));}
 }
 static void drag(View v,float x,float y,float x2,float y2){touch(v,0,x,y);for(int i=1;i<=10;i++)touch(v,2,x+(x2-x)*i/10,y+(y2-y)*i/10);touch(v,1,x2,y2);}
 @Test public void sound()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();play("close",new Class[0]);app.getSharedPreferences("local",0).edit().remove("places").putInt("mode",2).putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"شرح درس الكسور للصف الرابع\",\"url\":\"https://youtu.be/abcdefghijk\",\"size\":45678901,\"length\":725}]").commit();
  Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");Intent i=watch(app,2,"audio/mp4","سورة الملك",820000);i.putExtra("url","");
  org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,i).setup();Activity a=c.get();idleFor(600);play("go",new Class[]{int.class},508000);idleFor(600);shot(a,"play_sound",false);
  // the finger on the cloud of a sound: held, across, twice; a touch stops it
  {Object pl=((List)get(a,"panels")).get(0);View rd=(View)get(pl,"ride"),cv=(View)((View)get(a,"tip")).getParent();int w=cv.getWidth(),h=cv.getHeight();float px=a.getResources().getDisplayMetrics().density;
   touch(cv,0,w*.3f,h*.5f);idleFor(600);Assert.assertEquals(2f,get(null,"Play.speed"));Assert.assertEquals("2×",get(rd,"say"));Assert.assertTrue(rd.isShown());Assert.assertTrue(((View)get(a,"tip")).isShown());shot(a,"sound_hold",false);touch(cv,1,w*.3f,h*.5f);idleFor(300);Assert.assertFalse(rd.isShown());Assert.assertEquals(1f,get(null,"Play.speed"));Assert.assertEquals(true,play("playing",new Class[0]));
   int at=(Integer)play("at",new Class[0]);touch(cv,0,w*.8f,h*.5f);idleFor(1200);Assert.assertEquals(-1,get(rd,"way"));touch(cv,1,w*.8f,h*.5f);idleFor(300);Assert.assertTrue((Integer)play("at",new Class[0])<at);
   at=(Integer)play("at",new Class[0]);touch(cv,0,w*.6f,h*.5f);for(int q=1;q<6;q++)touch(cv,2,w*(.6f-q*.05f),h*.5f);idle();Assert.assertTrue(((String)get(rd,"say")).startsWith("+"));touch(cv,1,w*.35f,h*.5f);idleFor(300);Assert.assertTrue((Integer)play("at",new Class[0])>at+3000);
   float l=a.getWindow().getAttributes().screenBrightness;drag(cv,w*.2f,h*.2f,w*.2f,h*.8f);Assert.assertEquals(l,a.getWindow().getAttributes().screenBrightness,0);touch(cv,0,w*.5f,h*.5f);touch(cv,1,w*.5f,h*.5f);idleFor(400);Assert.assertEquals(false,play("playing",new Class[0]));touch(cv,0,w*.5f,h*.5f);touch(cv,1,w*.5f,h*.5f);idleFor(400);Assert.assertEquals(true,play("playing",new Class[0]));
   play("go",new Class[]{int.class},508000);idleFor(400);}
  find(a.getWindow().getDecorView(),"بعد 30 دقيقة").performClick();idle();
  Service s=Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Play")).create().startCommand(0,1).get();Assert.assertNotNull(Shadows.shadowOf(s).getLastForegroundNotification());
  c.pause().stop().destroy();Assert.assertEquals(true,play("playing",new Class[0]));
  Activity b=open(2,1f);call(b,"select",int.class,1);wait(b,"شرح درس");idleFor(300);shot(b,"play_mini",false);View r=b.getWindow().getDecorView();Assert.assertNotNull(find(r,"سورة الملك"));
  Assert.assertEquals("another file begins as usual",100,get(null,"Play.boost"));method("Play","boost",1).invoke(null,200);
  idleFor(31*60000);Assert.assertEquals(false,play("playing",new Class[0]));
  find(r,"إغلاق المشغّل").performClick();idle();Assert.assertNull(find(r,"إغلاق المشغّل"));
  Assert.assertEquals(100,get(null,"Play.boost"));
 }
 @Test public void subtitles()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Class<?> W=Class.forName("app.sahab.video.Words");
  java.lang.reflect.Method add=W.getDeclaredMethod("add",android.content.Context.class,String.class,int.class,String.class,byte[].class),g=W.getDeclaredMethod("get",android.content.Context.class,String.class,int.class);add.setAccessible(true);g.setAccessible(true);
  String srt="1\r\n00:00:01,500 --> 00:00:03,000\r\n<i>مرحبا</i>\r\nبكم\r\n\r\n2\r\n00:01:04,000 --> 00:01:06,250\r\nوداعا\r\n",ass="[Events]\nDialogue: 0,0:00:01.50,0:00:03.00,Default,,0,0,0,,{\\an8}مرحبا\\Nبكم\nDialogue: 0,0:01:04.00,0:01:06.25,Default,,0,0,0,,وداعا\n",vtt="WEBVTT\n\n00:01.500 --> 00:03.000 align:start\nمرحبا\nبكم\n\n01:04.000 --> 01:06.250\nوداعا";
  for(byte[] b:new byte[][]{srt.getBytes("UTF-8"),srt.getBytes("windows-1256"),("\ufeff"+srt).getBytes("UTF-16LE"),ass.getBytes("UTF-8"),vtt.getBytes("UTF-8")}){
   Assert.assertEquals(2,add.invoke(null,app,"content://x/1",0,"t",b));Object w=g.invoke(null,app,"content://x/1",0);
   Assert.assertArrayEquals(new int[]{1500,64000},(int[])get(w,"from"));Assert.assertArrayEquals(new int[]{3000,66250},(int[])get(w,"to"));Assert.assertArrayEquals(new String[]{"مرحبا بكم","وداعا"},(String[])get(w,"said"));
  }
  Assert.assertEquals(0,add.invoke(null,app,"content://x/2",0,"t",new byte[]{1,2,3,-1,50}));
 }
 static java.lang.reflect.Method method(String c,String n,int args)throws Exception{for(java.lang.reflect.Method m:Class.forName("app.sahab.video."+c).getDeclaredMethods())if(m.getName().equals(n)&&m.getParameterCount()==args&&!m.isSynthetic()){m.setAccessible(true);return m;}throw new NoSuchMethodException(n);}
 static java.lang.reflect.Method method(String c,String n)throws Exception{for(java.lang.reflect.Method m:Class.forName("app.sahab.video."+c).getDeclaredMethods())if(m.getName().equals(n)&&!m.isSynthetic()){m.setAccessible(true);return m;}throw new NoSuchMethodException(n);}
 static void set(String c,String n,Object v)throws Exception{java.lang.reflect.Field f=field(Class.forName("app.sahab.video."+c),n);f.setAccessible(true);f.set(null,v);}
 static Object item(String c,String name,String type,long size,long done)throws Exception{java.lang.reflect.Constructor<?> k=Class.forName("app.sahab.video."+c).getDeclaredConstructor();k.setAccessible(true);Object i=k.newInstance();for(Object[] p:new Object[][]{{"name",name},{"type",type},{"size",size}}){java.lang.reflect.Field f=field(i.getClass(),(String)p[0]);f.setAccessible(true);f.set(i,p[1]);}((java.util.concurrent.atomic.AtomicLong)get(i,"done")).set(done);return i;}
 /** Real files over a real connection that is cut again and again. */
 @Test(timeout=60000) public void carry()throws Exception{
  File dir=java.nio.file.Files.createTempDirectory("carry").toFile();long[] sizes={5<<20|123,90<<20,1,0,2<<20};List<Object> items=new ArrayList<>();File[] from=new File[5],to=new File[5];Random rnd=new Random(3);
  for(int i=0;i<5;i++){from[i]=new File(dir,"a"+i);to[i]=new File(dir,"b"+i);byte[] b=new byte[(int)sizes[i]];rnd.nextBytes(b);java.nio.file.Files.write(from[i].toPath(),b);items.add(item("Carry$Item","ملف "+i,"video/mp4",sizes[i],0));}
  ClassLoader cl=Main.class.getClassLoader();Class<?> shelf=Class.forName("app.sahab.video.Carry$Shelf"),way=Class.forName("app.sahab.video.Carry$Way"),source=Class.forName("app.sahab.video.Carry$Source"),In=Class.forName("app.sahab.video.Carry$In"),Out=Class.forName("app.sahab.video.Carry$Out");
  String[] say={null};int[] seen=new int[3];
  Object s=java.lang.reflect.Proxy.newProxyInstance(cl,new Class[]{shelf},(p,m,a)->{switch(m.getName()){case "ask":seen[0]++;return say[0];case "open":return java.nio.channels.FileChannel.open(to[(Integer)a[0]].toPath(),java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.WRITE,java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);case "done":seen[1]++;return null;case "lost":seen[2]++;return null;}return null;});
  java.net.ServerSocket door=new java.net.ServerSocket(0,50,java.net.InetAddress.getLoopbackAddress());java.lang.reflect.Constructor<?> ci=In.getDeclaredConstructors()[0],co=Out.getDeclaredConstructors()[0];ci.setAccessible(true);co.setAccessible(true);Object in=ci.newInstance(door,"123456",s);
  Set<java.net.Socket> open=java.util.concurrent.ConcurrentHashMap.newKeySet();boolean[] cut={false};
  Object w=java.lang.reflect.Proxy.newProxyInstance(cl,new Class[]{way},(p,m,a)->{if(cut[0]&&Math.random()<.3)throw new java.net.ConnectException();java.net.Socket x=new java.net.Socket(door.getInetAddress(),door.getLocalPort());open.add(x);return x;}),src=java.lang.reflect.Proxy.newProxyInstance(cl,new Class[]{source},(p,m,a)->java.nio.channels.FileChannel.open(from[(Integer)a[0]].toPath()));
  java.lang.reflect.Method run=method("Carry$Out","run");java.util.function.Function<String,Object> out=code->{try{for(Object i:items)((java.util.concurrent.atomic.AtomicLong)get(i,"done")).set(0);return co.newInstance(w,src,code,"أبي",items);}catch(Exception e){throw new RuntimeException(e);}};
  long t=System.nanoTime();Assert.assertEquals("kept",run.invoke(out.apply("123456")));System.out.println("== carry "+97*1000/Math.max(1,(System.nanoTime()-t)/1000000)+" MB/s");
  for(int i=0;i<5;i++)Assert.assertTrue(Arrays.equals(java.nio.file.Files.readAllBytes(from[i].toPath()),java.nio.file.Files.readAllBytes(to[i].toPath())));Assert.assertArrayEquals(new int[]{1,1,0},seen);
  cut[0]=true;Thread k=new Thread(()->{Random r=new Random();for(int i=0;i<25;i++)try{Thread.sleep(40+r.nextInt(80));for(java.net.Socket x:open)if(r.nextInt(3)>0){open.remove(x);x.close();}}catch(Exception e){}cut[0]=false;});k.start();
  Assert.assertEquals("kept",run.invoke(out.apply("123456")));for(int i=0;i<5;i++)Assert.assertTrue("after cuts "+i,Arrays.equals(java.nio.file.Files.readAllBytes(from[i].toPath()),java.nio.file.Files.readAllBytes(to[i].toPath())));Assert.assertEquals("asked once more only",2,seen[0]);Assert.assertEquals(2,seen[1]);cut[0]=false;k.join();
  say[0]="no";Assert.assertEquals("no",run.invoke(out.apply("123456")));
  Object bad=out.apply("999999");java.lang.reflect.Field f=Out.getDeclaredField("patience");f.setAccessible(true);f.set(bad,1_000_000_000L);String r=(String)run.invoke(bad);Assert.assertNotEquals("kept",r);Assert.assertEquals("never asked for a wrong number",3,seen[0]);
  say[0]=null;Object stop=out.apply("123456");Thread q=new Thread(()->{try{while(!(Boolean)get(stop,"accepted"))Thread.sleep(2);Thread.sleep(20);method("Carry$Out","stop").invoke(stop);}catch(Exception e){}});q.start();r=(String)run.invoke(stop);Assert.assertTrue(r,r.equals("stop")||r.equals("kept"));if(r.equals("stop")){Thread.sleep(600);Assert.assertEquals(1,seen[2]);}
  method("Carry$In","close").invoke(in);for(File x:dir.listFiles())x.delete();dir.delete();
 }
 /** The next of a list by itself, and a part again and again. */
 @Test public void following()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();play("close",new Class[0]);words(app);
  String e="{\"uri\":\"content://fake/%d\",\"name\":\"الدرس %d\",\"url\":\"https://youtu.be/abcdefghij%d\",\"list\":\"L\",\"place\":%d}";
  app.getSharedPreferences("local",0).edit().remove("places").putInt("mode",1).putString("archive","["+String.format(Locale.ROOT,e,4,3,4,2)+","+String.format(Locale.ROOT,e,3,2,3,1)+","+String.format(Locale.ROOT,e,1,1,1,0)+"]").commit();
  watch(app,3,"video/mp4","x",90000);watch(app,4,"video/mp4","x",90000);Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");
  org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,watch(app,1,"video/mp4","الدرس 1",90000)).setup();Activity a=c.get();idleFor(600);View r=a.getWindow().getDecorView();
  play("go",new Class[]{int.class},20000);idleFor(200);find(r,"كرّر جزءًا").performClick();idleFor(4000);Assert.assertNotNull(find(r,"من 0:2"));find(r,"من 0:2").performClick();idleFor(300);shot(a,"play_loop",false);
  for(int i=0;i<20;i++){idleFor(1000);int at=(Integer)play("at",new Class[0]);Assert.assertTrue("inside "+at,at>=19900&&at<25200);}
  // its end is pulled; three times, and then the film goes on
  View again=find(r,"يتكرر من 0:20");Assert.assertNotNull(again);java.lang.reflect.Method X=again.getClass().getDeclaredMethod("x",int.class);X.setAccessible(true);int b0=(Integer)get(null,"Play.b");float x0=(Float)X.invoke(again,b0),x1=(Float)X.invoke(again,b0+2000);
  touch(again,0,x0,40);touch(again,2,(x0+x1)/2,40);touch(again,2,x1,40);touch(again,1,x1,40);idleFor(300);Assert.assertEquals(b0+2000,(double)(Integer)get(null,"Play.b"),60);
  find(r,"3").performClick();idleFor(100);shot(a,"play_loop3",false);Assert.assertEquals(3,app.getSharedPreferences("local",0).getInt("times",9));play("go",new Class[]{int.class},20000);int back=0,was=0;
  for(int i=0;i<140&&(Integer)get(null,"Play.b")>0;i++){idleFor(200);int at=(Integer)play("at",new Class[0]);if(at<was)back++;was=at;}Assert.assertEquals(2,back);Assert.assertEquals(0,get(null,"Play.b"));Assert.assertEquals(true,play("playing",new Class[0]));idleFor(3000);Assert.assertTrue((Integer)play("at",new Class[0])>b0+2000);
  // held, a sign says its name and does nothing
  View ear=find(r,"متابعة الصوت فقط");touch(ear,0,5,5);Assert.assertTrue(ear.performLongClick());idle();android.widget.PopupWindow pop=Shadows.shadowOf(app).getLatestPopupWindow();Assert.assertTrue(pop.isShowing());Assert.assertNotNull(find(pop.getContentView(),"متابعة الصوت فقط"));touch(ear,3,5,5);idle();Assert.assertFalse(pop.isShowing());Assert.assertEquals(false,get(get(null,"Play.now"),"heard"));
  app.getSharedPreferences("local",0).edit().remove("times").commit();play("go",new Class[]{int.class},20000);idleFor(200);find(r,"كرّر جزءًا").performClick();idleFor(4000);find(r,"من 0:2").performClick();idleFor(300);find(r,"يتكرر 0:2").performClick();idleFor(8000);Assert.assertTrue((Integer)play("at",new Class[0])>25200);
  play("go",new Class[]{int.class},88000);idleFor(3500);shot(a,"play_next",false);Assert.assertNotNull(find(r,"التالي بعد"));Assert.assertNotNull(find(r,"الدرس 2"));idleFor(6000);
  Assert.assertEquals("content://fake/3",get(get(null,"Play.now"),"uri").toString());Assert.assertNotNull(find(a.getWindow().getDecorView(),"الدرس 2"));Assert.assertNull(find(a.getWindow().getDecorView(),"التالي بعد"));Assert.assertEquals(true,play("playing",new Class[0]));
  // the screen is off: no waiting
  c.pause().stop();idle();play("go",new Class[]{int.class},88000);idleFor(3500);Assert.assertEquals("content://fake/4",get(get(null,"Play.now"),"uri").toString());Assert.assertEquals(true,play("playing",new Class[0]));
  c.restart().start().resume();idle();Assert.assertNotNull(find(a.getWindow().getDecorView(),"الدرس 3"));play("go",new Class[]{int.class},88000);idleFor(9000);Assert.assertEquals("the last one stays",false,play("playing",new Class[0]));
  a.finish();c.pause().stop().destroy();
 }
 @Test public void sending()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();
  app.getSharedPreferences("local",0).edit().putInt("mode",1).putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"شرح درس الكسور للصف الرابع\",\"url\":\"https://youtu.be/abcdefghijk\",\"size\":45678901,\"length\":725},{\"uri\":\"content://fake/2\",\"name\":\"سورة الملك\",\"url\":\"\",\"size\":9678901,\"length\":820}]").commit();
  Shadows.shadowOf(app).grantPermissions("android.permission.NEARBY_WIFI_DEVICES","android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_ADVERTISE","android.permission.BLUETOOTH_CONNECT","android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION");app.getSystemService(android.net.wifi.WifiManager.class).setWifiEnabled(true);
  Activity m=open(1,1f);call(m,"select",int.class,1);wait(m,"شرح درس");find(m.getWindow().getDecorView(),"خيارات شرح").performClick();idle();View d=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();find(d,"مشاركة").performClick();idle();shot(m,"send_share",true);find(org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView(),"إرسال إلى").performClick();idle();
  Intent i=Shadows.shadowOf(m).getNextStartedActivity();while(i!=null&&(i.getComponent()==null||!i.getComponent().getClassName().endsWith("Send")))i=Shadows.shadowOf(m).getNextStartedActivity();Assert.assertNotNull(i);
  Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Send");Activity a=Robolectric.buildActivity(W,i).setup().get();View r=a.getWindow().getDecorView();for(int k=0;k<60&&find(r,"أرسل")==null&&find(r,"اختر ما")==null;k++){Thread.sleep(50);idle();}idleFor(200);shot(a,"send_pick",false);
  View g=find(r,"أرسل ملفًا");Assert.assertNotNull(g);
  java.lang.reflect.Method draw=method("Send","draw");java.lang.reflect.Field pk=W.getDeclaredField("picking");pk.setAccessible(true);pk.set(a,false);method("Near","seek").invoke(null,app);idle();Assert.assertEquals(1,get(null,"Near.state"));
  for(String[] n:new String[][]{{"111111","جوال أمي"},{"222222","Galaxy Tab A9"},{"333333","جوال خالد"}})method("Near","meet").invoke(null,n[0],n[1],null,0);idle();idleFor(400);shot(a,"send_find",false);Assert.assertNotNull(find(r,"أرسل إلى جوال خالد"));
  List<Object> l=new ArrayList<>();l.add(item("Near$Thing","رحلة الشتاء إلى وادي رم","video/mp4",50331648,50331648));l.add(item("Near$Thing","شرح درس الكسور للصف الرابع","video/mp4",100663296,68451041));
  set("Near","items",l);set("Near","other","جوال خالد");set("Near","speed",65011712L);set("Near","freq",5180);set("Near","home",0);set("Near","slow",false);set("Near","state",5);draw.invoke(a);idleFor(100);shot(a,"send_run",false);Assert.assertNotNull(find(r,"62"));Assert.assertNotNull(find(r,"اتصال مباشر  ·  5 جيجا"));set("Near","home",2437);set("Near","slow",true);method("Send","numbers").invoke(a);idleFor(100);shot(a,"send_slow",false);Assert.assertNotNull(find(r,"اتصال مباشر"));for(int[] q:new int[][]{{0,5180},{2437,2437},{5180,5180},{-1,0}})System.out.println("== way "+String.join(" | ",(String[])method("Near","way",3).invoke(null,q[0],q[1],true)));
  set("Near","took",2600L);set("Near","state",6);draw.invoke(a);idle();shot(a,"send_done",false);set("Near","state",7);set("Near","why","لم أصل إلى الجوال الآخر. تأكد أنه في صفحة «استلام» وأن الواي فاي مفتوح فيهما.");draw.invoke(a);idle();shot(a,"send_fail",false);set("Near","state",0);a.finish();
  RuntimeEnvironment.setFontScale(1f);app.getSharedPreferences("local",0).edit().putInt("mode",2).commit();
  a=Robolectric.buildActivity(W,new Intent(app,W).setAction("get")).setup().get();idle();Assert.assertEquals(2,get(null,"Near.state"));shot(a,"send_wait",false);
  set("Near","items",l);set("Near","other","جوال أبي");set("Near","state",4);draw.invoke(a);idle();shot(a,"send_ask",false);set("Near","state",2);method("Near","end").invoke(null);a.finish();
 }
 /** Anything of the phone goes: pictures, files, apps; an app in several parts becomes one file and is taken apart again. */
 @Test public void anything()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();File dir=java.nio.file.Files.createTempDirectory("apps").toFile();
  app.getSharedPreferences("local",0).edit().putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"شرح درس الكسور للصف الرابع\",\"url\":\"https://youtu.be/abcdefghijk\",\"size\":45678901,\"length\":725}]").commit();
  // names: the kind says the ending, what is not known keeps it
  Object map=Shadows.shadowOf(android.webkit.MimeTypeMap.getSingleton());for(String[] m:new String[][]{{"jpg","image/jpeg"},{"jpeg","image/jpeg"},{"pdf","application/pdf"},{"apk","application/vnd.android.package-archive"},{"mp4","video/mp4"}})Shadows.shadowOf(android.webkit.MimeTypeMap.getSingleton()).addExtensionMimeTypeMapping(m[0],m[1]);
  for(String[] n:new String[][]{{"IMG 1.JPEG","image/jpeg","IMG 1","image/jpeg"},{"كتاب.v2.pdf",null,"كتاب.v2","application/pdf"},{"plan.gsp","application/octet-stream","plan.gsp","application/octet-stream"},{"لعبة.apk","application/octet-stream","لعبة","application/vnd.android.package-archive"},{"","video/mp4","فيديو","video/mp4"},{"بلا نهاية","application/pdf","بلا نهاية","application/pdf"}}){
   Object t=item("Near$Thing",n[0],n[1],1,0);set0(t,"type",n[1]);set0(t,"uri",android.net.Uri.parse("content://x/1"));method("Send","named").invoke(null,t);Assert.assertEquals(n[2],get(t,"name"));Assert.assertEquals(n[3],get(t,"type"));}
  // the apps of the phone, without those that came with it
  for(int i=0;i<5;i++){
   String[] name={"قارئ الكتب","خريطة المدينة","ألعاب الحساب","مفكرة","الكاميرا"};android.content.pm.PackageInfo p=new android.content.pm.PackageInfo();p.packageName="test.app"+i;android.content.pm.ApplicationInfo ai=p.applicationInfo=new android.content.pm.ApplicationInfo();ai.packageName=p.packageName;ai.nonLocalizedLabel=name[i];ai.name=name[i];ai.flags=i==4?1:0;
   File base=new File(dir,"base"+i+".apk");zip(base,"AndroidManifest.xml",new byte[3000000*(i+1)]);ai.sourceDir=ai.publicSourceDir=base.getPath();if(i==2){File sp=new File(dir,"split_arm64.apk");zip(sp,"lib/x.so",new byte[500000]);ai.splitSourceDirs=new String[]{sp.getPath()};}
   android.content.pm.ActivityInfo ac=new android.content.pm.ActivityInfo();ac.packageName=p.packageName;ac.name="Main";ac.applicationInfo=ai;p.activities=new android.content.pm.ActivityInfo[]{ac};Shadows.shadowOf(app.getPackageManager()).installPackage(p);
   android.content.pm.ResolveInfo ri=new android.content.pm.ResolveInfo();ri.activityInfo=ac;Shadows.shadowOf(app.getPackageManager()).addResolveInfoForIntent(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),ri);}
  List<?> mine=(List<?>)method("Apps","all").invoke(null,app);for(Object t:mine)System.out.println("== app "+get(t,"name")+" "+get(t,"pack"));Assert.assertEquals(5,mine.size());Object game=null;for(Object t:mine)if(String.valueOf(get(t,"name")).endsWith(".apks"))game=t;Assert.assertNotNull(game);
  method("Apps","join").invoke(null,app,game);File pack=new File(((android.net.Uri)get(game,"uri")).getPath());Assert.assertEquals(pack.length(),((Long)get(game,"size")).longValue());long when=pack.lastModified();pack.setLastModified(1000);method("Apps","join").invoke(null,app,game);Assert.assertEquals("not made twice",1000,pack.lastModified());
  Class<?> P=Class.forName("app.sahab.video.Apps$Part");for(File f:new File[]{pack,new File(dir,"base0.apk"),new File(dir,"junk")}){
   if(f.getName().equals("junk"))zip(f,"readme.txt",new byte[9]);Map<String,Long> got=new TreeMap<>();Object to=java.lang.reflect.Proxy.newProxyInstance(P.getClassLoader(),new Class[]{P},(x,m,a)->{got.put((String)a[0],(long)((InputStream)a[1]).readAllBytes().length);return null;});
   int n=(Integer)method("Apps","write").invoke(null,new FileInputStream(f),to);System.out.println("== app "+f.getName()+" "+n+" "+got);Assert.assertEquals(f==pack?2:f.getName().equals("junk")?0:1,n);Assert.assertEquals(n,got.size());if(f==pack)Assert.assertTrue(got.containsValue(new File(dir,"split_arm64.apk").length()));}
  Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Send");
  for(int mode=2;mode>0;mode--){app.getSharedPreferences("local",0).edit().putInt("mode",mode).commit();
   Activity m=open(mode,1f);call(m,"select",int.class,2);idleFor(400);shot(m,"any_move"+mode,false);find(m.getWindow().getDecorView(),"إرسال").performClick();idle();m.finish();
   Activity a=Robolectric.buildActivity(W,new Intent(app,W).setAction("send")).setup().get();View r=a.getWindow().getDecorView();for(int k=0;k<60&&find(r,"شرح درس")==null;k++){Thread.sleep(50);idle();}
   find(r,"إضافة تطبيقات").performClick();for(int k=0;k<60&&find(r,"مفكرة")==null;k++){Thread.sleep(50);idle();}Assert.assertNull(find(r,"الكاميرا"));find(r,"ألعاب الحساب").performClick();find(r,"مفكرة").performClick();idleFor(300);Assert.assertNotNull(find(r,"أضف تطبيقين"));shot(a,"any_apps"+mode,false);
   ((android.widget.EditText)find(r,android.widget.EditText.class)).setText("قارئ");idle();Assert.assertNull(find(r,"مفكرة"));find(r,"أضف تطبيقين").performClick();idle();
   find(r,"إضافة صور").performClick();Intent ask=Shadows.shadowOf(a).getNextStartedActivityForResult().intent;Assert.assertEquals("android.provider.action.PICK_IMAGES",ask.getAction());
   Intent back=new Intent();ClipData c=ClipData.newRawUri("",android.net.Uri.parse("content://fake/21"));c.addItem(new ClipData.Item(android.net.Uri.parse("content://fake/22")));c.addItem(new ClipData.Item(android.net.Uri.parse("content://app.sahab.video.updates/Sahab.apk")));back.setClipData(c);
   Shadows.shadowOf(a).receiveResult(ask,-1,back);for(int k=0;k<60&&((List<?>)get(a,"out")).size()<4;k++){Thread.sleep(50);idle();}Assert.assertEquals("its own files never go this way",4,((List<?>)get(a,"out")).size());idleFor(400);shot(a,"any_pick"+mode,false);Assert.assertNotNull(find(r,"أرسل 4 ملفات"));a.finish();idle();}
  // another app's «share»; a second address of the same file does not come twice, and a path into Sahab is refused
  Intent i=new Intent(Intent.ACTION_SEND_MULTIPLE).setClassName(app,W.getName()).setType("image/*");i.putParcelableArrayListExtra(Intent.EXTRA_STREAM,new ArrayList<>(Arrays.asList(android.net.Uri.parse("content://fake/21"),android.net.Uri.parse("content://fake/21"),android.net.Uri.parse("file:///data/data/app.sahab.video/shared_prefs/local.xml"))));
  Activity a=Robolectric.buildActivity(W,i).setup().get();for(int k=0;k<60&&((List<?>)get(a,"out")).isEmpty();k++){Thread.sleep(50);idle();}idleFor(300);Assert.assertEquals(1,((List<?>)get(a,"out")).size());Assert.assertEquals(1,((List<?>)method("Send","chosen").invoke(a)).size());a.finish();
  app.getSharedPreferences("local",0).edit().putInt("mode",1).commit();
 }
 static void zip(File f,String name,byte[] b)throws Exception{new Random(5).nextBytes(b);try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(new FileOutputStream(f))){z.putNextEntry(new java.util.zip.ZipEntry(name));z.write(b);z.closeEntry();}}
 static View find(View v,Class<?> c){if(c.isInstance(v)&&v.isShown())return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View x=find(((ViewGroup)v).getChildAt(i),c);if(x!=null)return x;}return null;}
 /** Each phone takes its own file of a version; the wrong one is told before Android refuses it without a word. */
 @Test public void kinds()throws Exception{
  String both="{\"versionCode\":28,\"url\":\"https://a/Sahab.apk\",\"sha256\":\"aa\",\"url32\":\"https://a/Sahab-32.apk\",\"sha256_32\":\"bb\"}";
  org.json.JSONObject w=(org.json.JSONObject)method("Engine","mine").invoke(null,new org.json.JSONObject(both),true),n=(org.json.JSONObject)method("Engine","mine").invoke(null,new org.json.JSONObject(both),false);
  Assert.assertEquals("https://a/Sahab.apk aa",w.getString("url")+" "+w.getString("sha256"));Assert.assertEquals("https://a/Sahab-32.apk bb",n.getString("url")+" "+n.getString("sha256"));
  Assert.assertNull(method("Engine","mine").invoke(null,new org.json.JSONObject("{\"url\":\"https://a/Sahab.apk\"}"),false));
  java.lang.reflect.Method f=method("Apps","fits");String[] old={"armeabi-v7a","armeabi"},now={"arm64-v8a","armeabi-v7a","armeabi"};
  Assert.assertFalse((Boolean)f.invoke(null,new HashSet<>(Arrays.asList("arm64-v8a")),old));Assert.assertTrue((Boolean)f.invoke(null,new HashSet<>(Arrays.asList("armeabi-v7a")),now));Assert.assertTrue((Boolean)f.invoke(null,new HashSet<>(),old));
  File x=File.createTempFile("app",".apk");zip(x,"lib/arm64-v8a/libq.so",new byte[9]);try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(x)){Assert.assertEquals(new HashSet<>(Arrays.asList("arm64-v8a")),method("Apps","kinds").invoke(null,z));}
  Class<? extends Activity> A=(Class<? extends Activity>)Class.forName("app.sahab.video.Apps");Activity a=Robolectric.buildActivity(A,new Intent(RuntimeEnvironment.getApplication(),A).putExtra("name","سحاب")).setup().get();
  method("Apps","unfit").invoke(a,true);idleFor(400);shot(a,"unfit",true);a.finish();
 }
 /** Links are counted once, by their first end; what is not the app's doing is left out. */
 @Test public void tally()throws Exception{
  Application app=RuntimeEnvironment.getApplication();app.getSharedPreferences("local",0).edit().remove("tally").putInt("mode",1).commit();java.lang.reflect.Method n=method("Tally","count"),site=method("Tally","site");
  for(String[] u:new String[][]{{"https://youtu.be/a","youtube.com"},{"https://m.youtube.com/watch?v=1","youtube.com"},{"https://vt.tiktok.com/x/","tiktok.com"},{"https://www.bbc.co.uk/a","bbc.co.uk"},{"https://x.com/a","twitter.com"},{"http://192.168.1.4/a","192.168.1.4"},{"nothing",""}})Assert.assertEquals(u[1],site.invoke(null,u[0]));
  Activity m=open(1,1f);call(m,"select",int.class,3);idle();View r=m.getWindow().getDecorView();Assert.assertNotNull(find(r,"لم يبدأ"));find(r,"نجاح الروابط، ").performClick();idle();Assert.assertNotNull(find(dialog(),"يبدأ العدّ"));m.finish();
  String[] sites={"https://youtu.be/a","https://vt.tiktok.com/x","https://soundcloud.com/a","https://www.instagram.com/reel/1"};int[][] many={{14,1},{6,0},{3,0},{2,2}};
  for(int i=0;i<4;i++){for(int k=0;k<many[i][0];k++)n.invoke(null,app,sites[i],null,"");for(int k=0;k<many[i][1];k++)n.invoke(null,app,sites[i],i==3?"login":"other","HTTP Error 403");}
  for(String k:new String[]{"net","gone","drm","live","space"})n.invoke(null,app,sites[0],k,"x");
  for(int mode=2;mode>0;mode--){m=open(mode,1f);call(m,"select",int.class,3);idle();r=m.getWindow().getDecorView();Assert.assertNotNull(find(r,"25 من 28"));shot(m,"tally_set"+mode,false);find(r,"نجاح الروابط، 25").performClick();idleFor(300);Assert.assertNotNull(find(dialog(),"89%"));shot(m,"tally"+mode,true);if(mode>1)m.finish();}
  find(dialog(),"أبلغنا").performClick();Intent i=Shadows.shadowOf(m).getNextStartedActivity();String s=android.net.Uri.decode(i.getDataString());System.out.println("== mail "+s.replace("\n"," / "));Assert.assertTrue(s.contains("instagram.com: 2 من 4")&&!s.contains("soundcloud"));
  find(dialog(),"عدّ جديد").performClick();idle();Assert.assertNotNull(find(m.getWindow().getDecorView(),"لم يبدأ"));m.finish();
 }
 /** A renewed engine that does not start is put aside, and the link is saved by the one inside the app. */
 @Test public void broken()throws Exception{
  Application app=RuntimeEnvironment.getApplication();File bin=java.nio.file.Files.createTempDirectory("bin").toFile(),py=new File(bin,"libpython.so");
  java.nio.file.Files.write(py.toPath(),"#!/bin/sh\ncase \"$1\" in *engine-*) echo Traceback; exit 1;; esac\necho 'RESULT {\"title\":\"right\"}'\n".getBytes());py.setExecutable(true);app.getApplicationInfo().nativeLibraryDir=bin.getPath();
  long v=2099010101L;File d=new File(app.getFilesDir(),"engine-"+v);d.mkdirs();new File(d,"engine.py").createNewFile();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().putLong("engine",v).commit();
  Assert.assertEquals(v,method("Engine","version").invoke(null,app));Assert.assertEquals("2099.01.01-1",method("Engine","versionName").invoke(null,app));
  Object j=job("RUN","x",0,"","");Object o=method("Engine","run").invoke(null,app,j,new File(app.getCacheDir(),"b"),1);Assert.assertEquals("right",((org.json.JSONObject)o).getString("title"));Assert.assertEquals(v,p.getLong("bad",0));Assert.assertNotEquals(v,method("Engine","version").invoke(null,app));p.edit().remove("bad").commit();
 }
 /** When the first home is gone the second one answers; when both are, the first refusal is told. */
 @Test public void fresh()throws Exception{ // one notification for a new version, and its touch opens the update
  jobs().clear();Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().clear().putBoolean("asked",true).commit();NotificationManager nm=app.getSystemService(NotificationManager.class);
  Class<?> f=Class.forName("app.sahab.video.Fresh");java.lang.reflect.Method tell=f.getDeclaredMethod("tell",Context.class,org.json.JSONObject.class);tell.setAccessible(true);
  Activity a=open(1,1f);android.app.job.JobScheduler s=app.getSystemService(android.app.job.JobScheduler.class);android.app.job.JobInfo i=s.getPendingJob(6);Assert.assertNotNull(i);Assert.assertTrue(i.isPersisted()&&i.isPeriodic());
  String said="{\"versionCode\":99,\"versionName\":\"9.9\",\"notes\":\"تحسينات في السرعة.\",\"url\":\"https://e.com/a.apk\",\"sha256\":\"00\"}";org.json.JSONObject j=new org.json.JSONObject(said);
  set("visible",true);tell.invoke(null,app,j);Assert.assertEquals(0,nm.getActiveNotifications().length);
  set("visible",false);tell.invoke(null,app,new org.json.JSONObject("{\"versionCode\":0,\"versionName\":\"1\"}"));Assert.assertEquals(0,nm.getActiveNotifications().length);
  tell.invoke(null,app,j);Assert.assertEquals(1,nm.getActiveNotifications().length);Notification n=nm.getActiveNotifications()[0].getNotification();Assert.assertEquals("يتوفر سحاب 9.9",String.valueOf(n.extras.get("android.title")));
  nm.cancelAll();tell.invoke(null,app,j);Assert.assertEquals(0,nm.getActiveNotifications().length);
  p.edit().putString("update",said).commit();Intent in=Shadows.shadowOf(n.contentIntent).getSavedIntent();call(a,"receive",Intent.class,in);call(a,"sync",null,null);idle();Assert.assertNotNull(find(a.getWindow().getDecorView(),"سحاب 9.9 متاح"));shot(a,"fresh_set",false);
  find(a.getWindow().getDecorView(),"إشعار عند توفر").performClick();idle();
  if(p.getInt("tell",1)==1)((View)find(a.getWindow().getDecorView(),"إشعار عند توفر").getParent()).performClick();idle();
  Assert.assertEquals(0,p.getInt("tell",1));Assert.assertNull(s.getPendingJob(6));p.edit().remove("told").commit();tell.invoke(null,app,j);Assert.assertEquals(0,nm.getActiveNotifications().length);
 }
 static org.json.JSONArray films(int from,int to)throws Exception{String[] n={"كعك العيد بالسمسم","مربى المشمش بلا سكر","وصفة خبز الطابون في البيت","أسرار العجين الطري","شوربة العدس في عشر دقائق","مقلوبة الباذنجان","خبز الصاج"};org.json.JSONArray a=new org.json.JSONArray();for(int i=from;i>=to;i--)a.put(new org.json.JSONObject().put("url","https://www.youtube.com/watch?v="+String.format(Locale.ROOT,"%011d",i)).put("item",0).put("title",n[i%7]).put("length",120+i*37).put("pic",""));return a;}
 @Test public void follow()throws Exception{ // a channel is followed; what comes later is new, is chosen, told once, or saved by itself
  Class<?> k=Class.forName("app.sahab.video.Follow");java.lang.reflect.Method learn=null,look=null,save=null,tell=null;for(java.lang.reflect.Method m:k.getDeclaredMethods()){m.setAccessible(true);if(m.getName().equals("learn"))learn=m;if(m.getName().equals("save"))save=m;if(m.getName().equals("tell"))tell=m;}
  Robolectric.setupContentProvider(Fake.class,"fake");
  for(int mode=1;mode<3;mode++){
   Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().clear().putBoolean("asked",true).commit();jobs().clear();java.lang.reflect.Field all=field(k,"all");all.setAccessible(true);all.set(null,null);
   Object j=job("ASK","مطبخ أم خالد - Videos",0,"","");set0(j,"url","https://www.youtube.com/@kitchen/videos");set0(j,"length",0L);set0(j,"choice",films(9,1));jobs().add(j);
   Activity a=open(mode,1f);View r=a.getWindow().getDecorView();shot(a,"follow_card"+mode,false);View f=find(r,"تابِع القناة");Assert.assertNotNull(f);f.performClick();idle();
   Assert.assertNotNull(find(r,"تتابعها"));List<?> l=(List<?>)get(null,"Follow.all");Assert.assertEquals(1,l.size());Object one=l.get(0);Assert.assertEquals("مطبخ أم خالد",get(one,"title"));Assert.assertNotNull(find(r,"لا جديد"));
   // the next day: two more, one of them the person has saved already
   p.edit().putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"x\",\"url\":\"https://youtu.be/00000000010\",\"time\":1}]").commit();
   learn.invoke(null,app,one,films(12,1),System.currentTimeMillis());Set<?> fresh=(Set<?>)get(one,"fresh");Assert.assertEquals(2,fresh.size());List<?> items=(List<?>)get(one,"items");Assert.assertEquals(12,items.size());Assert.assertTrue(items.get(0).toString().contains("00000000012"));
   learn.invoke(null,app,one,films(12,1),System.currentTimeMillis());Assert.assertEquals(2,((Set<?>)get(one,"fresh")).size()); // still two
   learn.invoke(null,app,one,new org.json.JSONArray(),1L);Assert.assertEquals(12,((List<?>)get(one,"items")).size()); // a page that failed takes nothing away
   get0("Follow","keep",app);all.set(null,null);call(a,"sync",null,null);idle();l=(List<?>)get0("Follow","all",app);one=l.get(0);Assert.assertEquals(2,((Set<?>)get(one,"fresh")).size()); // kept over a restart
   jobs().clear();call(a,"sync",null,null);idle();Assert.assertNotNull(find(r,"مقطعان جديدان"));shot(a,"follow_home"+mode,false);
   NotificationManager nm=app.getSystemService(NotificationManager.class);Map<Object,Integer> m=new LinkedHashMap<>();m.put(one,2);set("visible",false);tell.invoke(null,app,m);Assert.assertEquals(1,nm.getActiveNotifications().length);Assert.assertEquals("مطبخ أم خالد: مقطعان",String.valueOf(nm.getActiveNotifications()[0].getNotification().extras.get("android.text")));
   Intent go=Shadows.shadowOf(nm.getActiveNotifications()[0].getNotification().contentIntent).getSavedIntent();call(a,"receive",Intent.class,go);Assert.assertTrue(Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName().endsWith(".Mine"));nm.cancelAll();
   for(int i=0;i<2;i++){Object x=job("ASK",i==0?"تلاوات الحرم":"دروس الرياضيات للصف الرابع",0,"","");set0(x,"url","https://www.youtube.com/playlist?list=PL"+i);set0(x,"choice",films(40+i,38));Assert.assertEquals(true,get1("Follow","add",app,x));}
   Activity b=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Mine")).setup().get();idle();View q=b.getWindow().getDecorView();shot(b,"follow_mine"+mode,false);Assert.assertNotNull(find(q,"افحص الآن"));
   find(q,"خيارات مطبخ").performClick();idle();shot(b,"follow_menu"+mode,true);org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
   ((View)find(q,"مطبخ أم خالد").getParent().getParent()).performClick();idle();q=b.getWindow().getDecorView();Assert.assertNotNull(find(q,"تحميل المختار  ·  2"));shot(b,"follow_one"+mode,false);
   if(mode==1){b.onBackPressed();Assert.assertEquals(0,((Set<?>)get(one,"fresh")).size());Assert.assertFalse(b.isFinishing());}
   else{find(q,"تحميل المختار").performClick();idle();Assert.assertEquals(2,jobs().size());Assert.assertEquals("مطبخ أم خالد",get(jobs().get(0),"listed"));Assert.assertTrue(b.isFinishing());jobs().clear();
    // by itself: on Wi-Fi only, quietly
    learn.invoke(null,app,one,films(14,1),2L);set0(one,"auto",true);android.net.ConnectivityManager cm=app.getSystemService(android.net.ConnectivityManager.class);android.net.NetworkCapabilities can=org.robolectric.shadows.ShadowNetworkCapabilities.newInstance();Shadows.shadowOf(can).addCapability(12);Shadows.shadowOf(can).addTransportType(0);Shadows.shadowOf(cm).setNetworkCapabilities(cm.getActiveNetwork(),can);
    Assert.assertEquals(false,save.invoke(null,app));Assert.assertEquals(0,jobs().size());Shadows.shadowOf(can).addTransportType(1);Assert.assertEquals(true,save.invoke(null,app));Assert.assertEquals(2,jobs().size());Assert.assertEquals(true,get(jobs().get(0),"quiet"));Assert.assertEquals(0,((Set<?>)get(one,"fresh")).size());
    jobs().clear();for(int i=0;i<30;i++){Object x=job("ASK","قناة "+i,0,"","");set0(x,"url","https://www.youtube.com/@c"+i+"/videos");set0(x,"choice",films(5,1));get1("Follow","add",app,x);}Assert.assertEquals(20,((List<?>)get0("Follow","all",app)).size());}
   // songs of an album and parts of a page are not followed
   Object x=job("ASK","ألبوم",0,"","");set0(x,"url","https://a.bandcamp.com/album/x");set0(x,"choice",films(3,1));Assert.assertEquals(false,((java.lang.reflect.Method)method("Follow","can")).invoke(null,x));
   all.set(null,null);p.edit().clear().commit();jobs().clear();
  }
 }
 static Object get0(String c,String m,Object a)throws Exception{for(java.lang.reflect.Method x:Class.forName("app.sahab.video."+c).getDeclaredMethods())if(x.getName().equals(m)&&x.getParameterCount()==1&&x.getParameterTypes()[0]==Context.class){x.setAccessible(true);return x.invoke(null,a);}throw new Exception(m);}
 static Object get1(String c,String m,Object a,Object b)throws Exception{for(java.lang.reflect.Method x:Class.forName("app.sahab.video."+c).getDeclaredMethods())if(x.getName().equals(m)&&x.getParameterCount()==2){x.setAccessible(true);return x.invoke(null,a,b);}throw new Exception(m);}
 @Test public void waits()throws Exception{ // a site that hands its link out after a while: the page is opened, the person brings the link
  Object j=job("FAIL","كتاب الرياضيات",0,"",(String)method("Engine","why").invoke(null,"wait"));set0(j,"kind","wait");jobs().clear();jobs().add(j);RuntimeEnvironment.getApplication().getSharedPreferences("local",0).edit().putBoolean("asked",true).commit();
  Activity a=open(1,1f);View r=a.getWindow().getDecorView();shot(a,"waits",false);find(r,"افتح الصفحة").performClick();Intent i=Shadows.shadowOf(a).getNextStartedActivity();Assert.assertEquals(Intent.ACTION_VIEW,i.getAction());Assert.assertEquals(get(j,"url"),i.getDataString());jobs().clear();
 }
 /** How a repeated part looks: at night with a sound, large letters, the whole screen; and a sign that is held. */
 @Test public void repeating()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");words(app);
  for(int k=0;k<4;k++){
   play("close",new Class[0]);RuntimeEnvironment.setFontScale(k==1?2f:1f);app.getSharedPreferences("local",0).edit().remove("places").putInt("times",k==0?0:5).putInt("mode",k==0?2:1).commit();if(k==3)RuntimeEnvironment.setQualifiers("+land");
   org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,watch(app,k==0?2:1,k==0?"audio/mp4":"video/mp4",k==0?"سورة الملك":"الدرس 1",90000)).setup();Activity a=c.get();idleFor(600);View r=a.getWindow().getDecorView();
   if(k==2){View v=find(r,"متابعة الصوت فقط");v.performLongClick();idle();android.widget.PopupWindow pop=Shadows.shadowOf(app).getLatestPopupWindow();View f=pop.getContentView();System.out.println("== name "+f.getWidth()+"x"+f.getHeight());touch(v,1,5,5);}
   if(k>1){((java.lang.reflect.Method)method("Watch","full")).invoke(a,true);idleFor(300);}
   play("part",new Class[]{int.class,int.class},20000,24000);idleFor(900);shot(a,"repeat"+k,false);r=a.getWindow().getDecorView();Assert.assertNotNull(find(r,"يتكرر 0:20"));Assert.assertNotNull(find(r,"يتكرر من 0:20"));
   a.finish();c.pause().stop().destroy();
  }
  RuntimeEnvironment.setFontScale(1f);RuntimeEnvironment.setQualifiers("+port");play("close",new Class[0]);app.getSharedPreferences("local",0).edit().remove("times").putInt("mode",1).commit();
 }
 /** A film is watched while it comes: what is there is read, the rest is waited for, and the saved one goes on from the same place. */
 @Test public void early()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");play("close",new Class[0]);jobs().clear();app.getSharedPreferences("local",0).edit().remove("places").putInt("mode",1).putBoolean("asked",true).commit();
  Object j=job("RUN","رحلة الشتاء إلى وادي رم",40,"40 من 100 م.ب","");jobs().add(j);File dir=(File)method("Work","dir").invoke(null,app,j);dir.mkdirs();File part=new File(dir,"clip.mp4.part"),note=new File(dir,"clip.mp4.part.map");byte[] b=new byte[1000];for(int i=0;i<1000;i++)b[i]=(byte)i;java.nio.file.Files.write(part.toPath(),b);
  java.nio.file.Files.write(note.toPath(),"{\"size\":1000,\"parts\":[[0,300,300],[300,600,400],[600,900,600],[900,1000,1000]]}".getBytes());
  Activity m=open(1,1f);Assert.assertNull(find(m.getWindow().getDecorView(),"شاهد الآن"));set0(j,"early",new org.json.JSONObject().put("part","clip.mp4.part").put("size",1000));set0(j,"since",-9999L);call(m,"sync",null,null);idle();shot(m,"early_card",false);
  org.robolectric.shadows.ShadowMediaPlayer.setMediaInfoProvider(d->new org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(100000,0));
  find(m.getWindow().getDecorView(),"شاهد الآن").performClick();Intent to=Shadows.shadowOf(m).getNextStartedActivity();Assert.assertEquals("sahab",to.getData().getScheme());set("running",true);
  org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Watch"),to).setup();Activity a=c.get();idleFor(700);View r=a.getWindow().getDecorView();Assert.assertEquals(true,play("playing",new Class[0]));Assert.assertNotNull(find(r,"يُعرض ما نزل منه"));shot(a,"early",false);
  play("go",new Class[]{int.class},90000);idleFor(200);int at=(Integer)play("at",new Class[0]);Assert.assertTrue("not further than what is there: "+at,at>36000&&at<38500);
  android.media.MediaDataSource e=(android.media.MediaDataSource)get(null,"Early.now");byte[] o=new byte[500];Assert.assertEquals(400,e.readAt(0,o,0,500));Assert.assertEquals((byte)399,o[399]);Assert.assertEquals(100,e.readAt(900,o,0,500));Assert.assertEquals(-1,e.readAt(1000,o,0,5));
  int[] got={0};Thread t=new Thread(()->{try{got[0]=e.readAt(400,o,0,50);}catch(Exception x){got[0]=-9;}});t.start();Thread.sleep(300);Assert.assertEquals(0,got[0]);
  java.nio.file.Files.write(note.toPath(),"{\"size\":1000,\"parts\":[[0,300,300],[300,600,450],[600,900,600],[900,1000,1000]]}".getBytes());note.setLastModified(5000);t.join(2000);Assert.assertEquals(50,got[0]);Assert.assertEquals((byte)400,o[0]);
  // saved: the same page, the same place, the saved film
  Thread w=new Thread(()->{try{got[0]=e.readAt(700,o,0,50);}catch(Exception x){got[0]=-9;}});w.start();Thread.sleep(150);at=(Integer)play("at",new Class[0]);
  set0(j,"uri",android.net.Uri.parse("content://fake/7"));set0(j,"type","video/mp4");set0(j,"state",get(null,"Work.DONE"));get0n("Work","changed");idleFor(800);w.join(2000);Assert.assertFalse(w.isAlive());
  Assert.assertEquals("content://fake/7",get(get(null,"Play.now"),"uri").toString());int then=(Integer)play("at",new Class[0]);Assert.assertTrue(at+" "+then,then>=at&&then<at+1500);Assert.assertEquals(true,play("playing",new Class[0]));Assert.assertNull(find(a.getWindow().getDecorView(),"يُعرض ما نزل منه"));Assert.assertNull(get(null,"Early.now"));
  a.finish();c.pause().stop().destroy();org.robolectric.shadows.ShadowMediaPlayer.setMediaInfoProvider(d->null);play("close",new Class[0]);set("running",false);jobs().clear();for(File x:dir.listFiles())x.delete();
 }
 static void get0n(String c,String m)throws Exception{java.lang.reflect.Method x=Class.forName("app.sahab.video."+c).getDeclaredMethod(m);x.setAccessible(true);x.invoke(null);}
 /** The page of help: a question opens, the search finds answers and signs, a failure goes to its own answer. */
 /** Every page and window that rolls has the app's own thin bar, never the grey one of Android. */
 static int bars(View v){int n=0;if(v instanceof android.widget.ScrollView||v instanceof android.widget.ListView){android.graphics.drawable.Drawable d=v.getVerticalScrollbarThumbDrawable();Assert.assertTrue(String.valueOf(d),d!=null&&d.getClass().getSimpleName().equals("Grip"));Assert.assertEquals(View.SCROLLBAR_POSITION_LEFT,v.getVerticalScrollbarPosition());v.setScrollbarFadingEnabled(false);n++;}
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)n+=bars(((ViewGroup)v).getChildAt(i));return n;}
 @Test public void bar()throws Exception{
  Application app=RuntimeEnvironment.getApplication();jobs().clear();
  for(int k=1;k<3;k++){
   app.getSharedPreferences("local",0).edit().putInt("mode",k).putBoolean("asked",true).commit();
   for(String n:"Help Mine Space Send".split(" ")){Activity a=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video."+n)).setup().get();idleFor(400);int c=bars(a.getWindow().getDecorView());if(!n.equals("Send"))Assert.assertTrue(n,c>0);idleFor(200);if(n.equals("Help")){((View)get(a,"roll")).scrollTo(0,500);shot(a,"bar_help"+k,false);}a.finish();}
   Activity m=open(k,1f);Assert.assertTrue(bars(m.getWindow().getDecorView())>0);shot(m,"bar_main"+k,false);
   m.finish();
  }
 }
 @Test public void help()throws Exception{
  Application app=RuntimeEnvironment.getApplication();jobs().clear();app.getSharedPreferences("local",0).edit().remove("named").putBoolean("asked",true).commit();Class<? extends Activity> H=(Class<? extends Activity>)Class.forName("app.sahab.video.Help");
  for(int k=0;k<3;k++){
   RuntimeEnvironment.setFontScale(k==2?2f:1f);app.getSharedPreferences("local",0).edit().putInt("mode",k==1?2:1).commit();Activity a=Robolectric.buildActivity(H).setup().get();idleFor(300);View r=a.getWindow().getDecorView();shot(a,"help"+k,false);
   Assert.assertNull(find(r,"في الأرشيف داخل"));find(r,"أين تُحفظ").performClick();idleFor(600);Assert.assertNotNull(find(r,"في الأرشيف داخل"));shot(a,"help_open"+k,false);
   find(r,"رموز المشغّل").performClick();idleFor(900);Assert.assertNull(find(r,"في الأرشيف داخل"));Assert.assertNotNull(find(r,"شاشة خارجية"));shot(a,"help_signs"+k,false);
   android.widget.EditText e=(android.widget.EditText)get(a,"find");e.setText("كلمه السر");idleFor(300);Assert.assertNotNull(find(r,"لا. تكتبها في صفحة"));Assert.assertNull(find(r,"ماذا يفعل سحاب؟"));shot(a,"help_find"+k,false);
   e.setText("لقطة");idleFor(300);Assert.assertNotNull(find(r,"حفظ لقطة"));e.setText("زرافة");idleFor(300);Assert.assertNotNull(find(r,"لا جواب هنا عن «زرافة»"));a.onBackPressed();idleFor(300);Assert.assertFalse(a.isFinishing());Assert.assertNotNull(find(r,"ماذا يفعل سحاب؟"));a.finish();
  }
  RuntimeEnvironment.setFontScale(1f);
  // every failure that has an answer has it here, and every place that is opened exists
  Set<String> keys=new HashSet<>();for(String[] q:(String[][])get(null,"Help.ASKED")){Assert.assertTrue(q[0],keys.add(q[0]));Assert.assertTrue(q.length==3||q.length==5);if(q.length==5)Assert.assertTrue(q[4],q[4].matches("page[0-3]|new|space"));}
  for(String k:"net space login gone geo live drm words files link other wait mute edit bad lost".split(" ")){String to=(String)method("Help","of").invoke(null,k);if(to!=null)Assert.assertTrue(k,keys.contains(to));}
  jobs().add(job("FAIL","درس الكسور",0,"","الفيديو خاص أو يتطلب تسجيل الدخول."));Activity m=open(1,1f);View r=m.getWindow().getDecorView();shot(m,"help_why",false);find(r,"لماذا؟ وماذا أفعل؟").performClick();Intent to=Shadows.shadowOf(m).getNextStartedActivity();Assert.assertEquals("login",to.getStringExtra("at"));
  Activity a=Robolectric.buildActivity(H,to).setup().get();idleFor(900);Assert.assertNotNull(find(a.getWindow().getDecorView(),"لأن صاحب الفيديو"));shot(a,"help_login",false);a.finish();
  call(m,"select",int.class,3);idleFor(400);shot(m,"help_set",false);find(r,"المساعدة").getParent();((View)find(r,"المساعدة").getParent().getParent()).performClick();Assert.assertTrue(Shadows.shadowOf(m).getNextStartedActivity().getComponent().getClassName().endsWith(".Help"));jobs().clear();m.finish();
  // the player says once that a sign can say its name
  Robolectric.setupContentProvider(Fake.class,"fake");play("close",new Class[0]);org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Watch"),watch(app,1,"video/mp4","الدرس 1",90000)).setup();Activity w=c.get();idleFor(600);View v=w.getWindow().getDecorView();Assert.assertNotNull(find(v,"اضغط مطوّلًا على"));shot(w,"help_hint",false);find(v,"فهمت").performClick();idle();Assert.assertNull(find(v,"اضغط مطوّلًا على"));Assert.assertTrue(app.getSharedPreferences("local",0).getBoolean("named",false));w.finish();c.pause().stop().destroy();play("close",new Class[0]);
 }
 @Test public void quietly()throws Exception{ // the daily job works through the list without a notification of its own, and leaves nothing running
  Application app=RuntimeEnvironment.getApplication();app.getSharedPreferences("local",0).edit().clear().commit();jobs().clear();set("visible",false);set("running",false);Object j=job("WAIT","كعك العيد",0,"","");set0(j,"quiet",true);jobs().add(j);
  Service w=(Service)Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Work")).create().get();Assert.assertNotNull(w.onBind(new Intent()));Assert.assertEquals(true,get(null,"Work.running"));
  for(int i=0;i<200&&(Boolean)get(null,"Work.running");i++){Thread.sleep(50);Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));}
  Assert.assertEquals(false,get(null,"Work.running"));Assert.assertEquals(false,get(null,"Work.quietly"));Assert.assertNotEquals(get(null,"Work.WAIT"),get(j,"state"));Assert.assertEquals(0,app.getSystemService(NotificationManager.class).getActiveNotifications().length);w.onUnbind(new Intent());jobs().clear();
 }
 @Test public void addresses()throws Exception{ // the short address of a «share» button, and what is asked for the name
  Class<?> k=Class.forName("app.sahab.video.Peek");for(String[] x:new String[][]{{"https://vt.tiktok.com/ZSabc/","true"},{"https://www.tiktok.com/t/ZTabc/","true"},{"https://pin.it/abc","true"},{"https://www.reddit.com/r/aww/s/AbC","true"},{"https://www.tiktok.com/@a/video/1","false"},{"https://youtu.be/abc","false"},{"https://nottiktok.com/t/x","false"}}){java.lang.reflect.Method m=k.getDeclaredMethod("brief",String.class);m.setAccessible(true);Assert.assertEquals(x[0],x[1],String.valueOf(m.invoke(null,x[0])));}
  java.lang.reflect.Method c=k.getDeclaredMethod("clean",String.class),n=k.getDeclaredMethod("namer",String.class);c.setAccessible(true);n.setAccessible(true);
  Assert.assertEquals("https://www.tiktok.com/@a/video/1",c.invoke(null,"https://www.tiktok.com/@a/video/1?_t=x&_r=1"));Assert.assertEquals("https://www.youtube.com/watch?v=abc",c.invoke(null,"https://www.youtube.com/watch?v=abc"));
  Assert.assertEquals("https://www.tiktok.com/oembed?url=https%3A%2F%2Fwww.tiktok.com%2F%40a%2Fvideo%2F1",n.invoke(null,"https://www.tiktok.com/@a/video/1"));Assert.assertNull(n.invoke(null,"https://e.com/a"));
 }
 @Test public void counted()throws Exception{ // a phone is counted once a day, once a month, once ever; not at all when it is switched off
  List<String> asked=Collections.synchronizedList(new ArrayList<>());java.net.ServerSocket h=new java.net.ServerSocket(0,9,java.net.InetAddress.getLoopbackAddress());boolean[] shut={true};
  Thread t=new Thread(()->{try{while(true)try(java.net.Socket c=h.accept()){BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));String l=r.readLine();while(!r.readLine().isEmpty());asked.add(l);c.getOutputStream().write((shut[0]?"HTTP/1.1 404 N\r\nContent-Length: 0\r\nConnection: close\r\n\r\n":"HTTP/1.1 200 OK\r\nContent-Length: 1\r\nConnection: close\r\n\r\n1").getBytes());}}catch(Exception e){}});t.setDaemon(true);t.start();
  Application app=RuntimeEnvironment.getApplication();SharedPreferences p=app.getSharedPreferences("local",0);p.edit().clear().putInt("count",0).commit();Class<?> k=Class.forName("app.sahab.video.Count");java.lang.reflect.Field f=field(k,"home");f.setAccessible(true);Object was=f.get(null);f.set(null,"http://127.0.0.1:"+h.getLocalPort()+"/");
  java.lang.reflect.Method me=k.getDeclaredMethod("me",Context.class);me.setAccessible(true);
  android.net.ConnectivityManager cm=app.getSystemService(android.net.ConnectivityManager.class);android.net.NetworkCapabilities can=org.robolectric.shadows.ShadowNetworkCapabilities.newInstance();for(int x:new int[]{12,16})Shadows.shadowOf(can).addCapability(x);Shadows.shadowOf(cm).setNetworkCapabilities(cm.getActiveNetwork(),can);
  try{
   me.invoke(null,app);Thread.sleep(400);Assert.assertEquals(0,asked.size());p.edit().remove("count").commit();
   me.invoke(null,app);Thread.sleep(600);Assert.assertEquals(1,asked.size());Assert.assertEquals("",p.getString("count-day",""));asked.clear();shut[0]=false; // not there: again the next time
   me.invoke(null,app);Thread.sleep(900);Assert.assertEquals(asked.toString(),3,asked.size());me.invoke(null,app);Thread.sleep(400);Assert.assertEquals(3,asked.size());
   p.edit().putString("count-day","2020-01-01").commit();me.invoke(null,app);Thread.sleep(600);Assert.assertEquals(4,asked.size());Assert.assertTrue(asked.get(3).startsWith("GET /day.txt"));
  }finally{f.set(null,was);h.close();}
 }
 @Test public void homes()throws Exception{
  java.net.ServerSocket h=new java.net.ServerSocket(0,9,java.net.InetAddress.getLoopbackAddress());Thread t=new Thread(()->{try{while(true)try(java.net.Socket c=h.accept()){BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));String q=r.readLine(),l;while((l=r.readLine())!=null&&!l.isEmpty());String b=q!=null&&q.contains("/b/sahab.json")?"{\"versionCode\":99}":"";c.getOutputStream().write(("HTTP/1.1 "+(b.isEmpty()?"404 No":"200 OK")+"\r\nContent-Length: "+b.length()+"\r\nConnection: close\r\n\r\n"+b).getBytes());}}catch(IOException e){}});t.setDaemon(true);t.start();
  String at="http://127.0.0.1:"+h.getLocalPort();String[] two={at+"/a/",at+"/b/"};java.lang.reflect.Method m=method("Engine","fetch");int[] w={0};
  Assert.assertEquals("{\"versionCode\":99}",new String((byte[])m.invoke(null,two,"sahab.json",1000,w)));Assert.assertEquals(1,w[0]);w[0]=0;m.invoke(null,new String[]{at+"/b/",at+"/a/"},"sahab.json",1000,w);Assert.assertEquals(0,w[0]);
  try{m.invoke(null,two,"none",1000,new int[1]);Assert.fail();}catch(java.lang.reflect.InvocationTargetException e){Assert.assertTrue(e.getCause() instanceof FileNotFoundException);}
  for(String f:new String[]{"VERSION","ENGINE"})for(String u:(String[])get(null,"Engine."+f))Assert.assertTrue(u,u.startsWith("https://")&&u.endsWith("/"));h.close();
 }
 @Test public void licences()throws Exception{
  for(int mode=2;mode>0;mode--){RuntimeEnvironment.getApplication().getSharedPreferences("local",0).edit().putInt("mode",mode).commit();Activity m=open(mode,1f);method("Main","licences").invoke(m);idleFor(500);shot(m,"licences"+mode,true);View d=dialog();Assert.assertNotNull(find(d,"yt-dlp"));find(d,"GPL-3").performClick();idleFor(300);Assert.assertTrue(((String)method("Main","text").invoke(m,"licences/GPL-3.txt")).contains("GNU GENERAL PUBLIC LICENSE"));shot(m,"gpl"+mode,true);m.finish();}
 }
 @Test public void reading()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");words(app);app.getSharedPreferences("local",0).edit().putInt("mode",1).putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"شرح\",\"url\":\"https://youtu.be/abcdefghijk\"}]").commit();
  Class<? extends Activity> R=(Class<? extends Activity>)Class.forName("app.sahab.video.Read");Intent i=watch(app,1,"video/mp4","شرح درس الكسور للصف الرابع",725000);
  Activity a=Robolectric.buildActivity(R,i).setup().get();idle();shot(a,"play_read",false);View r=a.getWindow().getDecorView();Assert.assertNotNull(find(r,"شغّل الفيديو مع النص"));
  find(r,"بحث في النص").performClick();idle();((android.widget.EditText)get(a,"find")).setText("ربعين");idle();shot(a,"play_find",false);
  jobs().clear();Object j=job("ASK","شرح درس الكسور للصف الرابع",0,"","");org.json.JSONArray l=new org.json.JSONArray();for(String[] x:new String[][]{{"ar","العربية",""},{"en","الإنجليزية",""},{"ar-orig","العربية","1"}})l.put(new org.json.JSONObject().put("words",true).put("lang",x[0]).put("title",x[1]).put("auto",!x[2].isEmpty()));
  java.lang.reflect.Field f=j.getClass().getDeclaredField("choice");f.setAccessible(true);f.set(j,l);jobs().add(j);app.getSharedPreferences("local",0).edit().putInt("kind",2).putBoolean("asked",true).commit();
  Activity b=open(1,1f);shot(b,"play_ask",false);View q=b.getWindow().getDecorView();find(q,"الإنجليزية").performClick();find(q,"ملف ترجمة").performClick();idle();
  f=j.getClass().getDeclaredField("lang");f.setAccessible(true);Assert.assertEquals("en",f.get(j));f=j.getClass().getDeclaredField("form");f.setAccessible(true);Assert.assertEquals("srt",f.get(j));jobs().clear();app.getSharedPreferences("local",0).edit().putInt("kind",0).commit();
 }
 @Test public void head()throws Exception{ // the word and the look button do not move between the pages
  Activity a=open(1,1f);View m=(View)get(a,"mark");int[] was=null,t=null;
  for(int n:new int[]{1,2,1,0}){call(a,"select",int.class,n);idleFor(500);int[] p=new int[2],q=new int[2];m.getLocationOnScreen(p);find(a.getWindow().getDecorView(),"تفعيل الوضع").getLocationOnScreen(q);
   if(n>0){if(was!=null)Assert.assertArrayEquals(was,p);was=p;}if(t!=null)Assert.assertArrayEquals(t,q);t=q;System.out.println("== head "+n+" "+Arrays.toString(p)+Arrays.toString(q));}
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
  Assert.assertNotNull(find(box,"حمّل 11 مقطعًا"));find(box,"1  ·  ").performClick();idle();find(box,"حمّل 10 مقاطع").performClick();idle();
  Assert.assertEquals(10,jobs().size());Assert.assertNotNull(find(root,"و8 مقاطع في الانتظار"));shot(v,"up_long",false);
  set("loaded",false);jobs().clear();Object ctx=v;java.lang.reflect.Method m=Class.forName("app.sahab.video.Work").getDeclaredMethod("load",android.content.Context.class);m.setAccessible(true);m.invoke(null,ctx);Assert.assertEquals(10,jobs().size());
  jobs().clear();
 }
 static org.json.JSONObject saved(int id,String name,String more)throws Exception{org.json.JSONObject o=new org.json.JSONObject(more);return o.put("uri","content://fake/"+id).put("name",name).put("size",48000000L+id*9000000L).put("length",id==2?820:725).put("time",System.currentTimeMillis()-id*30*3600000L);}
 static void shelf(Application app)throws Exception{
  Robolectric.setupContentProvider(Fake.class,"fake");jobs().clear();play("close",new Class[0]);((Set<?>)get(null,"Archive.hidden")).clear();long now=System.currentTimeMillis();
  org.json.JSONArray a=new org.json.JSONArray();
  a.put(saved(14,"محاضرة الشتاء","{}")).put(saved(12,"سورة الكهف","{\"group\":\"تلاوات\"}")).put(saved(2,"سورة الملك","{\"group\":\"تلاوات\"}"));
  String[] t={"ما الكسر؟","الكسور المتساوية","جمع الكسور","طرح الكسور"};for(int i=3;i>=0;i--)a.put(saved(4+i,t[i],"{\"list\":\"https://e.com/L\",\"listed\":\"دورة الكسور\",\"place\":"+i+",\"url\":\""+(i==0?"https://youtu.be/abcdefghijk":"https://e.com/"+i)+"\"}"));
  a.put(saved(3,"وصفة خبز الطابون في البيت","{}")).put(saved(1,"رحلة الشتاء إلى وادي رم","{}"));words(app);
  app.getSharedPreferences("local",0).edit().putInt("kind",0).putBoolean("asked",true).putString("archive",a.toString()).putString("places","{\"content://fake/4\":[725000,725000,"+now+",1],\"content://fake/5\":[720000,725000],\"content://fake/6\":[383000,725000,"+now+",0],\"content://fake/14\":[725000,725000,"+(now-12*86400000L)+",1]}").commit();
 }
 static org.json.JSONObject entry(Activity a,int id)throws Exception{org.json.JSONArray x=new org.json.JSONArray(a.getSharedPreferences("local",0).getString("archive","[]"));for(int i=0;i<x.length();i++)if(x.getJSONObject(i).getString("uri").endsWith("/"+id))return x.getJSONObject(i);return null;}
 @Test public void library()throws Exception{
  Application app=RuntimeEnvironment.getApplication();for(int mode=2;mode>0;mode--){
  String n=mode==2?"lib_n_":"lib_";shelf(app);Activity a=open(mode,1f);View r=a.getWindow().getDecorView();call(a,"select",int.class,1);wait(a,"رحلة");shot(a,n+"all",false);
  // a list is a group by itself, in its own order, and says where to go on
  find(r,"دورة الكسور").performClick();idle();Assert.assertNull(find(r,"رحلة"));Assert.assertNotNull(find(r,"4 مقاطع"));Assert.assertNotNull(find(r,"أكمل المقطع 3"));Assert.assertNotNull(find(r,"1  ·  ما الكسر"));shot(a,n+"group",false);
  a.onBackPressed();idle();Assert.assertNotNull(find(r,"رحلة"));
  // several at once: the card stays the same size
  View c=(View)find(r,"تشغيل رحلة");int h=c.getHeight();c.performLongClick();idle();Assert.assertNotNull(find(r,"اخترت 1"));Assert.assertEquals(h,c.getHeight());
  ((View)find(r,"وصفة")).performClick();idle();Assert.assertNotNull(find(r,"اخترت 2"));shot(a,n+"pick",false);
  find(r,"مجموعة").performClick();idle();shot(a,n+"into",true);View d=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();find(d,"تلاوات").performClick();idle();wait(a,"أُضيفت");
  Assert.assertNull(find(r,"اخترت"));Assert.assertEquals("تلاوات",entry(a,1).getString("group"));find(r,"تراجع").performClick();idle();Assert.assertEquals("",entry(a,1).getString("group"));wait(a,"رحلة");
  // search
  find(r,"بحث في الأرشيف").performClick();idle();android.widget.EditText e=(android.widget.EditText)get(a,"find");e.setText("سوره");for(int i=0;i<20&&find(r,"في الأسماء")==null;i++){Thread.sleep(30);idle();}Assert.assertNotNull(find(r,"سورة الملك"));Assert.assertNull(find(r,"رحلة"));
  e.setText("النّصف");for(int i=0;i<30&&find(r,"داخل الكلام")==null;i++){Thread.sleep(30);idle();}shot(a,n+"find",false);View hit=find(r,"ما الكسر؟،");Assert.assertNotNull(hit);
  Shadows.shadowOf(a).clearNextStartedActivities();hit.performClick();Intent go=Shadows.shadowOf(a).getNextStartedActivity();Assert.assertEquals(14000,go.getIntExtra("at",0));
  e.setText("لا شيء هنا");for(int i=0;i<30&&find(r,"لا شيء فيه")==null;i++){Thread.sleep(30);idle();}Assert.assertNotNull(find(r,"لا شيء فيه"));a.onBackPressed();idle();Assert.assertNotNull(find(r,"رحلة"));
  // deleting two, and back
  int was=Fake.deleted;find(r,"تشغيل رحلة").performLongClick();idle();((View)find(r,"وصفة")).performClick();find(r,"حذف").performClick();idle();Assert.assertNull(find(r,"رحلة"));Assert.assertNotNull(find(r,"حُذف ملفان"));find(r,"تراجع").performClick();idle();Assert.assertNotNull(find(r,"رحلة"));Assert.assertEquals(was,Fake.deleted);
  // the page of space
  Activity s=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Space")).setup().get();wait(s,"محاضرة");View q=s.getWindow().getDecorView();Assert.assertNotNull(find(q,"أنهيته ولم"));shot(s,n+"space0",false);find(q,"محاضرة").performClick();idle();shot(s,n+"space",false);
  Assert.assertNotNull(find(q,"احذف ملفًا"));find(q,"احذف ملفًا").performClick();idle();Assert.assertNull(find(q,"محاضرة"));for(int i=0;i<40&&entry(a,14)!=null;i++){Thread.sleep(50);idleFor(2000);}Assert.assertNull(entry(a,14));Assert.assertEquals(was+1,Fake.deleted);s.finish();a.finish();}
  shelf(app);Activity b=open(1,2f);call(b,"select",int.class,1);wait(b,"رحلة");shot(b,"lib_big",false);find(b.getWindow().getDecorView(),"تشغيل رحلة").performLongClick();idle();shot(b,"lib_big_pick",false);RuntimeEnvironment.setFontScale(1f);b.finish();
 }
 /** A short list opens in its own card; the files of a page are asked for by kind; a shared link asks what is wanted. */
 @Test public void wanted()throws Exception{
  jobs().clear();Application app=RuntimeEnvironment.getApplication();app.getSharedPreferences("local",0).edit().putBoolean("asked",true).putInt("kind",0).putString("archive","[]").commit();
  Map<String,Bitmap> pics=(Map<String,Bitmap>)get(null,"Look.pictures");int[] col={0xff2f6b57,0xff3a5f8f,0xff8a5a34};Object j=job("ASK","ذاكر معي - Study with me",0,"","");org.json.JSONArray l=new org.json.JSONArray();
  for(int i=0;i<3;i++){Bitmap b=Bitmap.createBitmap(160,90,Bitmap.Config.ARGB_8888);b.eraseColor(col[i]);pics.put("https://p/"+i,b);l.put(new org.json.JSONObject().put("url","https://e.com/"+i).put("title","ذاكر معي ساعتين "+(i+1)).put("length",7200).put("pic","https://p/"+i));}
  java.lang.reflect.Field f=field(j.getClass(),"choice");f.setAccessible(true);f.set(j,l);jobs().add(j);Activity a=open(2,1f);View r=a.getWindow().getDecorView();shot(a,"want_short",false);
  find(r,"2  ·  ").performClick();idle();Assert.assertNotNull(find(r,"حمّل مقطعين"));call(a,"sync",null,null);Assert.assertNotNull(find(r,"حمّل مقطعين"));find(r,"حمّل مقطعين").performClick();idle();Assert.assertEquals(2,jobs().size());Assert.assertEquals("ذاكر معي - Study with me",get(jobs().get(0),"listed"));
  for(int mode=2;mode>0;mode--){jobs().clear();j=job("ASK","أوراق عمل الصف الرابع",0,"","");set0(j,"q","files");l=new org.json.JSONArray();String[] t={"كتاب الطالب","دليل المعلم","ورقة عمل: الكسور"};
  for(int i=0;i<25;i++)l.put(new org.json.JSONObject().put("url","https://e.com/f"+i).put("title",i<12?t[i%3]+" "+(i/3+1):i<17?"خطة الأسبوع "+(i-11):i<19?"كشف العلامات":"صورة").put("url","https://e.com/"+(i<3?"book_text_"+i:"f"+i)+(i<12?".pdf":i<17?".docx":i<19?".xlsx":".png")).put("file",true).put("ext",i<12?"pdf":i<17?"docx":i<19?"xlsx":"png").put("pic",""));
  f.set(j,l);jobs().add(j);app.getSharedPreferences("local",0).edit().putInt("kind",3).commit();a=open(mode,1f);r=a.getWindow().getDecorView();shot(a,"want_files_"+mode,false);Assert.assertNotNull(find(r,"اختر ملفًا"));Assert.assertNotNull(find(r,"بقية الملفات  ·  19"));
  // one file by its name; then only one kind; then all of that kind
  find(r,"2  ·  دليل المعلم").performClick();idle();Assert.assertNotNull(find(r,"حمّل ملفًا واحدًا"));shot(a,"want_pdf_"+mode,false);find(r,"Excel").performClick();idle();Assert.assertNull(find(r,"2  ·  دليل المعلم"));Assert.assertNotNull(find(r,"18  ·  كشف العلامات"));Assert.assertNull(find(r,"بقية"));Assert.assertNotNull(find(r,"حمّل ملفًا واحدًا"));
  find(r,"PDF  12").performClick();idle();find(r,"حدّد الكل").performClick();idle();Assert.assertNotNull(find(r,"حمّل 12 ملفًا"));Assert.assertNotNull(find(r,"أزل التحديد"));
  find(r,"بقية الملفات").performClick();idle();shot(a,"want_choose_"+mode,true);org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();}
  find(r,"حمّل 12").performClick();idle();Assert.assertEquals(12,jobs().size());for(Object x:jobs())Assert.assertEquals(true,get(x,"file"));
  // shared
  jobs().clear();app.getSharedPreferences("local",0).edit().remove("now").commit();Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Share"),new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT,"https://youtu.be/abcdefghijk")).create();Intent to=Shadows.shadowOf(app).getNextStartedActivity();while(to!=null&&!to.getComponent().getClassName().endsWith(".Ask"))to=Shadows.shadowOf(app).getNextStartedActivity();Assert.assertNotNull("asked by default",to);Assert.assertEquals(0,jobs().size());Activity s=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Ask"),new Intent().putExtra("link","https://youtu.be/abcdefghijk")).setup().get();idle();shot(a,"want_share",true);
  find(org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView(),"صوت").performClick();idle();Assert.assertEquals("audio",get(jobs().get(0),"q"));Assert.assertTrue(s.isFinishing());jobs().clear();app.getSharedPreferences("local",0).edit().putInt("now",1).putInt("kind",0).commit();
 }
 /** The new files are really made, by the FFmpeg of this machine: how long, how large, how high, and that the words go along. */
 @Test(timeout=100000) public void smaller()throws Exception{
  Application app=RuntimeEnvironment.getApplication();File dir=java.nio.file.Files.createTempDirectory("edit").toFile(),bin=new File(dir,"bin"),in=new File(dir,"a b:c.mp4"),up=new File(dir,"up.mp4"),mp3=new File(dir,"s.mp3");bin.mkdirs();
  String tool=null;for(String p:System.getenv("PATH").split(":"))if(tool==null&&new File(p,"ffmpeg").exists())tool=new File(p,"ffmpeg").getPath();if(tool==null)return;java.nio.file.Files.createSymbolicLink(new File(bin,"libffmpeg.so").toPath(),java.nio.file.Paths.get(tool));
  exec(tool,"-y","-f","lavfi","-i","testsrc2=d=40:s=1280x720:r=50,noise=alls=12:allf=t","-f","lavfi","-i","sine=d=40","-c:v","libx264","-preset","ultrafast","-b:v","4M","-c:a","aac","-shortest",in.getPath());
  exec(tool,"-y","-f","lavfi","-i","testsrc2=d=5:s=360x640","-c:v","libx264","-preset","ultrafast",up.getPath());exec(tool,"-y","-f","lavfi","-i","sine=d=60","-b:a","192k",mp3.getPath());words(app);
  Object[][] all={ // file, from, to, limit, seconds, short side, kind
   {in,0,0,2500000L,40.0,480,"mp4"},{in,0,0,900000L,40.0,240,"mp4"},{in,10300,17800,0L,7.5,720,"mp4"},{in,10300,17800,1000000L,7.5,720,"mp4"},{up,0,0,300000L,5.0,360,"mp4"},{up,1000,3000,0L,2.0,360,"mp4"},{mp3,0,0,500000L,60.0,0,"m4a"},{mp3,5000,25000,0L,20.0,0,"mp3"}};
  java.lang.reflect.Method run=null;for(java.lang.reflect.Method m:Class.forName("app.sahab.video.Edit").getDeclaredMethods())if(m.getName().equals("run")&&m.getParameterCount()==5)run=m;run.setAccessible(true);java.lang.reflect.Method read=method("Edit","read");
  for(Object[] x:all){
   File f=(File)x[0];Robolectric.setupContentProvider(Real.class,"real");Real.file=f;Object j=job("RUN","x",0,"","");set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"from",x[1]);set0(j,"to",x[2]);set0(j,"limit",x[3]);
   long t=System.nanoTime();File out;try{out=(File)run.invoke(null,app,j,new File(dir,"work"),dir,bin.getPath());}catch(java.lang.reflect.InvocationTargetException e){throw new AssertionError(Arrays.toString(x),e.getCause());}
   Object i=read.invoke(null,exec(tool,"-i",out.getPath()));System.out.println("== edit "+f.getName()+" "+x[1]+"-"+x[2]+" limit "+x[3]+" -> "+out.getName()+" "+out.length()+" "+get(i,"seconds")+"s "+get(i,"w")+"x"+get(i,"h")+" "+get(i,"rate")+" "+(System.nanoTime()-t)/1000000+"ms "+get(j,"type"));
   Assert.assertTrue(out.getName().endsWith((String)x[6]));if((Long)x[3]>0){Assert.assertTrue(out.length()<=(Long)x[3]);Assert.assertTrue("room is used",out.length()>(Long)x[3]*.45||(Integer)x[2]>0||f==up);}
   Assert.assertEquals((Double)x[4],(Double)get(i,"seconds"),.2);Assert.assertEquals((int)(Integer)x[5],Math.min((Integer)get(i,"w"),(Integer)get(i,"h")));if(f==up)Assert.assertTrue((Integer)get(i,"h")>(Integer)get(i,"w"));
  }
  for(File f:new File[]{in,up}){Object j=job("RUN","x",0,"","");Real.file=f;set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"limit",-1L);
   try{File out=(File)run.invoke(null,app,j,new File(dir,"work"),dir,bin.getPath());Object i=read.invoke(null,exec(tool,"-i",out.getPath()));Assert.assertEquals("clip.m4a",out.getName());Assert.assertEquals("",get(i,"picture"));Assert.assertEquals(40.0,(Double)get(i,"seconds"),.2);Assert.assertEquals("audio/mp4",get(j,"type"));Assert.assertTrue(f==in);}
   catch(java.lang.reflect.InvocationTargetException e){Assert.assertTrue(f==up);Assert.assertEquals("mute",e.getCause().getMessage());}}
  Object j=job("RUN","x",0,"","");Real.file=in;set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"limit",200000L);try{run.invoke(null,app,j,new File(dir,"work"),dir,bin.getPath());Assert.fail();}catch(java.lang.reflect.InvocationTargetException e){Assert.assertEquals("Fail",e.getCause().getClass().getSimpleName());}
  method("Words","part").invoke(null,app,"https://youtu.be/abcdefghijk",0,"content://real/9",10000,20000);Object w=method("Words","get").invoke(null,app,"content://real/9",0);int[] at=(int[])get(w,"from"),to=(int[])get(w,"to");Assert.assertEquals(500,at[0]);Assert.assertEquals(4000,at[1]);Assert.assertTrue(to[to.length-1]<=10000);
  for(File x:new File[]{in,up,mp3})x.delete();
 }
 /** A file that its site refuses to the engine is asked for by Android itself: the cookies go along, but not to another site. */
 @Test(timeout=60000) public void straight()throws Exception{
  java.net.ServerSocket s=new java.net.ServerSocket(0,9,java.net.InetAddress.getByName("127.0.0.1"));String at="http://127.0.0.1:"+s.getLocalPort(),other="http://localhost:"+s.getLocalPort();List<String> seen=Collections.synchronizedList(new ArrayList<>());
  Thread serve=new Thread(()->{while(true)try(java.net.Socket x=s.accept()){
   BufferedReader r=new BufferedReader(new InputStreamReader(x.getInputStream()));String p=r.readLine().split(" ")[1],k=null,f=null,l;while((l=r.readLine())!=null&&!l.isEmpty()){if(l.startsWith("Cookie: "))k=l.substring(8);if(l.startsWith("Referer: "))f=l.substring(9);}seen.add(p+" "+k+" "+f);
   int n=p.equals("/film")?400000:p.equals("/page")?2:0;String h=p.equals("/go")?"302 Found\r\nLocation: "+other+"/film":p.equals("/film")?"200 OK\r\nContent-Type: video/mp4":p.equals("/page")?"200 OK\r\nContent-Type: text/html":"403 No";
   OutputStream o=x.getOutputStream();o.write(("HTTP/1.1 "+h+"\r\nConnection: close\r\nContent-Length: "+n+"\r\n\r\n").getBytes());o.write(new byte[n]);o.flush();
  }catch(IOException e){if(s.isClosed())return;}});serve.setDaemon(true);serve.start();
  File dir=java.nio.file.Files.createTempDirectory("direct").toFile();java.lang.reflect.Method run=method("Engine","direct");
  for(String p:new String[]{"/go","/film","/page","/no"}){
   Object j=job("RUN","x",0,"","");org.json.JSONObject d=new org.json.JSONObject().put("url",at+p).put("ext","mp4").put("title","T").put("headers",new org.json.JSONObject().put("Cookie","a=1").put("Referer","https://x.example/"));
   try{Object r=run.invoke(null,j,dir,d,dir,"");Assert.assertTrue(p,p.equals("/go")||p.equals("/film"));Assert.assertEquals("{\"title\":\"T\"}",r.toString());Assert.assertEquals(400000,new File(dir,"clip.mp4").length());Assert.assertEquals(90,get(j,"percent"));}
   catch(java.lang.reflect.InvocationTargetException e){Assert.assertTrue(p+e.getCause(),p.equals("/page")||p.equals("/no"));Assert.assertEquals("other",e.getCause().getMessage());System.out.println("== straight "+p+" "+get(e.getCause(),"said"));}
  }
  s.close();System.out.println("== straight "+seen);Assert.assertEquals("/film null https://x.example/",seen.get(1));Assert.assertEquals("/film a=1 https://x.example/",seen.get(2));
 }
 static String exec(String... a)throws Exception{java.lang.Process p=new ProcessBuilder(a).redirectErrorStream(true).redirectInput(new File("/dev/null")).start();String s=new String(p.getInputStream().readAllBytes(),"UTF-8");p.waitFor();return s;}
 public static class Real extends ContentProvider{
  static File file;public boolean onCreate(){return true;}public String getType(android.net.Uri u){return "video/mp4";}
  public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){android.database.MatrixCursor m=new android.database.MatrixCursor(a);m.addRow(new Object[]{file.getPath()});return m;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){return null;}public int delete(android.net.Uri u,String a,String[] b){return 0;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 0;}
 }
 /** Where a film is cut into a series, and what stays of it without some parts. */
 @Test public void series()throws Exception{
  java.lang.reflect.Method split=method("Edit","split"),left=method("Edit","rest");
  for(int each:new int[]{30000,60000,90000})for(int len:new int[]{5000,29000,31000,90000,91000,97500,725000,3600000}){
   List<int[]> at=new ArrayList<>();Random r=new Random(len);for(int t=0;t<len;t+=1500+r.nextInt(6000))at.add(new int[]{t,100*(1+r.nextInt(3))});
   for(List<int[]> l:Arrays.asList((List<int[]>)split.invoke(null,0,len,each,at),(List<int[]>)split.invoke(null,0,len,each,new ArrayList<int[]>()))){int z=0;for(int[] k:l){Assert.assertEquals(z,k[0]);Assert.assertTrue(k[1]-k[0]<=each-1000&&k[1]>k[0]);z=k[1];}Assert.assertEquals(len,z);int[] e=l.get(l.size()-1);if(l.size()>1)Assert.assertTrue(len+" "+each+" "+(e[1]-e[0]),e[1]-e[0]>=7000);}
  }
  // the end of a sentence wins over a line that is a little later
  List<int[]> k=(List<int[]>)split.invoke(null,0,100000,60000,Arrays.asList(new int[]{52000,300},new int[]{59000,100}));Assert.assertEquals(52000,k.get(0)[1]);
  k=(List<int[]>)left.invoke(null,Arrays.asList(new int[]{5000,7000},new int[]{0,1000},new int[]{6000,9000}),10000);Assert.assertEquals("1000-5000,9000-10000",text(k));
  Assert.assertEquals(0,((List<?>)left.invoke(null,Arrays.asList(new int[]{0,10000}),10000)).size());
 }
 static String text(List<int[]> l){StringBuilder b=new StringBuilder();for(int[] x:l)b.append(b.length()>0?",":"").append(x[0]).append('-').append(x[1]);return b.toString();}
 /** The real FFmpeg: parts taken out exactly, and a series cut where nothing is said. */
 @Test(timeout=100000) public void pieces()throws Exception{
  File d=java.nio.file.Files.createTempDirectory("pieces").toFile(),bin=new File(d,"bin"),home=new File(d,"home"),work=new File(d,"work");bin.mkdirs();home.mkdirs();
  String tool=null;for(String p:System.getenv("PATH").split(":"))if(tool==null&&new File(p,"ffmpeg").exists())tool=new File(p,"ffmpeg").getPath();if(tool==null)return;java.nio.file.Files.createSymbolicLink(new File(bin,"libffmpeg.so").toPath(),java.nio.file.Paths.get(tool));
  // 70 s: the light tells the second (odd or even), the sound is silent from 24 to 25 and from 51 to 52
  File film=new File(d,"film.mp4"),song=new File(d,"song.mp3");String[][] make={{"-f","lavfi","-i","color=black:s=321x181:r=25:d=70,geq=lum='16+3*floor(T)':cb=128:cr=128,format=yuv444p","-f","lavfi","-i","sine=440:d=70,volume='if(between(t,24,25)+between(t,51,52),0,0.5)':eval=frame","-c:v","libx264","-preset","ultrafast","-g","250","-c:a","aac",film.getPath()},{"-i",film.getPath(),"-vn",song.getPath()}};
  for(String[] m:make){List<String> a=new ArrayList<>(Arrays.asList(tool,"-y","-loglevel","error"));a.addAll(Arrays.asList(m));java.lang.Process p=new ProcessBuilder(a).redirectErrorStream(true).redirectOutput(new File(d,"log")).start();Assert.assertEquals(new String(java.nio.file.Files.readAllBytes(new File(d,"log").toPath())),0,p.waitFor());}
  Robolectric.setupContentProvider(Real.class,"real");Application app=RuntimeEnvironment.getApplication();java.lang.reflect.Constructor<?> mk=Class.forName("app.sahab.video.Edit$Maker").getDeclaredConstructors()[0];mk.setAccessible(true);
  for(File f:new File[]{film,song}){
   Object j=job("RUN","x",0,"","");set0(j,"q","edit");Real.file=f;set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"parts","10000-20000,40000-62500");
   Object m=mk.newInstance(app,j,work,home,bin.getPath());java.lang.reflect.Method one=m.getClass().getDeclaredMethod("one");one.setAccessible(true);File out=(File)one.invoke(m);File keep=new File(d,"out_"+f.getName()+"_"+out.getName());java.nio.file.Files.copy(out.toPath(),keep.toPath());
   String s=probe(tool,keep,f==film?new double[]{9.8,10.2,29.8,30.2}:null);System.out.println("== drop "+f.getName()+" "+s);Assert.assertTrue(s,s.contains("00:00:37.5"));if(f==film)Assert.assertTrue(s,s.endsWith("[9, 20, 39, 62]"));
  }
  Object j=job("RUN","x",0,"","");set0(j,"q","edit");Real.file=film;set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"each",30000);set0(j,"key","none");Object m=mk.newInstance(app,j,work,home,bin.getPath());java.lang.reflect.Method se=m.getClass().getDeclaredMethod("series");se.setAccessible(true);
  List<?> l=(List<?>)se.invoke(m);StringBuilder b=new StringBuilder();for(Object o:l)b.append((int)get(o,"from")).append('-').append((int)get(o,"to")).append(' ').append(probe(tool,(File)get(o,"file"),new double[]{.1})).append(" | ");System.out.println("== series "+b);Assert.assertEquals(3,l.size());Assert.assertEquals(24600,(int)get(l.get(0),"to"),500);Assert.assertEquals(51600,(int)get(l.get(1),"to"),500);
 }
 /** Its length, and which second of the first film stands at each of these moments. */
 static String probe(String tool,File f,double[] at)throws Exception{
  String said="";List<Integer> l=new ArrayList<>(); java.lang.Process p=new ProcessBuilder(tool,"-hide_banner","-i",f.getPath()).redirectErrorStream(true).start();said=new String(p.getInputStream().readAllBytes());java.util.regex.Matcher m=java.util.regex.Pattern.compile("Duration: ([\\d:.]+)").matcher(said);m.find();String r=m.group(1)+" "+f.length();
  if(at!=null)for(double t:at){p=new ProcessBuilder(tool,"-loglevel","error","-ss",""+t,"-i",f.getPath(),"-frames:v","1","-vf","scale=1:1,format=gray","-f","rawvideo","-").start();byte[] x=p.getInputStream().readAllBytes();l.add(x.length==0?-1:(int)Math.round((((x[0]&255)*219/255.0)+16)*219/255.0/3));}
  return r+" "+l;
 }
 /** The pieces go into the phone all or none, in their order, each with its own words. */
 @Test public void stored()throws Exception{
  Application app=RuntimeEnvironment.getApplication();shelf(app);Robolectric.setupContentProvider(Media.class,"media");Class<? extends Service> k=(Class<? extends Service>)Class.forName("app.sahab.video.Work");Service w=Robolectric.buildService(k).get();
  java.lang.reflect.Constructor<?> pk=Class.forName("app.sahab.video.Edit$Piece").getDeclaredConstructor();pk.setAccessible(true);java.lang.reflect.Method m=method("Work","series",3);
  for(int bad=1;bad>=0;bad--){
   Media.kept.clear();Media.bad=bad==1?2:-1;File d=java.nio.file.Files.createTempDirectory("st").toFile();List<Object> l=new ArrayList<>();
   for(int i=0;i<3;i++){Object p=pk.newInstance();File f=new File(d,i+"/clip.mp4");f.getParentFile().mkdirs();java.nio.file.Files.write(f.toPath(),new byte[1000*(i+1)]);set0(p,"file",f);set0(p,"from",250000+i*10000);set0(p,"to",260000+i*10000);l.add(p);}
   Object j=job("RUN","درس طويل جدًا",0,"","");set0(j,"q","edit");set0(j,"each",30000);set0(j,"type","video/mp4");set0(j,"key","https://youtu.be/abcdefghijk");int was=new org.json.JSONArray(app.getSharedPreferences("local",0).getString("archive","[]")).length();
   try{m.invoke(w,j,d,l);Assert.assertEquals(0,bad);}catch(java.lang.reflect.InvocationTargetException e){Assert.assertEquals(e.getCause().toString(),1,bad);}
   org.json.JSONArray a=new org.json.JSONArray(app.getSharedPreferences("local",0).getString("archive","[]"));
   if(bad==1){Assert.assertEquals(was,a.length());Assert.assertEquals("none is left behind",0,Media.kept.size());continue;}
   Assert.assertEquals(was+3,a.length());Assert.assertEquals(3,Media.kept.size());Assert.assertEquals(6000L,get(j,"size"));Assert.assertEquals("درس طويل جدًا",get(j,"title"));Assert.assertEquals(get(null,"Work.DONE"),get(j,"state"));Assert.assertFalse(d.exists());
   for(int i=0;i<3;i++){org.json.JSONObject o=a.getJSONObject(was+i);System.out.println("== stored "+o);Assert.assertEquals("درس طويل جدًا "+(i+1)+" من 3",o.getString("name"));Assert.assertEquals(i,o.getInt("place"));Assert.assertEquals(10,o.getInt("length"));if(i==0)Assert.assertNotNull(method("Words","get").invoke(null,app,o.getString("uri"),0));}
  }
 }
 public static class Media extends ContentProvider{
  static final Map<String,File> kept=new HashMap<>();static int bad=-1,n=100;public boolean onCreate(){return true;}public String getType(android.net.Uri u){return "video/mp4";}public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){return null;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){if(kept.size()==bad)return null;android.net.Uri r=ContentUris.withAppendedId(u,n++);try{kept.put(r.toString(),File.createTempFile("media","x"));}catch(IOException e){return null;}return r;}
  public int delete(android.net.Uri u,String a,String[] b){return kept.remove(u.toString())==null?0:1;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 1;}
  public android.os.ParcelFileDescriptor openFile(android.net.Uri u,String m)throws FileNotFoundException{return android.os.ParcelFileDescriptor.open(kept.get(u.toString()),android.os.ParcelFileDescriptor.parseMode(m));}
 }
 /** The three ways of the scissors: a part, the whole without some parts, a series. */
 @Test public void editor()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");
  for(int mode=2;mode>0;mode--){
   shelf(app);app.getSharedPreferences("local",0).edit().putInt("mode",mode).remove("each").commit();String n="ed"+mode+"_";
   org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,watch(app,4,"video/mp4","ما الكسر؟",725000).putExtra("cut",true)).setup();Activity v=c.get();idleFor(900);View q=v.getWindow().getDecorView();
   Object cut=get(v,"cutter");Assert.assertNotNull("opened from the archive",cut);play("go",new Class[]{int.class},256000);idleFor(300);shot(v,n+"part",false);
   find(q,"احذف أجزاء").performClick();idleFor(500);Assert.assertNull("nothing to save yet",find(q,"احفظ  ·"));shot(v,n+"drop0",false);
   set0(cut,"a",60000);set0(cut,"b",75000);find(q,"احذف هذا").performClick();idleFor(100);Assert.assertNotNull(find(q,"احفظ  ·  11:50"));int at=(Integer)play("at",new Class[0]);Assert.assertTrue(""+at,at>=57000&&at<60000);
   idleFor(5000);at=(Integer)play("at",new Class[0]);Assert.assertTrue("over the seam "+at,at>=75000&&at<80000);
   set0(cut,"a",300000);set0(cut,"b",330000);find(q,"احذف  ·").performClick();idleFor(200);Assert.assertNotNull(find(q,"احفظ  ·  11:20"));Assert.assertNotNull(find(q,"محذوف من 5:00"));shot(v,n+"drop",false);
   find(q,"محذوف من 5:00").performClick();idleFor(200);Assert.assertNotNull(find(q,"احفظ  ·  11:50"));find(q,"احفظ  ·  11:50").performClick();idleFor(200);Object j=jobs().get(0);Assert.assertEquals("60000-75000",get(j,"parts"));Assert.assertNull(get(v,"cutter"));
   method("Work","keep").invoke(null,app);jobs().clear();set("loaded",false);method("Work","load").invoke(null,app);j=jobs().get(0);Assert.assertEquals("60000-75000",get(j,"parts"));jobs().clear();
   find(q,"قص مقطع").performClick();idleFor(400);find(q,"قسّمه إلى").performClick();idleFor(500);cut=get(v,"cutter");Assert.assertEquals(725000,(int)get(cut,"b"));Assert.assertNotNull(find(q,"اصنع نحو 9 مقاطع"));shot(v,n+"series",false);
   find(q,"كل مقطع 30").performClick();idleFor(400);Assert.assertNotNull(find(q,"اصنع نحو 25 مقطعًا"));find(q,"كل مقطع 90").performClick();idleFor(300);find(q,"اصنع نحو 9").performClick();idleFor(200);j=jobs().get(0);Assert.assertEquals(90000,(int)get(j,"each"));Assert.assertEquals(725000,(int)get(j,"to"));
   set0(j,"state",get(null,"Work.DONE"));set0(j,"size",101300000L);set0(j,"uri",android.net.Uri.parse("content://fake/4"));List<android.net.Uri> u=(List<android.net.Uri>)get(j,"pieces");for(int i=0;i<9;i++)u.add(android.net.Uri.parse("content://fake/"+(4+i%3)));method("Watch","sync").invoke(v);idleFor(200);Assert.assertNotNull(find(q,"السلسلة جاهزة: 9 مقاطع"));v.finish();play("close",new Class[0]);
   Activity a=open(mode,1f);idle();View r=a.getWindow().getDecorView();Assert.assertNotNull(find(r,"✓ 9 مقاطع بالترتيب"));shot(a,n+"done",false);find(r,"شارك الكل").performClick();idle();find(dialog(),"مشاركة بتطبيق آخر").performClick();idle();Intent s=(Intent)Shadows.shadowOf(a).getNextStartedActivity().getParcelableExtra(Intent.EXTRA_INTENT);Assert.assertEquals(9,s.getParcelableArrayListExtra(Intent.EXTRA_STREAM).size());Assert.assertEquals("video/mp4",s.getType());a.finish();jobs().clear();
  }
  // large letters, and a sound, which has no series
  RuntimeEnvironment.setFontScale(1.6f);app.getSharedPreferences("local",0).edit().putInt("mode",1).commit();Activity v=Robolectric.buildActivity(W,watch(app,4,"video/mp4","ما الكسر؟",7250000).putExtra("cut",true)).setup().get();idleFor(900);View q=v.getWindow().getDecorView();find(q,"قسّمه إلى").performClick();idleFor(500);shot(v,"ed_big",false);v.finish();play("close",new Class[0]);RuntimeEnvironment.setFontScale(1f);
  v=Robolectric.buildActivity(W,watch(app,5,"audio/mpeg","تلاوة",300000).putExtra("cut",true)).setup().get();idleFor(900);q=v.getWindow().getDecorView();Assert.assertNotNull(find(q,"احذف أجزاء"));Assert.assertNull(find(q,"قسّمه إلى"));v.finish();play("close",new Class[0]);
 }
 @Test public void cutting()throws Exception{
  Application app=RuntimeEnvironment.getApplication();for(int mode=2;mode>0;mode--){shelf(app);Activity a=open(mode,1f);View r=a.getWindow().getDecorView();call(a,"select",int.class,1);wait(a,"محاضرة");String n="cut"+mode+"_";
  find(r,"خيارات محاضرة").performClick();idle();View d=dialog();Assert.assertNotNull(find(d,"تصغير للإرسال"));find(d,"مشاركة").performClick();idle();shot(a,n+"share",true);find(dialog(),"تصغير للإرسال").performClick();idle();shot(a,n+"shrink",true);
  find(dialog(),"50 م.ب").performClick();idle();Assert.assertNotNull(find(dialog(),"الصورة جيدة"));find(dialog(),"16 م.ب").performClick();idle();find(dialog(),"صغّره ثم شاركه").performClick();idle();Assert.assertEquals(1,jobs().size());Object j=jobs().get(0);Assert.assertEquals(16000000L,get(j,"limit"));Assert.assertEquals(true,get(j,"send"));
  set0(j,"state",get(null,"Work.RUN"));set0(j,"percent",46);set0(j,"line","يصغّر الملف  ·  بقي نحو 3 دقائق");call(a,"sync",null,null);idle();shot(a,n+"run",false);
  // kept over a restart
  set0(j,"state",get(null,"Work.WAIT"));method("Work","keep").invoke(null,app);jobs().clear();set("loaded",false);method("Work","load").invoke(null,app);j=jobs().get(0);Assert.assertEquals("content://fake/14",get(j,"src").toString());Assert.assertEquals(16000000L,get(j,"limit"));
  set0(j,"state",get(null,"Work.DONE"));set0(j,"size",15300000L);set0(j,"uri",android.net.Uri.parse("content://fake/14"));call(a,"sync",null,null);idle();shot(a,n+"done",a.hasWindowFocus());a.finish();jobs().clear();
  Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");org.robolectric.android.controller.ActivityController<? extends Activity> c=Robolectric.buildActivity(W,watch(app,4,"video/mp4","ما الكسر؟",725000)).setup();Activity v=c.get();idleFor(600);View q=v.getWindow().getDecorView();
  play("go",new Class[]{int.class},256000);idleFor(300);find(q,"قص مقطع").performClick();idleFor(400);Assert.assertNotNull(find(q,"من\n4:16"));Object cut=get(v,"cutter");int b=(Integer)get(cut,"b");Assert.assertEquals(286,b/1000);
  for(int i=0;i<40;i++){idleFor(1000);int at=(Integer)play("at",new Class[0]);Assert.assertTrue("inside "+at,at>=(Integer)get(cut,"a")-100&&at<b+1300);}
  View bar=(View)get(cut,"bar");Object x0=bar.getClass().getDeclaredMethod("x",int.class);((java.lang.reflect.Method)x0).setAccessible(true);float xb=(Float)((java.lang.reflect.Method)x0).invoke(bar,b);touch(bar,0,xb,30);for(int i=1;i<6;i++)touch(bar,2,xb+i*8,30);shot(v,n+"pull",false);touch(bar,1,xb+40,30);idleFor(200);Assert.assertTrue((Integer)get(cut,"b")<b-1000);
  int was=(Integer)get(cut,"a");find(q,"البداية أبعد").performClick();idleFor(100);Assert.assertEquals(was+500,get(cut,"a"));shot(v,n+"page",false);
  find(q,"احفظ المقطع").performClick();idleFor(200);Assert.assertNull(get(v,"cutter"));Assert.assertEquals(1,jobs().size());j=jobs().get(0);Assert.assertEquals(was+500,get(j,"from"));Assert.assertEquals("https://youtu.be/abcdefghijk",get(j,"key"));
  set0(j,"state",get(null,"Work.DONE"));set0(j,"uri",android.net.Uri.parse("content://fake/9"));method("Watch","sync").invoke(v);idleFor(100);Assert.assertNotNull(find(q,"حُفظ المقطع"));shot(v,n+"kept",false);jobs().clear();v.finish();play("close",new Class[0]);
  c=Robolectric.buildActivity(W,watch(app,2,"audio/mp4","سورة الملك",3600000).putExtra("url","")).setup();v=c.get();idleFor(600);q=v.getWindow().getDecorView();find(q,"قص مقطع").performClick();idleFor(300);shot(v,n+"sound",false);v.onBackPressed();idleFor(50);Assert.assertFalse(v.isFinishing());v.finish();play("close",new Class[0]);}
  RuntimeEnvironment.setFontScale(2f);Activity v=Robolectric.buildActivity((Class<? extends Activity>)Class.forName("app.sahab.video.Watch"),watch(app,4,"video/mp4","ما الكسر؟",725000)).setup().get();idleFor(600);find(v.getWindow().getDecorView(),"قص مقطع").performClick();idleFor(300);shot(v,"cut_big",false);RuntimeEnvironment.setFontScale(1f);v.finish();play("close",new Class[0]);
 }
 /** Two sounds in one link: a touch chooses, and the choice is kept over a restart. */
 @Test public void sounds()throws Exception{
  Application app=RuntimeEnvironment.getApplication();for(int mode=2;mode>0;mode--){shelf(app);Object j=job("ASK","لحظات من المباراة",132,"","");set0(j,"url","https://vt.tiktok.com/x/");set0(j,"q","audio");set0(j,"choice",new org.json.JSONArray("[{\"pick\":\"own\",\"title\":\"\"},{\"pick\":\"music\",\"title\":\"Sunny Day - The Band\"}]"));jobs().add(j);
   Activity a=open(mode,1f);View r=a.getWindow().getDecorView();Assert.assertNotNull(find(r,"فيه صوتان"));shot(a,"sound"+mode,false);find(r,"الموسيقى").performClick();idle();j=jobs().get(0);Assert.assertEquals("music",get(j,"pick"));Assert.assertNull(get(j,"choice"));Assert.assertEquals(0L,get(j,"length"));
   set0(j,"state",get(null,"Work.WAIT"));method("Work","keep").invoke(null,app);jobs().clear();set("loaded",false);method("Work","load").invoke(null,app);Assert.assertEquals("music",get(jobs().get(0),"pick"));jobs().clear();a.finish();}
 }
 static float pace(int ms)throws Exception{int a=(Integer)play("at",new Class[0]);long t=SystemClock.uptimeMillis();idleFor(ms);return ((Integer)play("at",new Class[0])-a)/(float)(SystemClock.uptimeMillis()-t);}
 /** Paused: what is here of it stays, also after the app was closed, and it goes on from there. */
 @Test public void telegram()throws Exception{
  Application app=RuntimeEnvironment.getApplication();java.lang.reflect.Method g=method("Engine","gram"),p=method("Engine","plain");
  String[][] all={{"https://t.me/c/2143119770/3595","tgc"},{"https://t.me/+AbCd","tgc"},{"https://telegram.me/joinchat/AbCd","tgc"},{"https://t.me/news","tgn"},{"https://t.me/s/news","tgn"},{"https://t.me/news/12","tg"},{"https://t.me/s/news/12?single","tg"},{"https://t.me/news/5/12","tg"},{"https://t.media/c/1/2",null},{"https://youtu.be/abcdefghijk",null}};
  for(String[] x:all)Assert.assertEquals(x[0],x[1],g.invoke(null,x[0]));
  Assert.assertEquals("https://t.me/news/12?single",p.invoke(null,"https://telegram.dog/s/news/12?single"));Assert.assertEquals("https://t.me/news/12",p.invoke(null,"https://t.me/news/5/12"));Assert.assertEquals("https://t.me/c/1/2",p.invoke(null,"https://t.me/c/1/2"));
  Class<? extends Activity> K=(Class<? extends Activity>)Class.forName("app.sahab.video.Keep"),A=(Class<? extends Activity>)Class.forName("app.sahab.video.Ask");File film=File.createTempFile("film","");try(RandomAccessFile r=new RandomAccessFile(film,"rw")){r.setLength(3000000);}
  Shadows.shadowOf(android.webkit.MimeTypeMap.getSingleton()).addExtensionMimeTypeMapping("mp4","video/mp4");  org.robolectric.shadows.ShadowStatFs.registerStats(android.os.Environment.getExternalStorageDirectory(),1000000,900000,900000);  Robolectric.setupContentProvider(Media.class,"media");Media.bad=-1;Robolectric.setupContentProvider(Lender.class,"lender");Lender.film=film;
  for(int mode=1;mode<3;mode++){
   jobs().clear();app.getSharedPreferences("local",0).edit().putInt("mode",mode).putBoolean("asked",true).remove("archive").commit();
   Activity m=open(mode,1f);((android.widget.EditText)get(m,"input")).setText("https://t.me/c/2143119770/3595");find(m.getWindow().getDecorView(),"تحميل").performClick();idle();Assert.assertEquals(0,jobs().size());shot(m,"tg_private"+mode,true);Assert.assertNotNull(find(dialog(),"لا يراها إلا أعضاؤها"));m.finish();
   Activity q=Robolectric.buildActivity(A,new Intent(app,A).putExtra("link","https://t.me/+AbCd")).setup().get();idle();Assert.assertNotNull(find(dialog(),"قناة خاصة"));find(dialog(),"حسنًا").performClick();idle();Assert.assertTrue(q.isFinishing());
   Intent i=new Intent(app,K).setAction(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM,android.net.Uri.parse("content://lender/film"));
   Activity a=Robolectric.buildActivity(K,i).setup().get();idle();shot(a,"tg_ask"+mode,true);find(dialog(),"جوال قريب").performClick();idle();Intent on=Shadows.shadowOf(a).getNextStartedActivity();Assert.assertTrue(on.getComponent().getClassName().endsWith(".Send"));Assert.assertEquals(Intent.ACTION_SEND,on.getAction());Assert.assertTrue(a.isFinishing());
   a=Robolectric.buildActivity(K,i).setup().get();idle();find(dialog(),"احفظه في سحاب").performClick();idle();
   for(int k=0;k<100&&find(dialog(),"افتحه")==null;k++){Thread.sleep(40);idle();}shot(a,"tg_kept"+mode,true);
   org.json.JSONArray in=new org.json.JSONArray(app.getSharedPreferences("local",0).getString("archive","[]"));Assert.assertEquals(1,in.length());Assert.assertEquals(3000000,in.getJSONObject(0).getLong("size"));Assert.assertTrue(in.getJSONObject(0).getString("name").startsWith("فيلم الرحلة"));
   find(dialog(),"افتحه").performClick();idle();Assert.assertTrue(Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName().endsWith(".Watch"));Assert.assertTrue(a.isFinishing());
   // what cannot be opened is said
   a=Robolectric.buildActivity(K,new Intent(i).putExtra(Intent.EXTRA_STREAM,android.net.Uri.parse("content://nobody/film"))).setup().get();idle();find(dialog(),"احفظه في سحاب").performClick();for(int k=0;k<100&&find(dialog(),"لم يعطِ")==null;k++){Thread.sleep(40);idle();}Assert.assertNotNull(find(dialog(),"لم يعطِ"));a.finish();}
  Object j=job("RUN","منشور",0,"","");set0(j,"url","https://t.me/c/1/2");Service s=Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Work")).get();net(app,1);java.lang.reflect.Method w=s.getClass().getDeclaredMethod("work",j.getClass());w.setAccessible(true);w.invoke(s,j);Assert.assertEquals("fail",get(j,"state"));Assert.assertEquals("tgc",get(j,"kind"));
 }
 @Test public void voice()throws Exception{
  Application app=RuntimeEnvironment.getApplication();net(app,1);
  java.lang.reflect.Method recited=method("Voice","recited");
  for(String s:new String[]{"سورة الملك","تلاوة خاشعة","القرآن الكريم كاملًا","ما تيسر من سور القرآن","Surah Yasin"})Assert.assertEquals(s,true,recited.invoke(null,s));
  for(String s:new String[]{"شرح درس الكسور","تفسير سورة الملك","أسوار القدس","درس عن القرآن","رحلة","مسورة",""})Assert.assertEquals(s,false,recited.invoke(null,s));
  List<String[]> w=new ArrayList<>();int at=0;for(String x:"أهلًا بكم في درس الكسور. اليوم نتعلم كيف نجمع نصفًا وربعًا، ثم نتدرب على ذلك من الكتاب حتى نتقنه تمامًا أووووووه نعم".split(" ")){w.add(new String[]{at+"",(at+300)+"","0",x});at+=320;}w.add(new String[]{"60000","60200","0","انتهى."});
  org.json.JSONArray l=(org.json.JSONArray)method("Voice","lines").invoke(null,w);System.out.println("== lines "+l);Assert.assertEquals("أهلًا بكم في درس الكسور.",l.getJSONArray(0).getString(2));Assert.assertEquals("انتهى.",l.getJSONArray(l.length()-1).getString(2));Assert.assertFalse(l.toString().contains("وووو"));
  for(int i=0;i<l.length();i++){Assert.assertTrue(l.getJSONArray(i).getString(2).length()<62);if(i>0)Assert.assertTrue(l.getJSONArray(i).getInt(0)>=l.getJSONArray(i-1).getInt(1));}
  // the real program, stopped by a link and going on; a film without a sound, and one without words
  String real=System.getenv("VOICE");if(real!=null){
   Robolectric.setupContentProvider(Real.class,"real");File dir=new File(app.getCacheDir(),"v"),with=new File(real);java.lang.reflect.Method run=method("Voice","run",6);jobs().clear();
   Object j=job("RUN","x",0,"","");set0(j,"q","write");set0(j,"key","content://real/1");set0(j,"src",android.net.Uri.parse("content://real/1"));set0(j,"length",60L);Real.file=new File(with,"talk.mp4");
   Object link=job("WAIT","رابط",0,"","");jobs().add(link);dir.mkdirs();
   int stops=0;while(true)try{run.invoke(null,app,j,dir,with,real,with);break;}catch(java.lang.reflect.InvocationTargetException e){if(!e.getCause().getClass().getName().endsWith("Aside"))throw new AssertionError(e.getCause());if(++stops==2)jobs().clear();}
   Object said=method("Words","get").invoke(null,app,"content://real/1",0);String all=(String)method("Words","text").invoke(said);System.out.println("== voice, stops "+stops+" "+get(j,"percent")+" "+get(j,"line")+"\n"+all+method("Words","srt").invoke(said));
   Assert.assertEquals(2,stops);Assert.assertEquals(6,all.split("استعد للانطلاق",-1).length-1);Assert.assertEquals(6,all.split("دؤوب",-1).length-1);Assert.assertEquals(true,get(said,"made"));int[] f=(int[])get(said,"from");for(int i=1;i<f.length;i++)Assert.assertTrue(f[i]>f[i-1]);Assert.assertTrue(f[f.length-1]>50000&&f[f.length-1]<60500);
   for(String[] x:new String[][]{{"mute.mp4","mute"},{"wordless.mp4","silent"}}){Real.file=new File(with,x[0]);File d=new File(app.getCacheDir(),x[1]);d.mkdirs();try{run.invoke(null,app,j,d,with,real,with);Assert.fail(x[0]);}catch(java.lang.reflect.InvocationTargetException e){Assert.assertEquals(x[1],e.getCause().getMessage());}}
  }
  // the page
  Robolectric.setupContentProvider(Fake.class,"fake");Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");File home=(File)method("Voice","home").invoke(null,app);String key="https://youtu.be/abcdefghijk";
  for(int mode=1;mode<3;mode++)for(int kind=0;kind<2;kind++){
   String type=kind==0?"video/mp4":"audio/mp4",n=mode+""+kind;int id=kind+1;jobs().clear();((File)method("Words","file").invoke(null,app,key,0)).delete();home.delete();app.getSharedPreferences("local",0).edit().putInt("mode",mode).putBoolean("asked",true).remove("places").commit();play("close",new Class[0]);
   Activity a=Robolectric.buildActivity(W,watch(app,id,type,"شرح درس الكسور للصف الرابع",725000)).setup().get();idleFor(600);View r=a.getWindow().getDecorView();shot(a,"voice_button"+n,false);
   find(r,"اكتب النص من الصوت").performClick();idle();shot(a,"voice_ask"+n,true);Assert.assertEquals(0,jobs().size());find(dialog(),"نزّله واكتب").performClick();idleFor(300);Assert.assertEquals(1,jobs().size());Object j=jobs().get(0);Assert.assertEquals("write",get(j,"q"));Assert.assertEquals(725L,get(j,"length"));
   set0(j,"state","run");set0(j,"line","12 م.ب من 32 م.ب");set0(j,"percent",38);idleFor(1200);shot(a,"voice_get"+n,false);Assert.assertNotNull(find(r,"ملف العربية: 12"));Assert.assertNull(find(r,"اكتب النص من الصوت"));
   home.mkdirs();words(app);Object whole=method("Words","get").invoke(null,app,"https://www.youtube.com/watch?v=abcdefghijk",0);File kept=(File)method("Words","file").invoke(null,app,key,0);if(kept.exists())kept.delete();
   org.json.JSONArray some=new org.json.JSONArray();for(int i=0;i<4;i++)some.put(new org.json.JSONArray().put(i*3500).put(i*3500+3000).put(((String[])get(whole,"said"))[i]));set0(j,"live",method("Words","of").invoke(null,new org.json.JSONObject().put("lines",some)));set0(j,"line","كتب 4:35 من 12:05  ·  بقي نحو دقيقة");idleFor(1200);
   shot(a,"voice_run"+n,false);Assert.assertNotNull(find(r,"كتب 4:35"));Assert.assertNotNull(find(r,"إلغاء الكتابة"));Assert.assertNotNull(find(r,"فكل نصف"));Assert.assertNull(find(r,"صحّح السطر"));Assert.assertNull(find(r,"بحث في النص"));
   if(kind==1){find(r,"إلغاء الكتابة").performClick();idleFor(1200);set0(j,"state","fail");set0(j,"why","لم أجد في هذا المقطع كلامًا عربيًا أكتبه.");if(!jobs().contains(j))jobs().add(j);idleFor(1200);shot(a,"voice_none"+n,false);Assert.assertNotNull(find(r,"لم أجد في هذا المقطع"));a.finish();continue;}
   // ready
   words(app);File said=(File)method("Words","file").invoke(null,app,"https://www.youtube.com/watch?v=abcdefghijk",0);org.json.JSONObject o=new org.json.JSONObject(new String(java.nio.file.Files.readAllBytes(said.toPath()),"UTF-8"));o.put("made",true);kept=(File)method("Words","file").invoke(null,app,key,0);java.nio.file.Files.write(kept.toPath(),o.toString().getBytes("UTF-8"));
   jobs().clear();play("go",new Class[]{int.class},266500);idleFor(1500);idle();shot(a,"voice_done"+n,false);Assert.assertNotNull(find(r,"كتبه سحاب من الصوت"));Assert.assertNotNull(find(r,"بحث في النص"));
   View pen=find(r,"صحّح السطر");Assert.assertNotNull(pen);pen.performClick();idle();shot(a,"voice_fix"+n,true);Assert.assertEquals(false,play("playing",new Class[0]));
   android.widget.EditText e=(android.widget.EditText)find(dialog(),android.widget.EditText.class);String was=e.getText().toString();int k=(Integer)get(a,"line");find(dialog(),"اسمعه").performClick();idleFor(200);Assert.assertEquals(true,play("playing",new Class[0]));e.setText("السطر  الصحيح");find(dialog(),"احفظ").performClick();idleFor(400);
   Object now=method("Words","get").invoke(null,app,key,0);System.out.println("== fixed "+k+" "+was);Assert.assertTrue(Arrays.asList((String[])get(now,"said")).indexOf("السطر الصحيح")>=0);Assert.assertEquals(200,((String[])get(now,"said")).length);Assert.assertEquals(-1,get(null,"Play.a"));a.finish();
  }
  home.delete();play("close",new Class[0]);jobs().clear();
  // a recitation has no such button
  {Activity a=Robolectric.buildActivity(W,watch(app,3,"video/mp4","سورة الملك",725000)).setup().get();((File)method("Words","file").invoke(null,app,key,0)).delete();idleFor(300);Activity b=Robolectric.buildActivity(W,watch(app,3,"video/mp4","سورة الملك",725000)).setup().get();idleFor(600);Assert.assertNull(find(b.getWindow().getDecorView(),"اكتب النص"));Assert.assertNotNull(find(b.getWindow().getDecorView(),"أحضر النص"));a.finish();b.finish();play("close",new Class[0]);}
  // whose turn it is
  java.lang.reflect.Method turn=method("Work","turn");Object x=job("WAIT","a",0,"",""),y=job("WAIT","b",0,"","");set0(x,"q","write");Assert.assertTrue((Integer)turn.invoke(null,x)>(Integer)turn.invoke(null,y));jobs().add(x);Assert.assertEquals(false,method("Work","link").invoke(null));jobs().add(y);Assert.assertEquals(true,method("Work","link").invoke(null));jobs().clear();
 }
 public static class Lender extends ContentProvider{
  static File film;public boolean onCreate(){return true;}public String getType(android.net.Uri u){return "video/mp4";}
  public ParcelFileDescriptor openFile(android.net.Uri u,String m)throws FileNotFoundException{return ParcelFileDescriptor.open(film,ParcelFileDescriptor.MODE_READ_ONLY);}
  public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){android.database.MatrixCursor k=new android.database.MatrixCursor(new String[]{"_display_name","_size"});k.addRow(new Object[]{"فيلم الرحلة.mp4",film.length()});return k;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){return null;}public int delete(android.net.Uri u,String a,String[] b){return 0;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 0;}
 }
 @Test public void moving()throws Exception{
  Application app=RuntimeEnvironment.getApplication();java.lang.reflect.Method note=method("Near","note");Class<?> T=Class.forName("app.sahab.video.Near$Thing");
  java.util.function.BiFunction<Integer,String,List<Object>> make=(n,type)->{List<Object> l=new ArrayList<>();try{for(int i=0;i<n;i++){java.lang.reflect.Constructor<?> k=T.getDeclaredConstructor();k.setAccessible(true);Object o=k.newInstance();set0(o,"name","سورة الملك بصوت القارئ كاملة من المسجد الأقصى");set0(o,"type",type);set0(o,"size",9L<<20);l.add(o);}}catch(Exception e){throw new RuntimeException(e);}return l;};
  long now=System.currentTimeMillis();for(int i=0;i<9;i++)note.invoke(null,app,false,"قديم",make.apply(1,"video/mp4"),now-9*86400000L);
  note.invoke(null,app,true,"Galaxy Tab A9",make.apply(1,"audio/mp4"),now-6*86400000L);note.invoke(null,app,false,"جوال أبي",make.apply(12,"image/jpeg"),now-86400000L);note.invoke(null,app,true,"جوال خالد",make.apply(2,"video/mp4"),now);
  Assert.assertEquals(10,((org.json.JSONArray)method("Near","past").invoke(null,app)).length());
  for(int k=1;k<4;k++){
   Activity a=open(k==3?1:k,k==3?1.6f:1f);View r=a.getWindow().getDecorView();find(r,"النقل").performClick();idleFor(400);shot(a,"move_page"+k,false);
   Assert.assertNotNull(find(r,"إلى جوال خالد"));Assert.assertNotNull(find(r,"12 صورة"));Assert.assertNotNull(find(r,"أمس"));
   Shadows.shadowOf(a).clearNextStartedActivities();find(r,"استلام").performClick();Assert.assertEquals("get",Shadows.shadowOf(a).getNextStartedActivity().getAction());
   call(a,"onBackPressed",null,null);idle();Assert.assertEquals(0,get(a,"page"));a.finish();}
  app.getSharedPreferences("local",0).edit().remove("moved").commit();Activity a=open(2,1f);call(a,"select",int.class,2);idleFor(400);Assert.assertNotNull(find(a.getWindow().getDecorView(),"بلا إنترنت"));shot(a,"move_first",false);a.finish();
 }
 @Test public void postponed()throws Exception{
  Application app=RuntimeEnvironment.getApplication();app.getSharedPreferences("local",0).edit().putBoolean("asked",true).commit();net(app,0);android.app.job.JobScheduler js=app.getSystemService(android.app.job.JobScheduler.class);
  for(int mode=1;mode<3;mode++){
   jobs().clear();js.cancelAll();Activity a=open(mode,1f);View r=a.getWindow().getDecorView();Object j=job("RUN","رحلة الشتاء إلى وادي رم",46,"22 من 48 م.ب","");set0(j,"length",272L);jobs().add(j);set("running",true);call(a,"sync",null,null);idle();shot(a,"later_run"+mode,false);
   find(r,"تأجيل").performClick();idle();shot(a,"later_ask"+mode,true);find(dialog(),"عند الواي فاي").performClick();idle();Assert.assertEquals(true,get(j,"paused"));
   Service s=Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Work")).get();java.lang.reflect.Method w=s.getClass().getDeclaredMethod("work",j.getClass());w.setAccessible(true);w.invoke(s,j);
   Assert.assertEquals("wait",get(j,"state"));Assert.assertNotNull(js.getPendingJob(9));Assert.assertEquals(false,method("Work","pending").invoke(null));
   method("Work","keep").invoke(null,app);jobs().clear();call(a,"sync",null,null);set("loaded",false);method("Work","load").invoke(null,app);j=jobs().get(0);Assert.assertEquals("wifi",get(j,"when"));Assert.assertEquals(46,get(j,"percent"));
   call(a,"sync",null,null);idle();shot(a,"later_card"+mode,false);Assert.assertNotNull(find(r,"يكمل عند الواي فاي"));
   net(app,1);Assert.assertEquals(true,method("Work","pending").invoke(null));net(app,0);
   find(r,"تأجيل").performClick();idle();find(dialog(),"الليلة").performClick();idle();Assert.assertNull(js.getPendingJob(9));Assert.assertNotNull(js.getPendingJob(10));long at=(Long)get(j,"at");Assert.assertTrue(at>System.currentTimeMillis()&&at<=System.currentTimeMillis()+25*3600000L);Calendar c=Calendar.getInstance();c.setTimeInMillis(at);Assert.assertEquals(2,c.get(Calendar.HOUR_OF_DAY));Assert.assertNotNull(find(r,"يكمل الساعة 2:00"));
   find(r,"ابدأ الآن").performClick();idle();Assert.assertEquals("",get(j,"when"));Assert.assertEquals(true,method("Work","pending").invoke(null));Assert.assertNull(js.getPendingJob(10));
   // the large button, held
   jobs().clear();call(a,"sync",null,null);((android.widget.EditText)get(a,"input")).setText("https://example.com/new"+mode);find(r,"تحميل").performLongClick();idle();find(dialog(),"عند الواي فاي").performClick();idle();Assert.assertEquals(1,jobs().size());Assert.assertEquals("wifi",get(jobs().get(0),"when"));
   // the same link again, and now
   call(a,"start",String.class,"https://example.com/new"+mode);Assert.assertEquals(1,jobs().size());Assert.assertEquals("",get(jobs().get(0),"when"));
   Class<? extends Activity> K=(Class<? extends Activity>)Class.forName("app.sahab.video.Ask");jobs().clear();Activity b=Robolectric.buildActivity(K,new Intent(app,K).putExtra("link","https://example.com/x.mp4")).setup().get();idle();View d=dialog();shot(b,"later_share"+mode,true);find(d,"حمّله لاحقًا").performClick();idle();find(dialog(),"الليلة").performClick();idle();Assert.assertNotNull(find(d,"يبدأ الساعة 2:00 ليلًا، اختر"));find(d,"فيديو").performClick();idle();Assert.assertEquals("night",get(jobs().get(0),"when"));Assert.assertTrue(b.isFinishing());
   jobs().clear();set("running",false);a.finish();}
 }
 static void net(Application app,int wifi){android.net.ConnectivityManager cm=app.getSystemService(android.net.ConnectivityManager.class);android.net.NetworkCapabilities can=org.robolectric.shadows.ShadowNetworkCapabilities.newInstance();for(int x:new int[]{12,16})Shadows.shadowOf(can).addCapability(x);Shadows.shadowOf(can).addTransportType(wifi);Shadows.shadowOf(cm).setNetworkCapabilities(cm.getActiveNetwork(),can);}
 @Test public void had()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Robolectric.setupContentProvider(Fake.class,"fake");String link="https://www.youtube.com/watch?v=abcdefghijk";
  app.getSharedPreferences("local",0).edit().putBoolean("asked",true).putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"رحلة الشتاء إلى وادي رم\",\"url\":\""+link+"\",\"size\":56000000,\"length\":272,\"time\":"+(System.currentTimeMillis()-86400000L)+"}]").commit();
  Assert.assertNull("only its sound was not saved",method("Work","have").invoke(null,app,link,"audio"));Assert.assertNotNull(method("Work","have").invoke(null,app,"https://youtu.be/abcdefghijk","720"));
  for(int mode=1;mode<3;mode++){
   jobs().clear();Activity a=open(mode,1f);((android.widget.EditText)get(a,"input")).setText("https://youtu.be/abcdefghijk");find(a.getWindow().getDecorView(),"تحميل").performClick();idle();Assert.assertEquals(0,jobs().size());shot(a,"had_home"+mode,true);
   Shadows.shadowOf(a).clearNextStartedActivities();find(dialog(),"افتحه").performClick();idle();Assert.assertTrue(Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName().endsWith(".Watch"));
   find(a.getWindow().getDecorView(),"تحميل").performClick();idle();find(dialog(),"حمّله من جديد").performClick();idle();Assert.assertEquals(1,jobs().size());a.finish();
   Class<? extends Activity> K=(Class<? extends Activity>)Class.forName("app.sahab.video.Ask");jobs().clear();
   app.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("",link));Activity b=Robolectric.buildActivity(K,new Intent(app,K).setAction("paste")).setup().get();b.onWindowFocusChanged(true);idle();find(dialog(),"فيديو").performClick();idle();Assert.assertEquals(0,jobs().size());Assert.assertNotNull(find(dialog(),"افتحه"));Assert.assertFalse(b.isFinishing());find(dialog(),"حمّله من جديد").performClick();idle();Assert.assertEquals(1,jobs().size());Assert.assertTrue(b.isFinishing());
   app.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("","كلام"));b=Robolectric.buildActivity(K,new Intent(app,K).setAction("paste")).setup().get();b.onWindowFocusChanged(true);idle();Assert.assertTrue(b.isFinishing());}
  jobs().clear();
 }
 @Test public void named()throws Exception{
  Application app=RuntimeEnvironment.getApplication();File bin=java.nio.file.Files.createTempDirectory("bin").toFile(),dir=java.nio.file.Files.createTempDirectory("job").toFile();
  String tool=null;for(String p:System.getenv("PATH").split(":"))if(tool==null&&new File(p,"ffmpeg").exists())tool=new File(p,"ffmpeg").getPath();if(tool==null)return;java.nio.file.Files.createSymbolicLink(new File(bin,"libffmpeg.so").toPath(),java.nio.file.Paths.get(tool));
  java.lang.reflect.Method tag=null;for(java.lang.reflect.Method m:Class.forName("app.sahab.video.Edit").getDeclaredMethods())if(m.getName().equals("tag")&&m.getParameterCount()==5)tag=m;tag.setAccessible(true);
  for(String e:new String[]{"m4a","mp3"}){
   File f=new File(dir,"clip."+e);java.lang.Process p=new ProcessBuilder(tool,"-loglevel","error","-y","-f","lavfi","-i","sine=d=3",f.getPath()).start();if(p.waitFor()!=0){System.out.println("== no "+e+" here");continue;}
   Object j=job("RUN","سورة الملك = \"كاملة\"; #1",50,"","");set0(j,"artist","القارئ");android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(320,180,android.graphics.Bitmap.Config.ARGB_8888);b.eraseColor(0xffff6620);set0(j,"pic",b);
   File out=(File)tag.invoke(null,app,j,f,bin,bin.getPath());Assert.assertEquals(f,out);
   p=new ProcessBuilder(tool,"-hide_banner","-i",f.getPath()).redirectErrorStream(true).start();String said=new String(p.getInputStream().readAllBytes(),"UTF-8");System.out.println("== named "+e+" "+said.replaceAll("\\s+"," "));
   Assert.assertTrue(said.contains("سورة الملك = \"كاملة\"; #1"));Assert.assertTrue(said.contains("القارئ"));Assert.assertTrue(said.contains("attached pic"));Assert.assertTrue(said.contains("00:00:03.0"));Assert.assertFalse(new File(dir,"cover.jpg").exists());
   long had=f.length();set0(j,"title","غيره");tag.invoke(null,app,j,f,bin,bin.getPath());Assert.assertEquals("what has a name keeps it",had,f.length());}
 }
 @Test public void pausing()throws Exception{
  Application app=RuntimeEnvironment.getApplication();for(int mode=1;mode<3;mode++){
  jobs().clear();Activity a=open(mode,1f);View r=a.getWindow().getDecorView();Object j=job("RUN","رحلة الشتاء إلى وادي رم",46,"22 من 48 م.ب","");set0(j,"length",272L);jobs().add(j);set("running",true);
  set0(j,"since",-9000L);set0(j,"early",new org.json.JSONObject("{\"part\":\"clip.mp4.part\",\"size\":100}"));call(a,"sync",null,null);idle();shot(a,"pause_run"+mode,false);Assert.assertNotNull(find(r,"إلغاء"));Assert.assertNotNull(find(r,"شاهد الآن"));
  find(r,"إيقاف مؤقت").performClick();idle();Assert.assertEquals(true,get(j,"paused"));Assert.assertNotNull(find(r,"يتوقف…"));
  Service s=Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Work")).get();java.lang.reflect.Method w=s.getClass().getDeclaredMethod("work",j.getClass());w.setAccessible(true);w.invoke(s,j);
  Assert.assertEquals("hold",get(j,"state"));call(a,"sync",null,null);idle();shot(a,"pause_hold"+mode,false);Assert.assertNotNull(find(r,"متوقف  ·  22 من 48"));Assert.assertNull(find(r,"شاهد الآن"));
  File d=new File(app.getFilesDir(),"jobs/"+get(j,"id"));d.mkdirs();method("Work","keep").invoke(null,app);jobs().clear();call(a,"sync",null,null);set("loaded",false);method("Work","load").invoke(null,app);
  Assert.assertEquals(1,jobs().size());j=jobs().get(0);Assert.assertEquals("hold",get(j,"state"));Assert.assertEquals(46,get(j,"percent"));Assert.assertTrue("what came of it",d.exists());
  call(a,"sync",null,null);idle();find(r,"أكمل التحميل").performClick();idle();Assert.assertEquals("wait",get(j,"state"));Assert.assertEquals(46,get(j,"percent"));Assert.assertNotNull(find(r,"يكمل من 46%"));
  // a new file made of a saved one is not paused
  jobs().clear();j=job("RUN","مقطع",30,"","");set0(j,"q","edit");jobs().add(j);call(a,"sync",null,null);idle();Assert.assertNull(find(r,"إيقاف مؤقت"));Assert.assertNotNull(find(r,"إلغاء"));
  // saved: the picture opens it
  jobs().clear();j=job("DONE","رحلة الشتاء إلى وادي رم",100,"","");set0(j,"uri",android.net.Uri.parse("content://fake/1"));set0(j,"length",272L);set0(j,"size",48L<<20);jobs().add(j);call(a,"sync",null,null);idle();shot(a,"pause_done"+mode,false);
  Shadows.shadowOf(a).clearNextStartedActivities();find(r,"تشغيل رحلة").performClick();Assert.assertTrue(Shadows.shadowOf(a).getNextStartedActivity().getComponent().getClassName().endsWith(".Watch"));Assert.assertNotNull(find(r,"مشاركة"));
  jobs().clear();set("running",false);a.finish();}
 }
 /** A group made by hand plays on, the page shows its row and the chapters, and stops when it is told. */
 @Test public void queued()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Class<? extends Activity> W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");for(int mode=1;mode<3;mode++){
  shelf(app);SharedPreferences p=app.getSharedPreferences("local",0);org.json.JSONArray l=new org.json.JSONArray(p.getString("archive","[]"));String[] c={"مقدمة الدرس","ما الكسر؟","نصف وربع بالرغيف","جمع كسرين","تدريب من الكتاب","ملخص"};int[] at={0,72,220,365,530,662};org.json.JSONArray ch=new org.json.JSONArray();for(int i=0;i<c.length;i++)ch.put(new org.json.JSONArray().put(at[i]).put(c[i]));
  for(int i=0;i<l.length();i++){org.json.JSONObject o=l.getJSONObject(i);if(o.getString("uri").endsWith("/12"))o.put("uri","content://fake/22");if(o.getString("uri").endsWith("/4"))o.put("chapters",ch);if(o.getString("uri").endsWith("/3")||o.getString("uri").endsWith("/1"))o.put("group","للعائلة");}
  p.edit().putBoolean("named",true).putString("archive",l.toString()).commit();
  Activity a=open(mode,1f);View r=a.getWindow().getDecorView();call(a,"select",int.class,1);wait(a,"رحلة");find(r,"للعائلة").performClick();idle();Assert.assertNotNull(find(r,"شغّل الكل"));
  find(r,"تلاوات").performClick();idle();shot(a,"row_group"+mode,false);Assert.assertNotNull(find(r,"شغّل الكل"));a.finish();
  // by hand: the one after it is the next of its kind in the group
  watch(app,22,"audio/mp4","x",900000);Intent i=watch(app,2,"audio/mp4","سورة الملك",820000);i.putExtra("url","");org.robolectric.android.controller.ActivityController<? extends Activity> k=Robolectric.buildActivity(W,i).setup();Activity w=k.get();wait(w,"القائمة");idleFor(300);shot(w,"row_sound"+mode,false);
  Object t=get(null,"Play.now"),n=play("after",new Class[]{android.content.Context.class,t.getClass()},app,t);Assert.assertEquals("content://fake/22",String.valueOf(get(n,"uri")));find(w.getWindow().getDecorView(),"القائمة").performClick();idle();
  Assert.assertNotNull(find(w.getWindow().getDecorView(),"يُسمع الآن"));w.finish();k.pause().stop().destroy();play("close",new Class[0]);
  for(int x:new int[]{4,5,6,7})watch(app,x,"video/mp4","x",725000);k=Robolectric.buildActivity(W,watch(app,4,"video/mp4","ما الكسر؟",725000)).setup();w=k.get();View v=w.getWindow().getDecorView();wait(w,"القائمة");idleFor(400);play("go",new Class[]{int.class},300000);idleFor(500);shot(w,"row_text"+mode,false);
  find(v,"الفصول").performClick();idle();idleFor(400);shot(w,"row_chapters"+mode,false);Assert.assertEquals(2,get(w,"chap"));
  find(v,"حفظ فصل ما الكسر").performClick();idle();Object j=jobs().get(0);Assert.assertEquals(72000,get(j,"from"));Assert.assertEquals(220000,get(j,"to"));Assert.assertTrue(String.valueOf(get(j,"title")).startsWith("ما الكسر"));jobs().clear();
  ((View)find(v,"تدريب من الكتاب").getParent()).performClick();idleFor(300);Assert.assertEquals(530000,(Integer)play("at",new Class[0]),1500);
  find(v,"القائمة").performClick();idle();shot(w,"row_list"+mode,false);Assert.assertNotNull(find(v,"يُعرض الآن"));Assert.assertNotNull(find(v,"التالي"));
  // the timer over a film: it fades, then stops
  find(v,"مؤقت النوم").performClick();idle();shot(w,"row_nap"+mode,true);find(dialog(),"بعد 15 دقيقة").performClick();idleFor(400);Assert.assertEquals(15,get(null,"Play.sleep"));Assert.assertTrue(((String)play("nap",new Class[0])).startsWith("بعد 15"));Assert.assertNotNull(find(v,"مؤقت النوم، يتوقف بعد"));
  play("times",new Class[]{android.content.Context.class,int.class},app,0);play("part",new Class[]{int.class,int.class},1000,5000);idleFor(14*60000);Assert.assertEquals(true,play("playing",new Class[0]));idleFor(70000);Assert.assertEquals(false,play("playing",new Class[0]));Assert.assertEquals(0,get(null,"Play.sleep"));play("part",new Class[]{int.class,int.class},-1,0);
  // to another one by a touch
  ((View)find(v,"طرح الكسور").getParent().getParent()).performClick();idle();idleFor(500);Assert.assertTrue(String.valueOf(get(get(w,"track"),"uri")).endsWith("/7"));Assert.assertNotNull(find(w.getWindow().getDecorView(),"طرح الكسور"));w.finish();k.pause().stop().destroy();play("close",new Class[0]);}
 }
 /** The private folder: in, locked, open, played, closed again by leaving, deleted. */
 @Test public void secret()throws Exception{
  Application app=RuntimeEnvironment.getApplication();Class<? extends Activity> X=(Class<? extends Activity>)Class.forName("app.sahab.video.Secret"),W=(Class<? extends Activity>)Class.forName("app.sahab.video.Watch");org.robolectric.shadows.ShadowKeyguardManager lock=Shadows.shadowOf(app.getSystemService(KeyguardManager.class));
  java.lang.reflect.Field open=field(X,"open");open.setAccessible(true);for(int mode=1;mode<3;mode++){
  shelf(app);app.getSharedPreferences("local",0).edit().remove("secret").remove("hid").commit();open.set(null,false);Activity a=open(mode,1f);View r=a.getWindow().getDecorView();call(a,"select",int.class,1);wait(a,"رحلة");Assert.assertNull(find(r,"المجلد الخاص"));
  lock.setIsDeviceSecure(false);find(r,"خيارات رحلة").performClick();idle();shot(a,"secret_menu"+mode,true);find(dialog(),"إلى المجلد الخاص").performClick();idle();Assert.assertNotNull(find(dialog(),"ضع قفلًا"));org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
  lock.setIsDeviceSecure(true);int was=Fake.deleted;find(r,"خيارات رحلة").performClick();idle();find(dialog(),"إلى المجلد الخاص").performClick();idle();shot(a,"secret_first"+mode,true);find(dialog(),"انقله").performClick();
  for(int i=0;i<200&&entry(a,1)!=null;i++){Thread.sleep(30);idle();}wait(a,"في المجلد الخاص الآن");Assert.assertEquals(was+1,Fake.deleted);Assert.assertNull(entry(a,1));for(int i=0;i<40&&find(r,"تشغيل رحلة")!=null;i++){Thread.sleep(30);idle();}Assert.assertNull(find(r,"تشغيل رحلة"));shot(a,"secret_lock"+mode,false);
  org.json.JSONObject o=new org.json.JSONArray(app.getSharedPreferences("local",0).getString("secret","[]")).getJSONObject(0);File f=new File(o.getString("path"));Assert.assertEquals(45678901,f.length());Assert.assertTrue(f.getPath().startsWith(app.getFilesDir().getPath()));
  org.robolectric.android.controller.ActivityController<? extends Activity> k=Robolectric.buildActivity(X).setup();Activity s=k.get();idle();View v=s.getWindow().getDecorView();Assert.assertNull("locked",find(v,"تشغيل رحلة"));Assert.assertTrue((s.getWindow().getAttributes().flags&8192)!=0);
  field(X,"asking").setAccessible(true);java.lang.reflect.Field q=field(X,"asking");q.setAccessible(true);q.set(s,false);{java.lang.reflect.Method ys=X.getDeclaredMethod("yes");ys.setAccessible(true);ys.invoke(s);}idle();shot(s,"secret_open"+mode,false);Shadows.shadowOf(s).clearNextStartedActivities();View c=find(s.getWindow().getDecorView(),"تشغيل رحلة");Assert.assertNotNull(c);c.performClick();Intent go=Shadows.shadowOf(s).getNextStartedActivity();k.pause().stop();Assert.assertEquals(true,open.get(null));
  org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(org.robolectric.shadows.util.DataSource.toDataSource(app,go.getData()),new org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(272000,0));
  org.robolectric.android.controller.ActivityController<? extends Activity> z=Robolectric.buildActivity(W,go).setup();Activity w=z.get();idleFor(500);View u=w.getWindow().getDecorView();shot(w,"secret_play"+mode,false);Assert.assertNull(find(u,"قص مقطع"));Assert.assertNull(find(u,"متابعة الصوت"));Assert.assertNull(find(u,"حفظ لقطة"));Assert.assertTrue((w.getWindow().getAttributes().flags&8192)!=0);
  Service n=Robolectric.buildService((Class<? extends Service>)Class.forName("app.sahab.video.Play")).create().startCommand(0,1).get();Assert.assertEquals("سحاب",String.valueOf(Shadows.shadowOf(n).getLastForegroundNotification().extras.get("android.title")));
  z.pause().stop();Assert.assertEquals("left: closed",false,open.get(null));Assert.assertEquals(false,play("playing",new Class[0]));z.restart().start();Assert.assertTrue(w.isFinishing());z.stop().destroy();
  k.restart().start().resume();idle();Assert.assertNull(find(s.getWindow().getDecorView(),"تشغيل رحلة"));q.set(s,false);{java.lang.reflect.Method ys=X.getDeclaredMethod("yes");ys.setAccessible(true);ys.invoke(s);}idle();
  find(s.getWindow().getDecorView(),"خيارات رحلة").performClick();idle();shot(s,"secret_item"+mode,true);find(dialog(),"حذف نهائي").performClick();idle();find(dialog(),"احذف").performClick();idle();Assert.assertFalse(f.exists());Assert.assertNotNull(find(s.getWindow().getDecorView(),"لا شيء هنا"));s.finish();k.pause().stop().destroy();a.finish();play("close",new Class[0]);}
 }
 static View dialog(){return org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();}
 static void set0(Object o,String n,Object v)throws Exception{java.lang.reflect.Field f=field(o.getClass(),n);f.setAccessible(true);f.set(o,v);}
 @Test public void signature()throws Exception{
  java.lang.reflect.Method m=Class.forName("app.sahab.video.Engine").getDeclaredMethod("signed",byte[].class,byte[].class,java.security.PublicKey.class);m.setAccessible(true);
  for(String k:new String[]{"RSA","EC"}){
   java.security.KeyPairGenerator g=java.security.KeyPairGenerator.getInstance(k);g.initialize(k.equals("EC")?256:2048);java.security.KeyPair p=g.generateKeyPair();byte[] d="data".getBytes();
   java.security.Signature s=java.security.Signature.getInstance(k.equals("EC")?"SHA256withECDSA":"SHA256withRSA");s.initSign(p.getPrivate());s.update(d);byte[] x=s.sign();
   Assert.assertTrue((Boolean)m.invoke(null,d,x,p.getPublic()));Assert.assertFalse((Boolean)m.invoke(null,"datb".getBytes(),x,p.getPublic()));
  }
 }
 public static class Fake extends ContentProvider{
  public ParcelFileDescriptor openFile(android.net.Uri u,String m)throws FileNotFoundException{try{File f=File.createTempFile("fake","");f.deleteOnExit();try(RandomAccessFile r=new RandomAccessFile(f,"rw")){r.setLength(u.toString().endsWith("2")?9678901:45678901);}return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);}catch(IOException e){throw new FileNotFoundException();}}
  public boolean onCreate(){return true;}public String getType(android.net.Uri u){return u.toString().endsWith("2")?"audio/mp4":"video/mp4";}
  public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){return null;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){return null;}static int deleted;public int delete(android.net.Uri u,String a,String[] b){deleted++;return 1;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 0;}
 }
}
