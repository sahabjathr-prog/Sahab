package app.sahab.video;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.util.Map;
import org.json.*;

/** The one job of Sahab. It lives apart from the screen, so a download goes on after leaving the app.
 The screen only shows what is here: busy, percent, message, title. */
public class Work extends Service {
 static final String ready="جاهز للتحميل";
 static volatile boolean busy,cancelled,visible;
 static volatile int percent;
 static volatile String message=ready,title="",url="";
 /** The screen, while it exists. Called on the main thread. */
 static Runnable screen;
 /** Asked by the screen for "download and share", when it is in front. */
 static java.util.function.Consumer<Uri> sharer;
 static final Handler main=new Handler(Looper.getMainLooper());
 private static java.lang.Process process;
 private static final Object lock=new Object();

 static void changed(){main.post(()->{if(screen!=null)screen.run();});}
 static void say(String s){message=s;changed();}

 /** A failure whose cause is known. */
 static class Fail extends IOException{Fail(String s){super(s);}}
 static class Cancelled extends IOException{}

 static boolean online(Context c){
  android.net.ConnectivityManager cm=c.getSystemService(android.net.ConnectivityManager.class);
  android.net.NetworkCapabilities caps=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
 }
 static String reason(Context c,Throwable e){
  if(cancelled||e instanceof Cancelled)return "أُلغي التحميل.";
  for(Throwable t=e;t!=null;t=t.getCause())if(String.valueOf(t.getMessage()).contains("ENOSPC"))return why("space");
  if(!online(c))return why("net");
  return why(e instanceof Fail?e.getMessage():"");
 }
 static String why(String kind){
  switch(kind){
   case "net":return "لا يوجد اتصال بالإنترنت، أو أن الاتصال انقطع. حاول مجددًا.";
   case "space":return "لا توجد مساحة كافية في الجوال.";
   case "login":return "هذا الفيديو خاص أو يتطلب تسجيل الدخول، فلا يمكن تحميله.";
   case "gone":return "الفيديو محذوف أو لم يعد متاحًا.";
   case "geo":return "هذا الفيديو غير متاح في بلدك.";
   case "live":return "هذا بث مباشر. حمّله بعد انتهائه.";
   case "drm":return "هذا الفيديو محمي ولا يمكن تحميله.";
   case "link":return "لم أجد فيديو في هذا الرابط. تأكد من نسخه كاملًا.";
   default:return "تعذّر جلب الفيديو. حاول مجددًا بعد قليل.";
  }
 }

 static void cancel(){
  if(!busy||cancelled)return;
  cancelled=true;say("جارٍ الإلغاء…");
  java.lang.Process p;synchronized(lock){p=process;}
  if(p==null)return;
  p.destroy();
  // The engine closes its own helpers on a polite stop; this is only for one that does not answer.
  main.postDelayed(()->{if(p.isAlive())p.destroyForcibly();},4000);
 }

