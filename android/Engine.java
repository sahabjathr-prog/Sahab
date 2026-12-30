package app.sahab.video;
import android.content.*;
import android.graphics.*;
import java.io.*;
import java.net.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.zip.*;
import org.json.*;

/** yt-dlp on the phone: unpacking it, running it, renewing it by itself, and the causes of a failure in plain words. */
class Engine {
 /** What engine.py and this class say to each other. A renewed engine of another number is refused. */
 static final int protocol=4;
 /** Where new versions and the renewed engine come from: GitHub, and if that is gone, an address of the studio's own, which can be
  pointed to any place later. Neither is trusted: a version must carry the app's certificate, an engine the signature of its key. */
 static final String[] HOMES={"https://github.com/sahabjathr-prog/Sahab/releases/","https://sahab.jathr.studio/"},VERSION={HOMES[0]+"latest/download/",HOMES[1]},ENGINE={HOMES[0]+"download/engine/",HOMES[1]+"engine/"};
 /** The file from the first home that has it; which[0] = its place. The first refusal is the one that is told. */
 static byte[] fetch(String[] homes,String name,int limit,int[] which)throws IOException{
  IOException first=null;
  for(int i=which[0];i<homes.length;i++)try{byte[] b=get(homes[i]+name,limit);which[0]=i;return b;}catch(IOException e){if(first==null)first=e;}
  throw first;
 }

