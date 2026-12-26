
import android.app.*;import android.content.*;import android.graphics.*;import android.view.*;import android.os.*;import java.io.*;import java.util.*;
import org.junit.*;import org.junit.runner.*;import org.robolectric.*;import org.robolectric.annotation.*;import app.sahab.video.Main;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="ar-ldrtl-w392dp-h870dp-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShotTest{
 static void idle(){Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1500));}
 static void small(View v,StringBuilder b){
  if(v.getVisibility()!=0)return;float d=v.getResources().getDisplayMetrics().density;
  String t=v instanceof android.widget.TextView?((android.widget.TextView)v).getText().toString():String.valueOf(v.getContentDescription());
  if(v.isClickable()&&(v.getHeight()/d<47.5||v.getWidth()/d<47.5))b.append("SMALL "+Math.round(v.getWidth()/d)+"x"+Math.round(v.getHeight()/d)+" "+v.getClass().getSimpleName()+" "+t+"\n");
  if(v.isClickable()&&!(v instanceof android.widget.TextView)&&v.getContentDescription()==null)b.append("UNNAMED "+v.getClass().getSimpleName()+"\n");
  if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getLayout()!=null){android.text.Layout l=((android.widget.TextView)v).getLayout();if(l.getHeight()>v.getHeight()-v.getPaddingTop()-v.getPaddingBottom()+4)b.append("CUT "+t+"\n");}
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)small(((ViewGroup)v).getChildAt(i),b);
 }
 static Object get(Object o,String n)throws Exception{java.lang.reflect.Field f=Class.forName(n.contains(".")?"app.sahab.video."+n.substring(0,n.indexOf(".")):"app.sahab.video.Main").getDeclaredField(n.substring(n.indexOf(".")+1));f.setAccessible(true);return f.get(o);}
 static void set(String n,Object v)throws Exception{java.lang.reflect.Field f=Class.forName("app.sahab.video.Work").getDeclaredField(n);f.setAccessible(true);f.set(null,v);}
 static void call(Object a,String n,Class c,Object v)throws Exception{java.lang.reflect.Method m=c==null?Main.class.getDeclaredMethod(n):Main.class.getDeclaredMethod(n,c);m.setAccessible(true);if(c==null)m.invoke(a);else m.invoke(a,v);}
 static View find(View v,String t){if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getText().toString().startsWith(t))return v;if(t.equals(String.valueOf(v.getContentDescription())))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View x=find(((ViewGroup)v).getChildAt(i),t);if(x!=null)return x;}return null;}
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
 void all(String n,int mode,float font)throws Exception{
  Activity a=open(mode,font);View root=a.getWindow().getDecorView();
  ((android.widget.EditText)get(a,"input")).setText("https://example.com/v/12345");
  set("busy",true);set("percent",46);set("message","جارٍ التحميل  46%");set("title","مقطع تجريبي طويل الاسم من رحلة الشتاء");
  call(a,"sync",null,null);idle();shot(a,n+"_busy",false);
  Assert.assertNotNull(find(root,"إلغاء التحميل"));
  set("busy",false);set("percent",0);set("message","جاهز للتحميل");call(a,"sync",null,null);
  call(a,"select",int.class,3);idle();
  android.widget.ScrollView sc=(android.widget.ScrollView)get(a,"scroll");sc.scrollTo(0,300);
  find(a.getWindow().getDecorView(),"حركة السحب").performClick();
  ((View)find(a.getWindow().getDecorView(),"حركة السحب").getParent()).performClick();idle();
  Assert.assertEquals(300,((android.widget.ScrollView)get(a,"scroll")).getScrollY());
  ((View)find(a.getWindow().getDecorView(),"مظهر التطبيق").getParent()).performClick();idle();shot(a,n+"_list",true);
  Dialog d=org.robolectric.shadows.ShadowDialog.getLatestDialog();find(d.getWindow().getDecorView(),"تلقائي").performClick();idle();
  Assert.assertFalse(d.isShowing());
  Assert.assertEquals(300,((android.widget.ScrollView)get(a,"scroll")).getScrollY());
  a.getSharedPreferences("local",0).edit().putInt("mode",mode).commit();call(a,"render",null,null);idle();
  find(a.getWindow().getDecorView(),"سجل التغييرات").performClick();idle();shot(a,n+"_log",true);org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
  find(a.getWindow().getDecorView(),"مصدر التحديثات").performClick();idle();shot(a,n+"_src",true);
 }
 @Test public void day()throws Exception{all("day",1,1f);}
 @Test public void night()throws Exception{all("night",2,1f);}
 @Test public void big()throws Exception{all("big",1,2f);}
 @Test public void theme()throws Exception{ // the phone is in day mode here
  Activity a=open(0,1f);SharedPreferences p=a.getSharedPreferences("local",0);
  find(a.getWindow().getDecorView(),"تفعيل الوضع الداكن").performClick();idle();Assert.assertEquals(2,p.getInt("mode",9));
  find(a.getWindow().getDecorView(),"تفعيل الوضع النهاري").performClick();idle();Assert.assertEquals(0,p.getInt("mode",9));
 }
 @Test public void service()throws Exception{ // no engine here: the download must end with a reason, a notification and no leftovers
  Activity a=open(1,1f);((android.widget.EditText)get(a,"input")).setText("https://example.com/v/1");
  Class<?> w=Class.forName("app.sahab.video.Work");
  set("busy",true);set("visible",false);
  org.robolectric.android.controller.ServiceController<?> sv=Robolectric.buildService((Class<? extends Service>)w,new Intent("go").putExtra("url","https://e.com/1").putExtra("height","best").putExtra("parts",4)).create().startCommand(0,1);
  NotificationManager nm=a.getSystemService(NotificationManager.class);
  Notification run=((org.robolectric.shadows.ShadowNotificationManager)Shadows.shadowOf(nm)).getNotification(1);
  for(int i=0;i<50&&(Boolean)get(null,"Work.busy");i++){Thread.sleep(100);idle();}
  Notification end=((org.robolectric.shadows.ShadowNotificationManager)Shadows.shadowOf(nm)).getNotification(2);
  System.out.println("== service busy="+get(null,"Work.busy")+" msg="+get(null,"Work.message")+" end="+(end==null?null:end.extras.get("android.title")+"|"+end.extras.get("android.text")));
  Assert.assertFalse((Boolean)get(null,"Work.busy"));Assert.assertNotNull(end);
 }
 public static class Fake extends ContentProvider{
  public boolean onCreate(){return true;}public String getType(android.net.Uri u){return "video/mp4";}
  public android.database.Cursor query(android.net.Uri u,String[] a,String b,String[] c,String d){return null;}
  public android.net.Uri insert(android.net.Uri u,ContentValues v){return null;}public int delete(android.net.Uri u,String a,String[] b){return 0;}public int update(android.net.Uri u,ContentValues v,String a,String[] b){return 0;}
 }
 @Test public void archive()throws Exception{
  Robolectric.setupContentProvider(Fake.class,"fake");
  RuntimeEnvironment.getApplication().getSharedPreferences("local",0).edit().putString("archive","[{\"uri\":\"content://fake/1\",\"name\":\"وصفة خبز الطابون في البيت\"},{\"uri\":\"content://fake/2\",\"name\":\"شرح درس الكسور للصف الرابع\"},{\"uri\":\"content://fake/3\",\"name\":\"رحلة الشتاء إلى وادي رم\"}]").commit();
  for(int m=1;m<3;m++){Activity a=open(m,1f);String n=m==1?"day":"night";shot(a,n+"_home",false);call(a,"select",int.class,2);idle();shot(a,n+"_archive",false);}
 }
}