 // ---- engine
 static File job(Context c){return new File(c.getCacheDir(),"job");}
 static void clearJob(Context c){File[] files=job(c).listFiles();if(files!=null)for(File f:files)f.delete();}
 static void wipe(File f){
  File[] files=java.nio.file.Files.isSymbolicLink(f.toPath())?null:f.listFiles();
  if(files!=null)for(File x:files)wipe(x);
  f.delete();
 }
 static synchronized File runtime(Context c)throws Exception{
  String id;try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("engine.id")))){id=r.readLine();}
  File dir=new File(c.getFilesDir(),"runtime2"),marker=new File(dir,"ready-"+id);
  if(marker.exists())return dir;
  wipe(dir);
  say("جارٍ تجهيز محرك التحميل للمرة الأولى…");
  dir.mkdirs();
  try(java.util.zip.ZipInputStream z=new java.util.zip.ZipInputStream(new BufferedInputStream(c.getAssets().open("runtime.zip")))){
   java.util.zip.ZipEntry e;byte[] buf=new byte[65536];
   while((e=z.getNextEntry())!=null){
    if(cancelled)throw new Cancelled();
    File f=new File(dir,e.getName());
    if(!f.getCanonicalPath().startsWith(dir.getCanonicalPath()+"/"))throw new IOException();
    f.getParentFile().mkdirs();
    try(OutputStream out=new FileOutputStream(f)){int n;while((n=z.read(buf))!=-1)out.write(buf,0,n);}
   }
  }
  try(BufferedReader r=new BufferedReader(new FileReader(new File(dir,"links")))){
   String line;while((line=r.readLine())!=null){
    String[] a=line.split("\t");File f=new File(dir,a[0]);f.delete();android.system.Os.symlink(a[1],f.getPath());
   }
  }
  marker.createNewFile();return dir;
 }
 static JSONObject engine(Context c,String mode,String url,String height,int parts,Runnable step)throws Exception{
  File dir=runtime(c);String bin=c.getApplicationInfo().nativeLibraryDir;
  job(c).mkdirs();clearJob(c);
  String home=dir+"/python/usr";
  ProcessBuilder pb=new ProcessBuilder(bin+"/libpython.so",dir+"/engine.py",bin,mode,height,url,Integer.toString(parts));
  pb.directory(job(c));pb.redirectErrorStream(true);
  Map<String,String> env=pb.environment();
  env.put("LD_LIBRARY_PATH",home+"/lib:"+dir+"/ffmpeg/usr/lib:"+bin);
  env.put("PYTHONHOME",home);env.put("HOME",c.getFilesDir().getPath());
  env.put("TMPDIR",c.getCacheDir().getPath());env.put("SSL_CERT_FILE",dir+"/certifi/cacert.pem");
  env.put("PYTHONUTF8","1");env.put("PATH",bin+":"+env.get("PATH"));
  say("جارٍ فحص الفيديو…");
  JSONObject result=null;String last="",fail="";
  java.lang.Process p;
  synchronized(lock){if(cancelled)throw new Cancelled();p=process=pb.start();}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
   String l;while((l=r.readLine())!=null){
    if(l.startsWith("RESULT "))result=new JSONObject(l.substring(7));
    else if(l.startsWith("FAIL "))fail=l.substring(5).trim();
    else if(l.contains("PROGRESS ")&&!cancelled){
     l=l.substring(l.lastIndexOf("PROGRESS ")+9);
     if(l.equals(last))continue;
     last=l;if(l.matches("[0-9]+%"))percent=Integer.parseInt(l.replace("%",""));
     say("جارٍ التحميل  "+l);if(step!=null)step.run();
    }
   }
   int code=p.waitFor();
   if(cancelled)throw new Cancelled();
   if(code!=0||result==null)throw new Fail(fail);
   return result;
  }finally{synchronized(lock){process=null;}if(p.isAlive())p.destroy();}
 }

 // ---- download in the background
 static final String GO="go",STOP="stop",RUN="run",DONE="done";
 static void download(Context c,String link,String height,int parts,boolean share){
  if(busy)return;
  busy=true;cancelled=false;percent=0;url=link;title="";say("جارٍ تجهيز الفيديو…");
  try{
   c.startForegroundService(new Intent(c,Work.class).setAction(GO).putExtra("url",link).putExtra("height",height).putExtra("parts",parts).putExtra("share",share));
  }catch(RuntimeException e){busy=false;say(why(""));}
 }
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
  super.onCreate();
  NotificationManager nm=getSystemService(NotificationManager.class);
  NotificationChannel run=new NotificationChannel(RUN,"التحميل الجاري",NotificationManager.IMPORTANCE_LOW);
  run.setShowBadge(false);nm.createNotificationChannel(run);
  nm.createNotificationChannel(new NotificationChannel(DONE,"انتهاء التحميل",NotificationManager.IMPORTANCE_DEFAULT));
 }
 PendingIntent open(int page){
  return PendingIntent.getActivity(this,10+page,new Intent(this,Main.class).setAction("page"+page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 Notification.Builder note(String channel,String head,String text){
  return new Notification.Builder(this,channel).setContentTitle(head).setContentText(text).setColor(0xffff622c).setShowWhen(false);
 }
 Notification running(){
  Notification.Builder n=note(RUN,title.isEmpty()?"تحميل فيديو":title,message).setSmallIcon(android.R.drawable.stat_sys_download)
   .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS).setProgress(100,percent,percent==0).setContentIntent(open(0));
  if(!cancelled)n.addAction(new Notification.Action.Builder(null,"إلغاء",PendingIntent.getService(this,1,new Intent(this,Work.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE)).build());
  if(Build.VERSION.SDK_INT>=31)n.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
  return n.build();
 }
 long shown;
 void update(){
  long now=SystemClock.elapsedRealtime();
  if(now-shown<900)return;shown=now;
  getSystemService(NotificationManager.class).notify(1,running());
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&STOP.equals(i.getAction())){
   if(busy)cancel();else stopSelf(id);
   return START_NOT_STICKY;
  }
  startForeground(1,running(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
  if(i==null||!GO.equals(i.getAction())){stopForeground(true);stopSelf(id);return START_NOT_STICKY;}
  getSystemService(NotificationManager.class).cancel(2);
  new Thread(()->save(i)).start();
  return START_NOT_STICKY;
 }
 /** Android 15 ends this kind of service after six hours in a day. */
 public void onTimeout(int id,int type){cancel();stopForeground(true);stopSelf();}
 void save(Intent i){
  PowerManager.WakeLock wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"sahab:download");
  wake.acquire(6*3600000L);
  Uri item=null,done=null;String type="video/mp4",text;ContentResolver cr=getContentResolver();
  try{
   JSONObject result=engine(this,"save",i.getStringExtra("url"),i.getStringExtra("height"),i.getIntExtra("parts",4),this::update);
   title=result.optString("title");
   File video=null;File[] files=job(this).listFiles();
   if(files!=null)for(File f:files)if(f.getName().matches("clip[.](mp4|webm|mkv|mov|m4v|3gp|ts)"))video=f;
   if(video==null)throw new Fail("link");
   String ext=video.getName().substring(5);
   String found=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
   type=(found!=null?found:ext.equals("mkv")?"video/x-matroska":"video/mp4").split(";")[0];
   say("جارٍ حفظ الفيديو…");shown=0;update();
   String name=title.isEmpty()?"سحاب "+android.text.format.DateFormat.format("yyyy-MM-dd HH.mm.ss",System.currentTimeMillis()):title;
   String safe=name.replaceAll("[^\\p{L}\\p{N} ._-]","_");
   ContentValues v=new ContentValues();v.put("_display_name",safe.substring(0,Math.min(65,safe.length()))+"."+ext);
   v.put("mime_type",type);v.put("relative_path","Movies/Sahab");v.put("is_pending",1);
   item=cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);
   long total=0;
   try(InputStream in=new FileInputStream(video);OutputStream out=cr.openOutputStream(item)){
    byte[] bytes=new byte[65536];int n;while((n=in.read(bytes))!=-1){if(cancelled)throw new Cancelled();out.write(bytes,0,n);total+=n;}
   }
   if(total==0||video.length()!=total)throw new IOException();
   v.clear();v.put("is_pending",0);cr.update(item,v,null,null);
   SharedPreferences prefs=getSharedPreferences("local",0);
   JSONArray archive;try{archive=new JSONArray(prefs.getString("archive","[]"));}catch(JSONException e){archive=new JSONArray();}
   archive.put(new JSONObject().put("uri",item.toString()).put("name",name));
   prefs.edit().putString("archive",archive.toString()).commit();
   done=item;percent=100;text="✓  تم الحفظ في الأرشيف";
  }catch(Throwable e){
   text=reason(this,e);percent=0;
   if(item!=null)try{cr.delete(item,null,null);}catch(Exception ignored){}
  }finally{clearJob(this);if(wake.isHeld())wake.release();}
  boolean share=i.getBooleanExtra("share",false),stopped=cancelled;
  Uri uri=done;String said=text,kind=type;
  main.post(()->{
   busy=false;message=said;if(screen!=null)screen.run();
   stopForeground(true);
   if(visible){if(uri!=null&&share&&sharer!=null)sharer.accept(uri);}
   else if(!stopped)finish(uri,said,kind);
   stopSelf();
  });
 }
 void finish(Uri uri,String said,String type){
  String name=title.isEmpty()?"سحاب":title;
  Notification.Builder n=note(DONE,uri!=null?"اكتمل التحميل":"لم يكتمل التحميل",uri!=null?name:said).setAutoCancel(true).setContentIntent(open(uri!=null?2:0))
   .setSmallIcon(uri!=null?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_notify_error);
  if(uri==null)n.setStyle(new Notification.BigTextStyle().bigText(said));
  else{
   Intent play=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   Intent send=new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   send.setClipData(ClipData.newRawUri("video",uri));
   int f=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
   n.addAction(new Notification.Action.Builder(null,"تشغيل",PendingIntent.getActivity(this,2,play,f)).build());
   n.addAction(new Notification.Action.Builder(null,"مشاركة",PendingIntent.getActivity(this,3,Intent.createChooser(send,"مشاركة الفيديو"),f)).build());
  }
  getSystemService(NotificationManager.class).notify(2,n.build());
 }
}