 /** A cause by its short name; "said" = the engine's own words, only for the report. */
 static class Fail extends IOException{final String said;Fail(String s){super(s.split(" ",2)[0]);said=s.contains(" ")?s.split(" ",2)[1]:"";}}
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
   case "wifi":return "اتصل بشبكة Wi-Fi، أو أوقف خيار «عبر Wi-Fi فقط».";
   case "bad":return "رُفض التحديث لأن الملف أو توقيعه غير صحيح.";
   case "app":return "تعذّر تنزيل التحديث.";
   case "words":return "لا يوجد نص مكتوب لهذا الفيديو في موقعه.";
   case "mute":return "لا يوجد صوت في هذا الفيديو.";
   case "files":return "لم أجد ملفات في هذه الصفحة. بعض الصفحات لا تُظهر ملفاتها إلا بعد الدخول.";
   case "wait":return "يعطي هذا الموقع الرابط بعد انتظار. افتح الصفحة، وحين يجهز اضغط زر التحميل مطولًا وشارك الرابط إلى سحاب.";
   case "voice":return "تعذّرت كتابة النص من هذا المقطع.";
   case "silent":return "لم أجد في هذا المقطع كلامًا عربيًا أكتبه.";
   case "pack":return "تعذّر تنزيل ملف العربية.";
   case "edit":return "تعذّر تجهيز هذا الملف.";
   case "small":return "هذا الحجم لا يكفي لطوله. اختر حجمًا أكبر أو قص منه مقطعًا.";
   case "lost":return "الملف لم يعد في الجوال.";
   case "link":return "لم أجد في هذا الرابط شيئًا يُحمَّل.";
   case "tgc":return "قناة خاصة أو رابط دعوة، لا يراه إلا أعضاؤها داخل تليجرام. افتح الفيديو هناك، ومن خياراته شاركه إلى سحاب. إن لم تجد المشاركة، فصاحب القناة منع حفظه.";
   case "tgn":return "هذا رابط القناة كلها. افتح فيها المنشور الذي تريده وانسخ رابطه هو.";
   case "tg":return "لا يعرضه تليجرام خارج تطبيقه، لأنه كبير أو ممنوع الحفظ أو محذوف. افتحه في تليجرام، وإن وجدت المشاركة فشاركه إلى سحاب.";
   default:return "تعذّر جلب الفيديو من هذا الموقع.";
  }
 }
 /** Every link in a text, once each. */
 static List<String> links(CharSequence text){
  List<String> all=new ArrayList<>();
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("https?://[^\\s<>\"]+").matcher(text==null?"":text);
  while(m.find()&&all.size()<50){String l=m.group().replaceFirst("[،.,)]+$","");if(!all.contains(l))all.add(l);}
  return all;
 }
 /** The list that a single video or song was shared from, or null. */
 static String list(String url){
  try{
   android.net.Uri u=android.net.Uri.parse(url);String host=String.valueOf(u.getHost());
   if(host.matches("(.+[.])?(youtube[.]com|youtu[.]be)")){
    String l=u.getQueryParameter("list");
    return l!=null&&l.matches("(PL|OL|UU|FL)[\\w-]+")&&!String.valueOf(u.getPath()).startsWith("/playlist")?"https://www.youtube.com/playlist?list="+l:null;
   }
   if(host.endsWith("soundcloud.com")){String l=u.getQueryParameter("in");return l!=null&&l.matches("[\\w-]+/sets/[\\w-]+")?"https://soundcloud.com/"+l:null;}
  }catch(RuntimeException ignored){}
  return null;
 }
 /** The same video under another address counts as the same. */
 static String same(String url){
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:youtu[.]be/|youtube[.]com/(?:watch[?](?:.*&)?v=|shorts/|embed/))([\\w-]{11})").matcher(url);
  return m.find()?"yt "+m.group(1):url.replaceFirst("^https?://(www[.]|m[.])?","").replaceFirst("[?](in|si|utm_).*$","");
 }
 /** What a link of Telegram leads to: "tgc" only its members see it, "tgn" no single post, "tg" a post that anyone may open; else null. */
 static String gram(String url){
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)https?://(?:www\\.)?(?:t|telegram)\\.(?:me|dog)(?:/([^?#]*))?(?:[?#].*)?").matcher(url);if(!m.matches())return null;
  String p=m.group(1)==null?"":m.group(1);if(p.matches("(c|joinchat)/.*|\\+.*"))return "tgc";return p.matches("(s/)?\\w+(/\\d+){1,2}/?")?"tg":"tgn";
 }
 /** Its one address: without the page around it, and of a post within a topic the post. */
 static String plain(String url){return "tg".equals(gram(url))?url.replaceFirst("(?i)^https?://[^/]+/(?:s/)?(\\w+)/(?:\\d+/)?(\\d+)","https://t.me/$1/$2"):url;}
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
    if(job!=null&&job.ends())throw new Cancelled();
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
  long all;try(android.content.res.AssetFileDescriptor d=c.getAssets().openFd("runtime.zip")){all=d.getLength();}catch(IOException e){all=0;}
  long size=all;
  // the only step with its own way from 0 to 100: once after an installation
  unzip(new FilterInputStream(c.getAssets().open("runtime.zip")){
   long done;int shown=-1;
   int seen(int n){
    if(n>0)done+=n;int now=size>0?(int)Math.min(100,done*100/size):0;
    if(job!=null&&now!=shown){shown=now;job.percent=now;job.say("يجهّز المحرك، مرة واحدة فقط");}
    return n;
   }
   public int read(byte[] b,int o,int l)throws IOException{return seen(super.read(b,o,l));}
  },dir,job);
  if(job!=null)job.percent=0;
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
  // the last two digits: how often it was renewed since that yt-dlp
  return s.length()<8?s:s.substring(0,4)+"."+s.substring(4,6)+"."+s.substring(6,8)+(s.length()>8&&!s.endsWith("00")?"-"+Integer.parseInt(s.substring(8)):"");
 }
 static byte[] get(String url,int limit)throws IOException{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
  try{
   h.setConnectTimeout(12000);h.setReadTimeout(30000);h.setUseCaches(false);
   int code=h.getResponseCode();if(code==404)throw new FileNotFoundException();if(code!=200)throw new IOException();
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
   int[] home={0};byte[] json=fetch(ENGINE,"engine.json",65536,home),mark=get(ENGINE[home[0]]+"engine.sig",4096);
   android.content.pm.Signature own=c.getPackageManager().getPackageInfo(c.getPackageName(),android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners()[0];
   java.security.PublicKey key=java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(own.toByteArray())).getPublicKey();
   if(!signed(json,mark,key))return false;
   JSONObject j=new JSONObject(new String(json,"UTF-8"));long v=j.getLong("version");
   if(j.getInt("protocol")!=protocol||v<=version(c)||v==p.getLong("bad",0))return false;
   byte[] zip=get(ENGINE[home[0]]+"engine-"+v+".zip",30<<20);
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

 // ---- a new version of the app
 /** Opens an address over HTTPS only, following redirections, from byte "from" on. */
 static HttpURLConnection open(String url,long from,android.net.Network net)throws IOException{
  for(int i=0;i<6;i++){
   URL u=new URL(url);
   if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null)throw new Fail("bad");
   HttpURLConnection h=(HttpURLConnection)(net==null?u.openConnection():net.openConnection(u));
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(12000);h.setReadTimeout(20000);h.setUseCaches(false);
   h.setRequestProperty("Accept-Encoding","identity");
   if(from>0)h.setRequestProperty("Range","bytes="+from+"-");
   int code=h.getResponseCode();
   if(code<300||code>=400)return h;
   url=new URL(u,h.getHeaderField("Location")).toString();h.disconnect();
  }
  throw new IOException();
 }
 /** The update makes room for a link that came meanwhile; what is here of it stays. */
 static final class Aside extends IOException{}
 /** Adds what comes to the file; what is there already is kept only if the server goes on from it. */
 static void receive(HttpURLConnection h,File f,Work.Job job)throws IOException{
  try{
   int code=h.getResponseCode();long done=code==206?f.length():0,all=done+Math.max(0,h.getContentLengthLong());
   if(code==416)return; // it was all here
   if(code!=200&&code!=206)throw new Fail("app");
   if(all>(250L<<20))throw new Fail("bad");
   try(InputStream in=h.getInputStream();OutputStream out=new FileOutputStream(f,code==206)){
    byte[] buf=new byte[65536];int n,shown=-1;
    while((n=in.read(buf))!=-1){
     if(job.ends())throw new Cancelled();
     if((job.app()||job.write())&&Work.link())throw new Aside();
     done+=n;if(done>(250L<<20))throw new Fail("bad");
     out.write(buf,0,n);
     int now=all>0?(int)(done*100/all):0;
     if(now!=shown){shown=now;job.percent=now;job.say(mb(done)+" من "+mb(all));}
    }
   }
   if(done<all)throw new EOFException();
  }finally{h.disconnect();}
 }
 /** The one of the two files of a version that is for this phone: the usual one, or the one for a 32-bit Android. Null when there is none for it. */
 static JSONObject mine(JSONObject u,boolean wide)throws JSONException{
  if(wide)return u;
  return u.has("url32")?u.put("url",u.getString("url32")).put("sha256",u.getString("sha256_32")):null;
 }
 static boolean wide(){return android.os.Build.SUPPORTED_64_BIT_ABIS.length>0;}
 static File ready(Context c){return new File(c.getFilesDir(),"update/Sahab.apk");}
 /** Downloads the update of job into place, after checking its fingerprint, its number and the studio's signature. */
 static void update(Context c,Work.Job job,File dir)throws Exception{
  SharedPreferences p=c.getSharedPreferences("local",0);JSONObject u=new JSONObject(p.getString("update","{}"));
  android.net.Network net=null;
  if(p.getInt("wifi",1)==1){
   android.net.ConnectivityManager cm=c.getSystemService(android.net.ConnectivityManager.class);
   net=cm.getActiveNetwork();android.net.NetworkCapabilities caps=cm.getNetworkCapabilities(net);
   if(caps!=null&&!caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))throw new Fail("wifi");
  }
  dir.mkdirs();long next=u.getLong("versionCode");File f=new File(dir,next+".apk");
  File[] old=dir.listFiles();if(old!=null)for(File x:old)if(!x.equals(f))x.delete();
  job.say("يتصل…");
  receive(open(u.getString("url"),f.length(),net),f,job);
  job.say("يتحقق من التحديث…");
  try{
   java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");
   try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}
   StringBuilder hex=new StringBuilder();for(byte b:d.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
   android.content.pm.PackageManager pm=c.getPackageManager();int flags=android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES;
   android.content.pm.PackageInfo self=pm.getPackageInfo(c.getPackageName(),flags),info=pm.getPackageArchiveInfo(f.getPath(),flags);
   if(!hex.toString().equalsIgnoreCase(u.getString("sha256"))||info==null||!c.getPackageName().equals(info.packageName)||info.getLongVersionCode()!=next||next<=self.getLongVersionCode()||info.signingInfo==null||
    !java.util.Arrays.equals(info.signingInfo.getApkContentsSigners(),self.signingInfo.getApkContentsSigners()))throw new Fail("bad");
  }catch(Fail e){f.delete();throw e;}
  File to=ready(c);to.getParentFile().mkdirs();to.delete();
  if(!f.renameTo(to))throw new IOException();
  p.edit().putLong("ready",next).commit();
 }

 // ---- running
 static String mb(long n){return n>=1L<<30?String.format(java.util.Locale.ROOT,"%.1f ج.ب",n/1073741824f):n<1048576&&n>0?Math.max(1,n>>10)+" ك.ب":Math.max(1,Math.round(n/1048576f))+" م.ب";}
 /** A file its site gives only to a phone: Android's own connection asks for it. */
 static JSONObject direct(Work.Job job,File dir,JSONObject d,File home,String bin)throws Exception{
  JSONObject h=d.getJSONObject("headers");String at=d.getString("url"),ext=d.optString("ext","mp4").replaceAll("[^a-z0-9]","");File out=new File(dir,"clip."+ext);HttpURLConnection c=null;
  try{
   for(int turn=0;;turn++){
    c=(HttpURLConnection)new URL(at).openConnection();c.setConnectTimeout(20000);c.setReadTimeout(25000);c.setInstanceFollowRedirects(false);
    for(java.util.Iterator<String> i=h.keys();i.hasNext();){String k=i.next();if(!k.equalsIgnoreCase("Accept-Encoding"))c.setRequestProperty(k,h.getString(k));}
    c.setRequestProperty("Accept-Encoding","identity");int code=c.getResponseCode();
    if(code/100==3&&turn<5&&c.getHeaderField("Location")!=null){URL to=new URL(new URL(at),c.getHeaderField("Location"));if(!to.getHost().equals(new URL(at).getHost()))h.remove("Cookie");at=to.toString();c.disconnect();continue;}
    if(code/100!=2||String.valueOf(c.getContentType()).startsWith("text/"))throw new Fail("other direct "+code+" "+c.getContentType());
    break;
   }
   long all=c.getContentLengthLong(),done=0;
   try(InputStream i=c.getInputStream();OutputStream o=new FileOutputStream(out)){
    byte[] b=new byte[1<<16];int n;while((n=i.read(b))>0){if(job.ends())throw new Cancelled();o.write(b,0,n);done+=n;if(all>0)job.percent=Math.max(job.percent,(int)(done*90/all));job.say(all>0?mb(done)+" من "+mb(all):mb(done));}
   }
   if(done==0||all>0&&done<all)throw new Fail("net");
  }finally{if(c!=null)c.disconnect();}
  if(job.sound()&&!ext.matches("m4a|mp3|aac|opus|ogg|oga|flac|wav")){
   job.say("يجهّز ملف الصوت…");File m=new File(dir,"clip.m4a");
   int code=Edit.ffmpeg(home,bin,dir,job,java.util.Arrays.asList("-y","-i",out.getPath(),"-vn","-c:a","aac","-b:a","160k",m.getPath()),l->{});out.delete();if(code!=0||!m.exists())throw new Fail("mute");
  }
  return new JSONObject().put("title",d.optString("title"));
 }
 /** The engine, ready to start in dir: the one inside the app, or the renewed one. */
 private static ProcessBuilder engine(Context c,File home,File dir,JSONObject what)throws Exception{
  File script=home;long v=version(c);if(v>bundled(c))script=new File(c.getFilesDir(),"engine-"+v);
  String bin=c.getApplicationInfo().nativeLibraryDir,py=home+"/python/usr";
  JSONArray in=Sites.json(c);File signed=new File(dir,"signed.json");signed.delete(); // the engine reads it once and takes it away
  if(in!=null)java.nio.file.Files.write(signed.toPath(),in.toString().getBytes("UTF-8"));
  ProcessBuilder pb=new ProcessBuilder(bin+"/libpython.so",script+"/engine.py",what.put("bin",bin).toString());
  pb.directory(dir);pb.redirectErrorStream(true);
  Map<String,String> env=pb.environment();
  env.put("LD_LIBRARY_PATH",py+"/lib:"+home+"/ffmpeg/usr/lib:"+bin);
  env.put("PYTHONHOME",py);env.put("HOME",c.getFilesDir().getPath());
  env.put("TMPDIR",c.getCacheDir().getPath());
  File certs=new File(script,"certifi/cacert.pem");env.put("SSL_CERT_FILE",(certs.exists()?certs:new File(home,"certifi/cacert.pem")).getPath());
  env.put("PYTHONUTF8","1");env.put("PATH",bin+":"+env.get("PATH"));
  return pb;
 }
 /** Unpacks the engine and lets Python prepare its files as soon as the app is opened after an update, so that the first link does not wait for it. */
 static void warm(Context c){
  SharedPreferences p=c.getSharedPreferences("local",0);
  new Thread(()->{
   try{
    String now=asset(c,"engine.id")+"-"+version(c);if(now.equals(p.getString("warm","")))return;
    File home=runtime(c,null),dir=new File(c.getCacheDir(),"warm");dir.mkdirs();java.lang.Process x=engine(c,home,dir,new JSONObject().put("quality","warm").put("url","")).start();
    try(InputStream in=x.getInputStream()){byte[] b=new byte[4096];while(in.read(b)!=-1);}
    if(x.waitFor()==0)p.edit().putString("warm",now).apply();wipe(dir);
   }catch(Exception e){} // the first link then does it
  }).start();
 }
 /** What a link has. Never throws: null when it can not be known; {"fail": cause} when the site said why. */
 static JSONObject look(Context c,Peek k,Browse.Page page){
  try{
   File home=runtime(c,null);k.dir.mkdirs();if(page!=null)java.nio.file.Files.write(new File(k.dir,"page.html").toPath(),page.html.getBytes("UTF-8"));ProcessBuilder pb=engine(c,home,k.dir,new JSONObject().put("quality",k.want).put("url",k.url).put("page",page==null?null:page.json()));java.lang.Process p;
   synchronized(k){if(k.over)return null;p=k.process=pb.start();}
   JSONObject o=null;
   try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){String l;while((l=r.readLine())!=null){if(l.startsWith("LOOK "))o=new JSONObject(l.substring(5));else if(l.startsWith("FAIL "))o=new JSONObject().put("fail",l.substring(5).trim().split(" ")[0]);}}
   p.waitFor();return k.over?null:o;
  }catch(Exception e){return null;}
 }
 /** Downloads job.url into dir. What was fetched before an interruption is kept and continued. */
 static JSONObject run(Context c,Work.Job job,File dir,int parts)throws Exception{
  job.early=null;job.say("يجهّز المحرك…");File home=runtime(c,job);long v=version(c);String bin=c.getApplicationInfo().nativeLibraryDir;dir.mkdirs();
  JSONObject page=job.page==null?null:job.page.json();
  if(page!=null)java.nio.file.Files.write(new File(dir,"page.html").toPath(),job.page.html.getBytes("UTF-8"));
  ProcessBuilder pb=engine(c,home,dir,new JSONObject().put("quality",job.q).put("url",job.url).put("parts",parts).put("item",job.item).put("file",job.file).put("lang",job.lang)
   .put("page",page).put("pick",job.pick).put("ask",job.sound()&&job.item==0&&job.pick.isEmpty()&&job.list.isEmpty()).put("subs",c.getSharedPreferences("local",0).getInt("subs",0)==1));
  job.say("يفحص الرابط…");
  JSONObject result=null,direct=null;String fail="other";boolean spoke=false;
  java.lang.Process p;boolean again=false;
  synchronized(job){if(job.ends())throw new Cancelled();p=job.process=pb.start();}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
   String l;while((l=r.readLine())!=null){
    int at=l.lastIndexOf("PROGRESS ");spoke|=at>=0||l.matches("(RESULT|LIST|DIRECT|FAIL|INFO|MERGE).*");
    if(l.startsWith("RESULT "))result=new JSONObject(l.substring(7));
    else if(l.startsWith("LIST "))result=new JSONObject(l.substring(5));
    else if(l.startsWith("DIRECT "))direct=new JSONObject(l.substring(7));
    else if(l.startsWith("FAIL "))fail=l.substring(5).trim();
    else if(l.startsWith("WATCH ")){job.early=new JSONObject(l.substring(6));job.since=android.os.SystemClock.elapsedRealtime();}
    else if(l.startsWith("INFO "))info(job,new JSONObject(l.substring(5)));
    else if(at>=0&&!job.ends()){
     String[] a=l.substring(at+9).trim().split(" ");
     if(a.length!=3)continue;
     try{
      int now=Integer.parseInt(a[0]);long done=Long.parseLong(a[1]),all=Long.parseLong(a[2]);
      if(now>=0)job.percent=Math.max(job.percent,now*9/10); // the last tenth is saving into the phone
      job.say(all>0?mb(done)+" من "+mb(all):mb(done));
     }catch(NumberFormatException ignored){}
    }
    else if(l.startsWith("MERGE")&&!job.ends())job.say(job.sound()?"يجهّز ملف الصوت…":"يجمع الصورة والصوت…");
   }
   int code=p.waitFor();
   if(job.ends())throw new Cancelled();
   if(code==0&&direct!=null)return direct(job,dir,direct,home,bin);
   // a renewed engine that does not even start: back to the one inside the app, for good
   if(code!=0&&!spoke&&v>bundled(c)){c.getSharedPreferences("local",0).edit().putLong("bad",v).remove("engine").commit();again=true;}
   else if(code!=0||result==null)throw new Fail(fail);
   if(!again)return result;
  }finally{synchronized(job){job.process=null;}if(p.isAlive())p.destroy();}
  return run(c,job,dir,parts);
 }
 private static void info(Work.Job job,JSONObject j){
  if(!j.optString("title").isEmpty())job.title=j.optString("title");job.length=(long)j.optDouble("duration",0);job.say(job.line);
  job.artist=j.optString("artist").replaceFirst(" - Topic$","");job.cover=j.optString("thumbnail");picture(job,job.cover);
 }
 static void picture(Work.Job job,String pic){
  if(pic.startsWith("https://"))new Thread(()->{Bitmap b=small(pic);if(b!=null){job.pic=b;Work.changed();}}).start();
 }
 /** A picture from the net, no larger than a card needs. */
 static Bitmap small(String pic){
  try{
   byte[] b=get(pic,4<<20);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(b,0,b.length,o);
   o.inSampleSize=Math.max(1,Math.min(o.outWidth,o.outHeight)/240);o.inJustDecodeBounds=false;return BitmapFactory.decodeByteArray(b,0,b.length,o);
  }catch(Throwable e){return null;}
 }
}
