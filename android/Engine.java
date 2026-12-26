package app.sahab.video;
import android.content.*;
import android.graphics.*;
import java.io.*;
import java.net.*;
import java.util.Map;
import java.util.zip.*;
import org.json.*;

/** yt-dlp on the phone: unpacking it, running it, renewing it by itself, and the causes of a failure in plain words. */
class Engine {
 /** What engine.py and this class say to each other. A renewed engine of another number is refused. */
 static final int protocol=2;
 static final String feed="https://github.com/sahabjathr-prog/Sahab/releases/download/engine/";

 static class Fail extends IOException{Fail(String s){super(s);}}
 static class Cancelled extends IOException{}

 // ---- causes
 static boolean online(Context c){
  android.net.ConnectivityManager cm=c.getSystemService(android.net.ConnectivityManager.class);
  android.net.NetworkCapabilities caps=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
 }
 static String kind(Context c,Throwable e){
  for(Throwable t=e;t!=null;t=t.getCause())if(String.valueOf(t.getMessage()).contains("ENOSPC"))return "space";
  if(!online(c))return "net";
  return e instanceof Fail?e.getMessage():"other";
 }
 static String why(String kind){
  switch(kind){
   case "net":return "انقطع الاتصال بالإنترنت.";
   case "space":return "لا توجد مساحة كافية في الجوال.";
   case "login":return "الفيديو خاص أو يتطلب تسجيل الدخول.";
   case "gone":return "الفيديو محذوف أو لم يعد متاحًا.";
   case "geo":return "الفيديو غير متاح في بلدك.";
   case "live":return "هذا بث مباشر. حمّله بعد انتهائه.";
   case "drm":return "الفيديو محمي ولا يمكن تحميله.";
   case "link":return "لم أجد فيديو في هذا الرابط.";
   default:return "تعذّر جلب الفيديو من هذا الموقع.";
  }
 }
 static String link(CharSequence text){
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("https?://[^\\s<>\"]+").matcher(text==null?"":text);
  return m.find()?m.group().replaceFirst("[،.,)]+$",""):null;
 }

 // ---- files
 static void wipe(File f){
  File[] files=java.nio.file.Files.isSymbolicLink(f.toPath())?null:f.listFiles();
  if(files!=null)for(File x:files)wipe(x);
  f.delete();
 }
 static void unzip(InputStream in,File dir,Work.Job job)throws IOException{
  dir.mkdirs();String root=dir.getCanonicalPath()+"/";
  try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(in))){
   ZipEntry e;byte[] buf=new byte[65536];
   while((e=z.getNextEntry())!=null){
    if(job!=null&&job.cancelled)throw new Cancelled();
    File f=new File(dir,e.getName());
    if(!f.getCanonicalPath().startsWith(root))throw new IOException();
    if(e.isDirectory()){f.mkdirs();continue;}
    f.getParentFile().mkdirs();
    try(OutputStream out=new FileOutputStream(f)){int n;while((n=z.read(buf))!=-1)out.write(buf,0,n);}
   }
  }
 }
 static String asset(Context c,String name)throws IOException{
  try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open(name)))){return r.readLine();}
 }
 static synchronized File runtime(Context c,Work.Job job)throws Exception{
  File dir=new File(c.getFilesDir(),"runtime2"),marker=new File(dir,"ready-"+asset(c,"engine.id"));
  if(marker.exists())return dir;
  wipe(dir);
  if(job!=null)job.say("يجهّز محرك التحميل للمرة الأولى…");
  unzip(c.getAssets().open("runtime.zip"),dir,job);
  try(BufferedReader r=new BufferedReader(new FileReader(new File(dir,"links")))){
   String line;while((line=r.readLine())!=null){
    String[] a=line.split("\t");File f=new File(dir,a[0]);f.delete();android.system.Os.symlink(a[1],f.getPath());
   }
  }
  marker.createNewFile();return dir;
 }

 // ---- renewing yt-dlp without a new version of the app
 static long bundled(Context c){try{return Long.parseLong(asset(c,"engine.version"));}catch(Exception e){return 0;}}
 static long version(Context c){
  long v=c.getSharedPreferences("local",0).getLong("engine",0);
  return v>bundled(c)&&new File(c.getFilesDir(),"engine-"+v+"/engine.py").exists()?v:bundled(c);
 }
 static String versionName(Context c){
  String s=Long.toString(version(c));
  return s.length()<8?s:s.substring(0,4)+"."+s.substring(4,6)+"."+s.substring(6,8);
 }
 static byte[] get(String url,int limit)throws IOException{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
  try{
   h.setConnectTimeout(12000);h.setReadTimeout(30000);h.setUseCaches(false);
   if(h.getResponseCode()!=200)throw new FileNotFoundException();
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[65536];int n;
   try(InputStream in=h.getInputStream()){while((n=in.read(buf))!=-1){if(out.size()+n>limit)throw new IOException();out.write(buf,0,n);}}
   return out.toByteArray();
  }finally{h.disconnect();}
 }
 static boolean signed(byte[] data,byte[] mark,java.security.PublicKey key)throws Exception{
  java.security.Signature s=java.security.Signature.getInstance("EC".equals(key.getAlgorithm())?"SHA256withECDSA":"SHA256withRSA");
  s.initVerify(key);s.update(data);return s.verify(mark);
 }
 /** Fetches a newer yt-dlp if the studio published one. It must carry the signature of the app's own key.
  True when a new one is in place. */
 static synchronized boolean renew(Context c){
  SharedPreferences p=c.getSharedPreferences("local",0);long now=System.currentTimeMillis();
  if(now-p.getLong("renewed",0)<1800000L&&now>=p.getLong("renewed",0))return false;
  p.edit().putLong("renewed",now).apply();
  File tmp=new File(c.getFilesDir(),"engine-new");
  try{
   byte[] json=get(feed+"engine.json",65536),mark=get(feed+"engine.sig",4096);
   android.content.pm.Signature own=c.getPackageManager().getPackageInfo(c.getPackageName(),android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners()[0];
   java.security.PublicKey key=java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(own.toByteArray())).getPublicKey();
   if(!signed(json,mark,key))return false;
   JSONObject j=new JSONObject(new String(json,"UTF-8"));long v=j.getLong("version");
   if(j.getInt("protocol")!=protocol||v<=version(c))return false;
   byte[] zip=get(feed+"engine-"+v+".zip",30<<20);
   StringBuilder hex=new StringBuilder();
   for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(zip))hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
   if(!hex.toString().equalsIgnoreCase(j.getString("sha256")))return false;
   wipe(tmp);unzip(new ByteArrayInputStream(zip),tmp,null);
   File dir=new File(c.getFilesDir(),"engine-"+v);wipe(dir);
   if(!tmp.renameTo(dir))return false;
   long old=p.getLong("engine",0);p.edit().putLong("engine",v).commit();
   if(old!=v&&!Work.running)wipe(new File(c.getFilesDir(),"engine-"+old));
   return true;
  }catch(Exception e){return false;}finally{wipe(tmp);}
 }

 // ---- running
 static String mb(long n){return n>=1L<<30?String.format(java.util.Locale.ROOT,"%.1f ج.ب",n/1073741824f):Math.max(1,Math.round(n/1048576f))+" م.ب";}
 /** Downloads job.url into dir. What was fetched before an interruption is kept and continued. */
 static JSONObject run(Context c,Work.Job job,File dir,int parts)throws Exception{
  File home=runtime(c,job),script=home;long v=version(c);
  if(v>bundled(c))script=new File(c.getFilesDir(),"engine-"+v);
  String bin=c.getApplicationInfo().nativeLibraryDir,py=home+"/python/usr";
  dir.mkdirs();
  ProcessBuilder pb=new ProcessBuilder(bin+"/libpython.so",script+"/engine.py",bin,"save",job.q,job.url,Integer.toString(parts));
  pb.directory(dir);pb.redirectErrorStream(true);
  Map<String,String> env=pb.environment();
  env.put("LD_LIBRARY_PATH",py+"/lib:"+home+"/ffmpeg/usr/lib:"+bin);
  env.put("PYTHONHOME",py);env.put("HOME",c.getFilesDir().getPath());
  env.put("TMPDIR",c.getCacheDir().getPath());
  File certs=new File(script,"certifi/cacert.pem");env.put("SSL_CERT_FILE",(certs.exists()?certs:new File(home,"certifi/cacert.pem")).getPath());
  env.put("PYTHONUTF8","1");env.put("PATH",bin+":"+env.get("PATH"));
  job.say("يفحص الرابط…");
  JSONObject result=null;String fail="other";
  java.lang.Process p;
  synchronized(job){if(job.cancelled)throw new Cancelled();p=job.process=pb.start();}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
   String l;while((l=r.readLine())!=null){
    int at=l.lastIndexOf("PROGRESS ");
    if(l.startsWith("RESULT "))result=new JSONObject(l.substring(7));
    else if(l.startsWith("FAIL "))fail=l.substring(5).trim();
    else if(l.startsWith("INFO "))info(job,new JSONObject(l.substring(5)));
    else if(at>=0&&!job.cancelled){
     String[] a=l.substring(at+9).trim().split(" ");
     if(a.length!=3)continue;
     try{
      int now=Integer.parseInt(a[0]);long done=Long.parseLong(a[1]),all=Long.parseLong(a[2]);
      if(now>=0)job.percent=Math.max(job.percent,now);
      job.say(all>0?mb(done)+" من "+mb(all):mb(done));
     }catch(NumberFormatException ignored){}
    }
    else if(l.startsWith("MERGE")&&!job.cancelled)job.say("يجمع الصورة والصوت…");
   }
   int code=p.waitFor();
   if(job.cancelled)throw new Cancelled();
   if(code!=0||result==null)throw new Fail(fail);
   return result;
  }finally{synchronized(job){job.process=null;}if(p.isAlive())p.destroy();}
 }
 private static void info(Work.Job job,JSONObject j){
  job.title=j.optString("title");job.length=(long)j.optDouble("duration",0);job.say(job.line);
  String pic=j.optString("thumbnail");
  if(!pic.startsWith("https://"))return;
  new Thread(()->{
   try{
    byte[] b=get(pic,4<<20);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    BitmapFactory.decodeByteArray(b,0,b.length,o);
    o.inSampleSize=Math.max(1,Math.min(o.outWidth,o.outHeight)/240);o.inJustDecodeBounds=false;
    job.pic=BitmapFactory.decodeByteArray(b,0,b.length,o);Work.changed();
   }catch(Throwable ignored){}
  }).start();
 }
}
